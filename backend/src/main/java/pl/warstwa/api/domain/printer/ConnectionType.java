package pl.warstwa.api.domain.printer;

public enum ConnectionType {
    /** Prawdziwa drukarka Bambu Lab w sieci lokalnej (MQTT po TLS, port 8883). */
    BAMBU_LAN,
    /** Drukarka symulowana: do testów i pracy bez sprzętu. */
    SIMULATED
}
