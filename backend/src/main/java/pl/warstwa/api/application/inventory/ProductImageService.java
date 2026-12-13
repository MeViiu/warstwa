package pl.warstwa.api.application.inventory;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.common.NotFoundException;
import pl.warstwa.api.domain.inventory.Product;
import pl.warstwa.api.domain.inventory.ProductImage;
import pl.warstwa.api.infrastructure.persistence.ImageRef;
import pl.warstwa.api.infrastructure.persistence.ProductImageRepository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Galeria produktu: dodawanie, usuwanie i wybór zdjęcia głównego (pierwszego w kolejności). */
@Service
public class ProductImageService {

    public static final int MAX_IMAGES_PER_PRODUCT = 8;

    private final ProductImageRepository repository;
    private final ProductService products;
    private final ImageProcessor processor;

    public ProductImageService(ProductImageRepository repository, ProductService products, ImageProcessor processor) {
        this.repository = repository;
        this.products = products;
        this.processor = processor;
    }

    @Transactional
    public List<Long> add(Long productId, byte[] upload) {
        Product product = products.getActive(productId);
        List<ImageRef> existing = repository.findRefsByProductId(productId);
        if (existing.size() >= MAX_IMAGES_PER_PRODUCT) {
            throw new InvalidOperationException("Produkt może mieć najwyżej " + MAX_IMAGES_PER_PRODUCT + " zdjęć");
        }
        ImageProcessor.ProcessedImage image = processor.process(upload);
        repository.save(new ProductImage(product, existing.size(), image.large(), image.thumbnail()));
        return imageIds(productId);
    }

    @Transactional
    public List<Long> remove(Long productId, Long imageId) {
        List<ProductImage> gallery = gallery(productId);
        ProductImage removed = find(gallery, imageId);
        repository.delete(removed);
        gallery.remove(removed);
        renumber(gallery);
        return imageIds(productId);
    }

    /** Ustawia zdjęcie jako pierwsze: to ono jest na liście produktów i w udostępnieniach. */
    @Transactional
    public List<Long> makeMain(Long productId, Long imageId) {
        List<ProductImage> gallery = gallery(productId);
        ProductImage main = find(gallery, imageId);
        gallery.remove(main);
        gallery.add(0, main);
        renumber(gallery);
        return imageIds(productId);
    }

    @Transactional(readOnly = true)
    public List<Long> imageIds(Long productId) {
        return repository.findRefsByProductId(productId).stream().map(ImageRef::imageId).toList();
    }

    /** Zdjęcia wszystkich produktów naraz (jedno zapytanie zamiast jednego na produkt). */
    @Transactional(readOnly = true)
    public Map<Long, List<Long>> imageIdsByProduct() {
        Map<Long, List<Long>> result = new LinkedHashMap<>();
        for (ImageRef ref : repository.findAllRefs()) {
            result.computeIfAbsent(ref.productId(), id -> new ArrayList<>()).add(ref.imageId());
        }
        return result;
    }

    /** Obraz dla sklepu: tylko produktu, który nie leży w koszu. */
    @Transactional(readOnly = true)
    public byte[] publicImage(Long imageId, boolean thumbnail) {
        ProductImage image = repository.findById(imageId)
                .filter(found -> !found.getProduct().isDeleted())
                .orElseThrow(() -> new NotFoundException("Zdjęcie", imageId));
        return thumbnail ? image.getThumbnail() : image.getLarge();
    }

    private List<ProductImage> gallery(Long productId) {
        products.getActive(productId);
        return new ArrayList<>(repository.findByProductIdOrderByPositionAscIdAsc(productId));
    }

    private static ProductImage find(List<ProductImage> gallery, Long imageId) {
        return gallery.stream().filter(image -> image.getId().equals(imageId)).findFirst()
                .orElseThrow(() -> new NotFoundException("Zdjęcie", imageId));
    }

    private static void renumber(List<ProductImage> gallery) {
        for (int i = 0; i < gallery.size(); i++) {
            gallery.get(i).moveTo(i);
        }
    }
}
