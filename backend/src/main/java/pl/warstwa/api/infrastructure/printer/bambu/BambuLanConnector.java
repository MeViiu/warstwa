package pl.warstwa.api.infrastructure.printer.bambu;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import pl.warstwa.api.domain.printer.ConnectionType;
import pl.warstwa.api.domain.printer.Printer;
import pl.warstwa.api.domain.printer.PrinterConnector;
import pl.warstwa.api.domain.printer.PrinterSnapshot;
import pl.warstwa.api.infrastructure.network.CidrRange;
import pl.warstwa.api.infrastructure.printer.PrinterProperties;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Odczyt stanu drukarki Bambu Lab w sieci lokalnej przez MQTT (TLS, port 8883).
 * Połączenie służy wyłącznie do odczytu: wysyłamy tylko prośbę o pełny raport ("pushall").
 */
@Component
public class BambuLanConnector implements PrinterConnector {

    private static final Logger LOG = LoggerFactory.getLogger(BambuLanConnector.class);
    private static final int MQTT_PORT = 8883;
    private static final String LAN_USERNAME = "bblp";
    private static final String PUSH_ALL = "{\"pushing\":{\"sequence_id\":\"0\",\"command\":\"pushall\"}}";

    private final BambuReportParser parser;
    private final CidrRange allowedSubnet;
    private final Duration timeout;
    private final Clock clock;

    public BambuLanConnector(ObjectMapper objectMapper, PrinterProperties properties, Clock clock) {
        this.parser = new BambuReportParser(objectMapper);
        this.allowedSubnet = CidrRange.parse(properties.allowedSubnet());
        this.timeout = properties.mqttTimeout();
        this.clock = clock;
    }

    @Override
    public boolean supports(ConnectionType type) {
        return type == ConnectionType.BAMBU_LAN;
    }

    @Override
    public PrinterSnapshot fetchSnapshot(Printer printer) {
        if (!allowedSubnet.contains(printer.getHost())) {
            LOG.warn("Drukarka {} ma adres spoza sieci drukarek, połączenie zablokowane", printer.getName());
            return PrinterSnapshot.offline(clock.instant());
        }
        if (!printer.hasAccessCode()) {
            return PrinterSnapshot.offline(clock.instant());
        }
        try {
            return readReport(printer)
                    .flatMap(payload -> parser.parse(payload, clock.instant()))
                    .orElseGet(() -> PrinterSnapshot.offline(clock.instant()));
        } catch (MqttException e) {
            LOG.info("Drukarka {} nie odpowiada: {}", printer.getName(), e.getMessage());
            return PrinterSnapshot.offline(clock.instant());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return PrinterSnapshot.offline(clock.instant());
        }
    }

    private Optional<String> readReport(Printer printer) throws MqttException, InterruptedException {
        String serial = printer.getSerialNumber();
        MqttClient client = new MqttClient("ssl://" + printer.getHost() + ":" + MQTT_PORT,
                "warstwa-" + UUID.randomUUID(), new MemoryPersistence());
        try {
            CompletableFuture<String> report = new CompletableFuture<>();
            client.connect(connectOptions(printer));
            client.subscribe("device/" + serial + "/report", (topic, message) -> {
                String body = new String(message.getPayload(), StandardCharsets.UTF_8);
                if (body.contains("\"gcode_state\"")) {
                    report.complete(body);
                }
            });
            client.publish("device/" + serial + "/request", new MqttMessage(PUSH_ALL.getBytes(StandardCharsets.UTF_8)));
            return Optional.of(report.get(timeout.toMillis(), TimeUnit.MILLISECONDS));
        } catch (TimeoutException | ExecutionException e) {
            return Optional.empty();
        } finally {
            if (client.isConnected()) {
                client.disconnect();
            }
            client.close();
        }
    }

    private MqttConnectOptions connectOptions(Printer printer) {
        MqttConnectOptions options = new MqttConnectOptions();
        options.setUserName(LAN_USERNAME);
        options.setPassword(printer.getAccessCode().value().toCharArray());
        options.setSocketFactory(LanTls.printerSocketFactory());
        options.setHttpsHostnameVerificationEnabled(false);
        options.setConnectionTimeout((int) Math.max(1, timeout.toSeconds()));
        options.setCleanSession(true);
        options.setAutomaticReconnect(false);
        return options;
    }
}
