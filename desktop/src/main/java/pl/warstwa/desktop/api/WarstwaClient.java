package pl.warstwa.desktop.api;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import pl.warstwa.desktop.api.dto.StaffDtos.Dashboard;
import pl.warstwa.desktop.api.dto.StaffDtos.LoginRequest;
import pl.warstwa.desktop.api.dto.StaffDtos.LoginResult;
import pl.warstwa.desktop.api.dto.StaffDtos.Material;
import pl.warstwa.desktop.api.dto.StaffDtos.ModelLink;
import pl.warstwa.desktop.api.dto.StaffDtos.Order;
import pl.warstwa.desktop.api.dto.StaffDtos.PrintRequest;
import pl.warstwa.desktop.api.dto.StaffDtos.PrintStatusRequest;
import pl.warstwa.desktop.api.dto.StaffDtos.Product;
import pl.warstwa.desktop.api.dto.StaffDtos.Refund;
import pl.warstwa.desktop.api.dto.StaffDtos.RefundRequest;
import pl.warstwa.desktop.api.dto.StaffDtos.StatusRequest;

import java.util.List;

/** Logowanie, pulpit, zamówienia, zlecenia druku z plików i zwroty. */
@Component
public class WarstwaClient {

    private final ApiTransport api;

    public WarstwaClient(ApiTransport api) {
        this.api = api;
    }

    /** Logowanie bez tokenu; złe hasło i blokada po wielu próbach mają własne komunikaty serwera. */
    public LoginResult login(String username, String password) {
        return api.anonymousPost("/api/v1/auth/login", new LoginRequest(username, password), LoginResult.class);
    }

    public Dashboard dashboard() {
        return api.get("/api/v1/dashboard", Dashboard.class);
    }

    public List<PrintRequest> printRequests() {
        return api.list("/api/v1/print-requests", new ParameterizedTypeReference<>() {
        });
    }

    public PrintRequest printRequest(long id) {
        return api.get("/api/v1/print-requests/{id}", PrintRequest.class, id);
    }

    public PrintRequest changePrintStatus(long id, String status, String note) {
        return api.send(HttpMethod.PATCH, "/api/v1/print-requests/{id}/status", new PrintStatusRequest(status, note),
                PrintRequest.class, id);
    }

    public ModelLink modelLink(long id) {
        return api.send(HttpMethod.POST, "/api/v1/print-requests/{id}/model-link", null, ModelLink.class, id);
    }

    /** Plik modelu (do 50 MB) do zapisania na dysku pracownika. */
    public byte[] model(long id) {
        return api.bytes("/api/v1/print-requests/{id}/model", MediaType.APPLICATION_OCTET_STREAM, id);
    }

    /** Podgląd płyty z projektu (PNG przygotowany przez serwer). */
    public byte[] plateThumbnail(long id, int plate) {
        return api.bytes("/api/v1/print-requests/{id}/plates/{plate}/thumbnail", MediaType.IMAGE_PNG, id, plate);
    }

    public List<Refund> printRefunds(long id) {
        return api.list("/api/v1/print-requests/{id}/refunds", new ParameterizedTypeReference<>() {
        }, id);
    }

    public Refund refundPrint(long id, RefundRequest request) {
        return api.send(HttpMethod.POST, "/api/v1/print-requests/{id}/refunds", request, Refund.class, id);
    }

    public List<Order> orders() {
        return api.list("/api/v1/orders", new ParameterizedTypeReference<>() {
        });
    }

    public Order order(long id) {
        return api.get("/api/v1/orders/{id}", Order.class, id);
    }

    public Order changeOrderStatus(long id, String status) {
        return api.send(HttpMethod.PATCH, "/api/v1/orders/{id}/status", new StatusRequest(status), Order.class, id);
    }

    public List<Refund> orderRefunds(long id) {
        return api.list("/api/v1/orders/{id}/refunds", new ParameterizedTypeReference<>() {
        }, id);
    }

    public Refund refundOrder(long id, RefundRequest request) {
        return api.send(HttpMethod.POST, "/api/v1/orders/{id}/refunds", request, Refund.class, id);
    }

    public List<Product> products() {
        return api.list("/api/v1/products", new ParameterizedTypeReference<>() {
        });
    }

    public List<Material> materials() {
        return api.list("/api/v1/materials", new ParameterizedTypeReference<>() {
        });
    }
}
