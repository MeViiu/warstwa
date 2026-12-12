package pl.warstwa.api.domain.common;

public class NotFoundException extends DomainException {

    public NotFoundException(String entityLabel, Long id) {
        super(entityLabel + " o id " + id + " nie istnieje");
    }

    public NotFoundException(String entityLabel, String key) {
        super(entityLabel + " " + key + " nie istnieje");
    }
}
