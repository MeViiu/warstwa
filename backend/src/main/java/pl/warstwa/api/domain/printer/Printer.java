package pl.warstwa.api.domain.printer;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.common.SecretValue;
import pl.warstwa.api.domain.common.SoftDeletableEntity;

@Entity
@Table(name = "printers", schema = "produkcja")
public class Printer extends SoftDeletableEntity {

    @Column(nullable = false, length = 40)
    private String name;

    @Column(nullable = false, length = 40)
    private String model;

    @Column(length = 40)
    private String serialNumber;

    @Column(length = 45)
    private String host;

    /** Kod dostępu LAN z ekranu drukarki. Zapisany w bazie wyłącznie w postaci zaszyfrowanej. */
    @Column(length = 255)
    private SecretValue accessCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ConnectionType connectionType;

    protected Printer() {
    }

    public Printer(String name, String model, ConnectionType connectionType) {
        rename(name, model);
        this.connectionType = connectionType;
    }

    public final void rename(String newName, String newModel) {
        if (newName == null || newName.isBlank() || newModel == null || newModel.isBlank()) {
            throw new InvalidOperationException("Nazwa i model drukarki są wymagane");
        }
        name = newName.trim();
        model = newModel.trim();
    }

    public void configureConnection(ConnectionType type, String newHost, String newSerialNumber, String newAccessCode) {
        if (type == ConnectionType.BAMBU_LAN
                && (isBlank(newHost) || isBlank(newSerialNumber) || isBlank(newAccessCode))) {
            throw new InvalidOperationException("Połączenie LAN wymaga adresu IP, numeru seryjnego i kodu dostępu");
        }
        connectionType = type;
        host = newHost;
        serialNumber = newSerialNumber;
        accessCode = SecretValue.ofNullable(newAccessCode);
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    public String getName() {
        return name;
    }

    public String getModel() {
        return model;
    }

    public String getSerialNumber() {
        return serialNumber;
    }

    public String getHost() {
        return host;
    }

    public SecretValue getAccessCode() {
        return accessCode;
    }

    public boolean hasAccessCode() {
        return accessCode != null;
    }

    public ConnectionType getConnectionType() {
        return connectionType;
    }
}
