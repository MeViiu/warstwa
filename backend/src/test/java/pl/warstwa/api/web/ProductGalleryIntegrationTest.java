package pl.warstwa.api.web;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;
import pl.warstwa.api.IntegrationTestBase;
import pl.warstwa.api.domain.employee.Role;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static pl.warstwa.api.domain.employee.Role.OPERATOR;
import static pl.warstwa.api.domain.employee.Role.OWNER;
import static pl.warstwa.api.domain.employee.Role.WAREHOUSE;

/** Opis produktu w sklepie i galeria zdjęć: od wgrania w aplikacji po wyświetlenie w sklepie. */
class ProductGalleryIntegrationTest extends IntegrationTestBase {

    private long productId;

    @BeforeEach
    void createProduct() throws Exception {
        Map<String, Object> body = new HashMap<>(Map.of("sku", "GAL-1", "name", "Wazon", "nameEn", "Vase", "price", 49,
                "quantity", 3, "minQuantity", 1));
        body.putAll(Map.of("category", "HOME", "description", "Skręcany wazon", "descriptionEn", "Twisted vase",
                "material", "PLA", "color", "biały", "featured", true, "leadTimeDays", 4));
        productId = idFrom(postAs(OWNER, "/api/v1/products", body).andExpect(status().isCreated()));
    }

    private static byte[] png() throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(64, 48, BufferedImage.TYPE_INT_RGB), "png", bytes);
        return bytes.toByteArray();
    }

    private ResultActions upload(Role role, byte[] content) throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "zdjecie.png", MediaType.IMAGE_PNG_VALUE, content);
        return mvc.perform(multipart("/api/v1/products/" + productId + "/images").file(file).with(as(role)));
    }

    private long uploadedImage() throws Exception {
        JsonNode ids = json(upload(WAREHOUSE, png()).andExpect(status().isOk()));
        return ids.get(ids.size() - 1).asLong();
    }

    private JsonNode publicProduct() throws Exception {
        for (JsonNode node : json(mvc.perform(get("/api/v1/public/products")))) {
            if (node.get("sku").asText().equals("GAL-1")) {
                return node;
            }
        }
        throw new AssertionError("Produktu nie ma w publicznym katalogu");
    }

    @Test
    void shopSeesListingButNoInternalData() throws Exception {
        JsonNode product = publicProduct();

        assertThat(product.get("category").asText()).isEqualTo("HOME");
        assertThat(product.get("descriptionEn").asText()).isEqualTo("Twisted vase");
        assertThat(product.get("material").asText()).isEqualTo("PLA");
        assertThat(product.get("featured").asBoolean()).isTrue();
        assertThat(product.get("leadTimeDays").asInt()).isEqualTo(4);
        assertThat(product.get("createdAt").asText()).isNotBlank();
        assertThat(product.has("location")).isFalse();
        assertThat(product.has("minQuantity")).isFalse();
        assertThat(product.has("id")).isFalse();
    }

    @Test
    void uploadedPhotoIsServedPubliclyAsCachedJpeg() throws Exception {
        long imageId = uploadedImage();

        assertThat(publicProduct().get("imageIds").get(0).asLong()).isEqualTo(imageId);
        byte[] large = mvc.perform(get("/api/v1/public/images/" + imageId))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", MediaType.IMAGE_JPEG_VALUE))
                .andExpect(header().string("Cache-Control", org.hamcrest.Matchers.containsString("immutable")))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(large[0] & 0xFF).isEqualTo(0xFF);
        assertThat(large[1] & 0xFF).isEqualTo(0xD8);
        mvc.perform(get("/api/v1/public/images/" + imageId).param("size", "thumb")).andExpect(status().isOk());
    }

    @Test
    void anythingButAPhotoIsRejected() throws Exception {
        upload(WAREHOUSE, "<svg onload=alert(1)>".getBytes(StandardCharsets.UTF_8))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Dozwolone są tylko zdjęcia JPG i PNG"));
    }

    @Test
    void operatorCannotChangeGallery() throws Exception {
        upload(OPERATOR, png()).andExpect(status().isForbidden());
    }

    @Test
    void mainPhotoMovesToFrontAndRemovalKeepsOrder() throws Exception {
        long first = uploadedImage();
        long second = uploadedImage();
        long third = uploadedImage();

        postAs(WAREHOUSE, "/api/v1/products/" + productId + "/images/" + third + "/main", Map.of())
                .andExpect(jsonPath("$[0]").value(third))
                .andExpect(jsonPath("$[1]").value(first))
                .andExpect(jsonPath("$[2]").value(second));
        deleteAs(WAREHOUSE, "/api/v1/products/" + productId + "/images/" + first)
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[1]").value(second));
        getAs(WAREHOUSE, "/api/v1/products/" + productId).andExpect(jsonPath("$.imageIds[0]").value(third));
    }

    @Test
    void galleryIsLimitedToEightPhotos() throws Exception {
        for (int i = 0; i < 8; i++) {
            uploadedImage();
        }

        upload(WAREHOUSE, png())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Produkt może mieć najwyżej 8 zdjęć"));
    }

    @Test
    void photosOfTrashedProductAreHiddenFromShop() throws Exception {
        long imageId = uploadedImage();

        deleteAs(OWNER, "/api/v1/products/" + productId).andExpect(status().isNoContent());

        mvc.perform(get("/api/v1/public/images/" + imageId)).andExpect(status().isNotFound());
    }

    @Test
    void invalidLeadTimeIsRejectedByValidation() throws Exception {
        Map<String, Object> body = Map.of("sku", "GAL-2", "name", "Wazon 2", "price", 10, "quantity", 0,
                "minQuantity", 0, "leadTimeDays", 0);

        postAs(OWNER, "/api/v1/products", body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.leadTimeDays").exists());
    }
}
