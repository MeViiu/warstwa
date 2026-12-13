package pl.warstwa.api.infrastructure.persistence;

/** Wskazanie zdjęcia produktu bez jego zawartości. */
public record ImageRef(Long productId, Long imageId) {
}
