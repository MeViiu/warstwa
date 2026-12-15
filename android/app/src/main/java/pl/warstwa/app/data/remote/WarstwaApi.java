package pl.warstwa.app.data.remote;

import java.util.List;

import pl.warstwa.app.data.remote.dto.LoginRequest;
import pl.warstwa.app.data.remote.dto.LoginResponse;
import pl.warstwa.app.data.remote.dto.MaterialDto;
import pl.warstwa.app.data.remote.dto.MaterialRequest;
import pl.warstwa.app.data.remote.dto.ProductDto;
import pl.warstwa.app.data.remote.dto.ProductRequest;
import pl.warstwa.app.data.remote.dto.StockAdjustmentRequest;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;

/** Interfejs REST API backendu Warstwa. */
public interface WarstwaApi {

    @POST("api/v1/auth/login")
    Call<LoginResponse> login(@Body LoginRequest request);

    @GET("api/v1/inventory/materials")
    Call<List<MaterialDto>> getMaterials();

    @POST("api/v1/inventory/materials")
    Call<MaterialDto> createMaterial(@Body MaterialRequest request);

    @PUT("api/v1/inventory/materials/{id}")
    Call<MaterialDto> updateMaterial(@Path("id") long id, @Body MaterialRequest request);

    @PATCH("api/v1/inventory/materials/{id}/stock")
    Call<MaterialDto> adjustMaterialStock(@Path("id") long id, @Body StockAdjustmentRequest request);

    @DELETE("api/v1/inventory/materials/{id}")
    Call<Void> deleteMaterial(@Path("id") long id);

    @GET("api/v1/inventory/products")
    Call<List<ProductDto>> getProducts();

    @POST("api/v1/inventory/products")
    Call<ProductDto> createProduct(@Body ProductRequest request);

    @PUT("api/v1/inventory/products/{id}")
    Call<ProductDto> updateProduct(@Path("id") long id, @Body ProductRequest request);

    @PATCH("api/v1/inventory/products/{id}/stock")
    Call<ProductDto> adjustProductStock(@Path("id") long id, @Body StockAdjustmentRequest request);

    @DELETE("api/v1/inventory/products/{id}")
    Call<Void> deleteProduct(@Path("id") long id);
}