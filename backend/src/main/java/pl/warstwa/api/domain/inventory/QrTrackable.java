package pl.warstwa.api.domain.inventory;

/** Pozycja oznaczona kodem QR, skanowanym telefonem przy przyjęciu i wydaniu. */
public interface QrTrackable {

    String getQrCode();
}
