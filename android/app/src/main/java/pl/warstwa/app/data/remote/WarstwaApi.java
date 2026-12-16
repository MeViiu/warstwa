package pl.warstwa.app.data.remote;

import java.util.List;

import okhttp3.MultipartBody;
import okhttp3.ResponseBody;
import pl.warstwa.app.data.remote.dto.DashboardDto;
import pl.warstwa.app.data.remote.dto.DiscountDto;
import pl.warstwa.app.data.remote.dto.DiscountRequest;
import pl.warstwa.app.data.remote.dto.EmailDto;
import pl.warstwa.app.data.remote.dto.EmployeeDto;
import pl.warstwa.app.data.remote.dto.EmployeeRequest;
import pl.warstwa.app.data.remote.dto.LoginRequest;
import pl.warstwa.app.data.remote.dto.LoginResponse;
import pl.warstwa.app.data.remote.dto.MaterialDto;
import pl.warstwa.app.data.remote.dto.MaterialRequest;
import pl.warstwa.app.data.remote.dto.OrderDto;
import pl.warstwa.app.data.remote.dto.OrderStatusRequest;
import pl.warstwa.app.data.remote.dto.PricingDto;
import pl.warstwa.app.data.remote.dto.PrintJobStatusRequest;
import pl.warstwa.app.data.remote.dto.PrintRequestDto;
import pl.warstwa.app.data.remote.dto.PrinterStatusDto;
import pl.warstwa.app.data.remote.dto.ProduceRequest;
import pl.warstwa.app.data.remote.dto.ProductDto;
import pl.warstwa.app.data.remote.dto.ProductRequest;
import pl.warstwa.app.data.remote.dto.ProductionRunDto;
import pl.warstwa.app.data.remote.dto.PurchaseOrderDto;
import pl.warstwa.app.data.remote.dto.PurchaseStatusRequest;
import pl.warstwa.app.data.remote.dto.RecipeDto;
import pl.warstwa.app.data.remote.dto.RefundDto;
import pl.warstwa.app.data.remote.dto.RefundRequest;
import pl.warstwa.app.data.remote.dto.SalesReportDto;
import pl.warstwa.app.data.remote.dto.StockAdjustmentRequest;
import pl.warstwa.app.data.remote.dto.SuggestionDto;
import pl.warstwa.app.data.remote.dto.SupplierDto;
import pl.warstwa.app.data.remote.dto.SupplierRequest;
import pl.warstwa.app.data.remote.dto.TrashDto;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Multipart;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Part;
import retrofit2.http.Path;
import retrofit2.http.Query;

/** Interfejs REST API backendu Warstwa. */
public interface WarstwaApi {

    @POST("api/v1/auth/login")
    Call<LoginResponse> login(@Body LoginRequest request);

    @GET("api/v1/dashboard")
    Call<DashboardDto> getDashboard();

    @GET("api/v1/materials")
    Call<List<MaterialDto>> getMaterials();

    @POST("api/v1/materials")
    Call<MaterialDto> createMaterial(@Body MaterialRequest request);

    @PUT("api/v1/materials/{id}")
    Call<MaterialDto> updateMaterial(@Path("id") long id, @Body MaterialRequest request);

    @POST("api/v1/materials/{id}/restock")
    Call<MaterialDto> adjustMaterialStock(@Path("id") long id, @Body StockAdjustmentRequest request);

    @DELETE("api/v1/materials/{id}")
    Call<Void> deleteMaterial(@Path("id") long id);

    @GET("api/v1/materials/trash")
    Call<List<TrashDto>> getMaterialsTrash();

    @POST("api/v1/materials/{id}/restore")
    Call<Void> restoreMaterial(@Path("id") long id);

    @DELETE("api/v1/materials/{id}/permanent")
    Call<Void> deleteMaterialPermanently(@Path("id") long id);

    @GET("api/v1/products")
    Call<List<ProductDto>> getProducts();

    @GET("api/v1/products/{id}")
    Call<ProductDto> getProduct(@Path("id") long id);

    @POST("api/v1/products")
    Call<ProductDto> createProduct(@Body ProductRequest request);

    @PUT("api/v1/products/{id}")
    Call<ProductDto> updateProduct(@Path("id") long id, @Body ProductRequest request);

    @POST("api/v1/products/{id}/restock")
    Call<ProductDto> adjustProductStock(@Path("id") long id, @Body StockAdjustmentRequest request);

    @DELETE("api/v1/products/{id}")
    Call<Void> deleteProduct(@Path("id") long id);

    @GET("api/v1/products/trash")
    Call<List<TrashDto>> getProductsTrash();

    @POST("api/v1/products/{id}/restore")
    Call<Void> restoreProduct(@Path("id") long id);

    @DELETE("api/v1/products/{id}/permanent")
    Call<Void> deleteProductPermanently(@Path("id") long id);

    @Multipart
    @POST("api/v1/products/{id}/images")
    Call<ProductDto> uploadProductImage(@Path("id") long id, @Part MultipartBody.Part file);

    @POST("api/v1/products/{id}/images/{imageId}/main")
    Call<ProductDto> setMainProductImage(@Path("id") long id, @Path("imageId") long imageId);

    @DELETE("api/v1/products/{id}/images/{imageId}")
    Call<ProductDto> deleteProductImage(@Path("id") long id, @Path("imageId") long imageId);

    @GET("api/v1/public/images/{id}?size=thumb")
    Call<ResponseBody> downloadImage(@Path("id") long imageId);

    @GET("api/v1/recipes")
    Call<List<RecipeDto>> getRecipes();

    @POST("api/v1/recipes/{id}/produce")
    Call<ProductionRunDto> produce(@Path("id") long id, @Body ProduceRequest request);

    @GET("api/v1/printers/status")
    Call<List<PrinterStatusDto>> getPrinterStatuses();

    @GET("api/v1/orders")
    Call<List<OrderDto>> getOrders();

    @GET("api/v1/orders/{id}")
    Call<OrderDto> getOrder(@Path("id") long id);

    @PATCH("api/v1/orders/{id}/status")
    Call<OrderDto> changeOrderStatus(@Path("id") long id, @Body OrderStatusRequest request);

    @GET("api/v1/orders/{id}/refunds")
    Call<List<RefundDto>> getOrderRefunds(@Path("id") long id);

    @POST("api/v1/orders/{id}/refunds")
    Call<RefundDto> refundOrder(@Path("id") long id, @Body RefundRequest request);

    @GET("api/v1/reports/sales")
    Call<SalesReportDto> getSalesReport(@Query("from") String from, @Query("to") String to);

    @GET("api/v1/reports/sales/csv")
    Call<ResponseBody> exportSalesReportCsv(@Query("from") String from, @Query("to") String to);

    @GET("api/v1/purchase-orders")
    Call<List<PurchaseOrderDto>> getPurchaseOrders();

    @GET("api/v1/purchase-orders/suggestions")
    Call<List<SuggestionDto>> getPurchaseSuggestions();

    @GET("api/v1/suppliers")
    Call<List<SupplierDto>> getSuppliers();

    @POST("api/v1/suppliers")
    Call<SupplierDto> createSupplier(@Body SupplierRequest request);

    @POST("api/v1/purchase-orders/from-suggestions")
    Call<PurchaseOrderDto> createPurchaseFromSuggestions(@Query("supplierId") long supplierId);

    @PATCH("api/v1/purchase-orders/{id}/status")
    Call<PurchaseOrderDto> changePurchaseOrderStatus(@Path("id") long id, @Body PurchaseStatusRequest request);

    @GET("api/v1/discount-codes")
    Call<List<DiscountDto>> getDiscountCodes();

    @POST("api/v1/discount-codes")
    Call<DiscountDto> createDiscountCode(@Body DiscountRequest request);

    @PUT("api/v1/discount-codes/{id}")
    Call<DiscountDto> updateDiscountCode(@Path("id") long id, @Body DiscountRequest request);

    @DELETE("api/v1/discount-codes/{id}")
    Call<Void> deleteDiscountCode(@Path("id") long id);

    @GET("api/v1/emails")
    Call<List<EmailDto>> emails();

    @GET("api/v1/employees")
    Call<List<EmployeeDto>> getEmployees();

    @POST("api/v1/employees")
    Call<EmployeeDto> createEmployee(@Body EmployeeRequest request);

    @PUT("api/v1/employees/{id}")
    Call<EmployeeDto> updateEmployee(@Path("id") long id, @Body EmployeeRequest request);

    @GET("api/v1/print-requests")
    Call<List<PrintRequestDto>> getPrintRequests();

    @PATCH("api/v1/print-requests/{id}/status")
    Call<PrintRequestDto> changePrintRequestStatus(@Path("id") long id, @Body PrintJobStatusRequest request);

    @POST("api/v1/print-requests/{id}/refunds")
    Call<RefundDto> refundPrintRequest(@Path("id") long id, @Body RefundRequest request);

    @GET("api/v1/print-requests/{id}/plates/{plate}/thumbnail")
    Call<ResponseBody> getPrintRequestPlateThumbnail(@Path("id") long id, @Path("plate") int plate);

    @GET("api/v1/pricing")
    Call<PricingDto> getPricing();

    @PUT("api/v1/pricing")
    Call<PricingDto> updatePricing(@Body PricingDto pricing);
}