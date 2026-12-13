package pl.warstwa.api.application.inventory;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.common.NotFoundException;
import pl.warstwa.api.domain.inventory.Product;
import pl.warstwa.api.domain.inventory.ProductImage;
import pl.warstwa.api.infrastructure.persistence.ImageRef;
import pl.warstwa.api.infrastructure.persistence.ProductImageRepository;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductImageServiceTest {

    private static final byte[] UPLOAD = {1, 2, 3};

    @Mock
    private ProductImageRepository repository;
    @Mock
    private ProductService products;
    @Mock
    private ImageProcessor processor;

    private final Product product = new Product("BRL", "Brelok", BigDecimal.TEN, BigDecimal.ONE, BigDecimal.ONE, null);

    private ProductImageService service() {
        return new ProductImageService(repository, products, processor);
    }

    private static ProductImage image(long id) {
        ProductImage image = mock(ProductImage.class);
        lenient().when(image.getId()).thenReturn(id);
        return image;
    }

    @Test
    void addStoresProcessedImageAtTheEndOfGallery() {
        when(products.getActive(1L)).thenReturn(product);
        when(repository.findRefsByProductId(1L)).thenReturn(List.of(new ImageRef(1L, 10L)))
                .thenReturn(List.of(new ImageRef(1L, 10L), new ImageRef(1L, 11L)));
        when(processor.process(UPLOAD)).thenReturn(new ImageProcessor.ProcessedImage(new byte[]{9}, new byte[]{8}));

        List<Long> ids = service().add(1L, UPLOAD);

        assertThat(ids).containsExactly(10L, 11L);
        verify(repository).save(any(ProductImage.class));
    }

    @Test
    void galleryHoldsAtMostEightImages() {
        when(products.getActive(1L)).thenReturn(product);
        List<ImageRef> full = IntStream.range(0, ProductImageService.MAX_IMAGES_PER_PRODUCT)
                .mapToObj(i -> new ImageRef(1L, (long) i)).toList();
        when(repository.findRefsByProductId(1L)).thenReturn(full);

        assertThatThrownBy(() -> service().add(1L, UPLOAD))
                .isInstanceOf(InvalidOperationException.class)
                .hasMessage("Produkt może mieć najwyżej 8 zdjęć");
        verify(processor, never()).process(any());
    }

    @Test
    void removeDeletesImageAndRenumbersTheRest() {
        ProductImage first = image(10);
        ProductImage second = image(11);
        ProductImage third = image(12);
        when(repository.findByProductIdOrderByPositionAscIdAsc(1L)).thenReturn(List.of(first, second, third));
        when(repository.findRefsByProductId(1L)).thenReturn(List.of(new ImageRef(1L, 10L), new ImageRef(1L, 12L)));

        List<Long> ids = service().remove(1L, 11L);

        verify(repository).delete(second);
        verify(first).moveTo(0);
        verify(third).moveTo(1);
        assertThat(ids).containsExactly(10L, 12L);
    }

    @Test
    void removingUnknownImageGivesNotFound() {
        ProductImage only = image(10);
        when(repository.findByProductIdOrderByPositionAscIdAsc(1L)).thenReturn(List.of(only));

        assertThatThrownBy(() -> service().remove(1L, 99L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Zdjęcie o id 99 nie istnieje");
        verify(repository, never()).delete(any());
    }

    @Test
    void makeMainMovesImageToFront() {
        ProductImage first = image(10);
        ProductImage second = image(11);
        ProductImage third = image(12);
        when(repository.findByProductIdOrderByPositionAscIdAsc(1L)).thenReturn(new ArrayList<>(List.of(first, second, third)));
        when(repository.findRefsByProductId(1L)).thenReturn(List.of(new ImageRef(1L, 12L), new ImageRef(1L, 10L), new ImageRef(1L, 11L)));

        List<Long> ids = service().makeMain(1L, 12L);

        verify(third).moveTo(0);
        verify(first).moveTo(1);
        verify(second).moveTo(2);
        assertThat(ids).containsExactly(12L, 10L, 11L);
    }

    @Test
    void imageIdsByProductGroupsIdsKeepingOrder() {
        when(repository.findAllRefs()).thenReturn(List.of(new ImageRef(1L, 10L), new ImageRef(1L, 11L), new ImageRef(2L, 20L)));

        Map<Long, List<Long>> grouped = service().imageIdsByProduct();

        assertThat(grouped).containsEntry(1L, List.of(10L, 11L)).containsEntry(2L, List.of(20L));
    }

    @Test
    void publicImageReturnsLargeOrThumbnail() {
        ProductImage stored = new ProductImage(product, 0, new byte[]{1, 1}, new byte[]{2});
        when(repository.findById(5L)).thenReturn(Optional.of(stored));

        assertThat(service().publicImage(5L, false)).containsExactly(1, 1);
        assertThat(service().publicImage(5L, true)).containsExactly(2);
    }

    @Test
    void publicImageOfTrashedProductIsHidden() {
        product.softDelete(Clock.systemUTC());
        when(repository.findById(5L)).thenReturn(Optional.of(new ProductImage(product, 0, new byte[]{1}, new byte[]{2})));

        assertThatThrownBy(() -> service().publicImage(5L, false)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void unknownPublicImageGivesNotFound() {
        when(repository.findById(5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service().publicImage(5L, false)).isInstanceOf(NotFoundException.class);
    }
}
