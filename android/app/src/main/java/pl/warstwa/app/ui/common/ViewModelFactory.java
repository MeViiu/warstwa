package pl.warstwa.app.ui.common;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import pl.warstwa.app.data.local.AppDatabase;
import pl.warstwa.app.data.remote.ApiClient;
import pl.warstwa.app.data.repository.AuthRepository;
import pl.warstwa.app.data.repository.DashboardRepository;
import pl.warstwa.app.data.repository.DiscountRepository;
import pl.warstwa.app.data.repository.EmailRepository;
import pl.warstwa.app.data.repository.EmployeeRepository;
import pl.warstwa.app.data.repository.InventoryRepository;
import pl.warstwa.app.data.repository.OrderRepository;
import pl.warstwa.app.data.repository.PhotoRepository;
import pl.warstwa.app.data.repository.PrintJobRepository;
import pl.warstwa.app.data.repository.PrinterRepository;
import pl.warstwa.app.data.repository.ProductionRepository;
import pl.warstwa.app.data.repository.PurchasingRepository;
import pl.warstwa.app.data.repository.ReportRepository;
import pl.warstwa.app.data.session.SessionManager;
import pl.warstwa.app.ui.dashboard.DashboardViewModel;
import pl.warstwa.app.ui.discounts.DiscountsViewModel;
import pl.warstwa.app.ui.emails.EmailsViewModel;
import pl.warstwa.app.ui.employees.EmployeesViewModel;
import pl.warstwa.app.ui.inventory.InventoryViewModel;
import pl.warstwa.app.ui.inventory.ProductPhotosViewModel;
import pl.warstwa.app.ui.login.LoginViewModel;
import pl.warstwa.app.ui.orders.OrderDetailViewModel;
import pl.warstwa.app.ui.orders.OrdersViewModel;
import pl.warstwa.app.ui.printers.PrintersViewModel;
import pl.warstwa.app.ui.printjobs.PricingViewModel;
import pl.warstwa.app.ui.printjobs.PrintJobsViewModel;
import pl.warstwa.app.ui.production.ProductionViewModel;
import pl.warstwa.app.ui.purchasing.PurchasingViewModel;
import pl.warstwa.app.ui.reports.ReportsViewModel;
import pl.warstwa.app.ui.trash.TrashViewModel;

/** Singleton tworzący ViewModele z ich repozytoriami (ręczne wstrzykiwanie zależności). */
public final class ViewModelFactory implements ViewModelProvider.Factory {

    private static volatile ViewModelFactory instance;

    private final AuthRepository authRepository;
    private final DashboardRepository dashboardRepository;
    private final InventoryRepository inventoryRepository;
    private final PhotoRepository photoRepository;
    private final ProductionRepository productionRepository;
    private final PrinterRepository printerRepository;
    private final OrderRepository orderRepository;
    private final ReportRepository reportRepository;
    private final PurchasingRepository purchasingRepository;
    private final DiscountRepository discountRepository;
    private final EmailRepository emailRepository;
    private final EmployeeRepository employeeRepository;
    private final PrintJobRepository printJobRepository;

    private ViewModelFactory(Application application) {
        ApiClient client = ApiClient.getInstance(application);
        AppDatabase database = AppDatabase.getInstance(application);
        authRepository = new AuthRepository(client.api(), client.gson(), SessionManager.getInstance(application));
        dashboardRepository = new DashboardRepository(client.api(), client.gson());
        inventoryRepository = new InventoryRepository(client.api(), client.gson(), database.materialDao(), database.productDao());
        photoRepository = new PhotoRepository(application, client.api(), client.gson());
        productionRepository = new ProductionRepository(client.api(), client.gson(), database.recipeDao());
        printerRepository = new PrinterRepository(client.api(), client.gson());
        orderRepository = new OrderRepository(client.api(), client.gson());
        reportRepository = new ReportRepository(application, client.api(), client.gson());
        purchasingRepository = new PurchasingRepository(client.api(), client.gson());
        discountRepository = new DiscountRepository(client.api(), client.gson());
        emailRepository = new EmailRepository(client.api(), client.gson());
        employeeRepository = new EmployeeRepository(client.api(), client.gson());
        printJobRepository = new PrintJobRepository(client.api(), client.gson());
    }

    public static ViewModelFactory getInstance(Application application) {
        if (instance == null) {
            synchronized (ViewModelFactory.class) {
                if (instance == null) {
                    instance = new ViewModelFactory(application);
                }
            }
        }
        return instance;
    }

    @NonNull
    @Override
    @SuppressWarnings("unchecked")
    public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
        if (modelClass == EmailsViewModel.class) {
            return (T) new EmailsViewModel(emailRepository);
        }
        if (modelClass == LoginViewModel.class) {
            return (T) new LoginViewModel(authRepository);
        }
        if (modelClass == DashboardViewModel.class) {
            return (T) new DashboardViewModel(dashboardRepository);
        }
        if (modelClass == InventoryViewModel.class) {
            return (T) new InventoryViewModel(inventoryRepository);
        }
        if (modelClass == TrashViewModel.class) {
            return (T) new TrashViewModel(inventoryRepository);
        }
        if (modelClass == ProductPhotosViewModel.class) {
            return (T) new ProductPhotosViewModel(photoRepository);
        }
        if (modelClass == ProductionViewModel.class) {
            return (T) new ProductionViewModel(productionRepository);
        }
        if (modelClass == PrintersViewModel.class) {
            return (T) new PrintersViewModel(printerRepository);
        }
        if (modelClass == OrdersViewModel.class) {
            return (T) new OrdersViewModel(orderRepository);
        }
        if (modelClass == OrderDetailViewModel.class) {
            return (T) new OrderDetailViewModel(orderRepository);
        }
        if (modelClass == ReportsViewModel.class) {
            return (T) new ReportsViewModel(reportRepository);
        }
        if (modelClass == PurchasingViewModel.class) {
            return (T) new PurchasingViewModel(purchasingRepository);
        }
        if (modelClass == DiscountsViewModel.class) {
            return (T) new DiscountsViewModel(discountRepository);
        }
        if (modelClass == EmployeesViewModel.class) {
            return (T) new EmployeesViewModel(employeeRepository);
        }
        if (modelClass == PrintJobsViewModel.class) {
            return (T) new PrintJobsViewModel(printJobRepository);
        }
        if (modelClass == PricingViewModel.class) {
            return (T) new PricingViewModel(printJobRepository);
        }
        throw new IllegalArgumentException("Nieznany ViewModel: " + modelClass.getName());
    }
}