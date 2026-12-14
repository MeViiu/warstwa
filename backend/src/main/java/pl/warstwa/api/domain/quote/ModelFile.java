package pl.warstwa.api.domain.quote;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import pl.warstwa.api.domain.common.BaseEntity;

/**
 * Zawartość pliku modelu (do 50 MB) w osobnej tabeli, żeby lista zleceń nie wczytywała plików.
 * Plik jest tylko przechowywany do pobrania przez pracownię; serwer niczego z niego nie uruchamia.
 */
@Entity
@Table(name = "print_model_files", schema = "sprzedaz")
public class ModelFile extends BaseEntity {

    @Column(nullable = false, columnDefinition = "bytea")
    private byte[] content;

    protected ModelFile() {
    }

    public ModelFile(byte[] content) {
        this.content = content.clone();
    }

    public byte[] getContent() {
        return content.clone();
    }
}
