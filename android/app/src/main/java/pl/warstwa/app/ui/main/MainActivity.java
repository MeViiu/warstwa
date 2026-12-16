package pl.warstwa.app.ui.main;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;

import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import pl.warstwa.app.R;
import pl.warstwa.app.data.session.SessionManager;
import pl.warstwa.app.data.session.StaffRole;
import pl.warstwa.app.databinding.ActivityMainBinding;
import pl.warstwa.app.ui.common.SecureActivity;
import pl.warstwa.app.ui.dashboard.DashboardFragment;
import pl.warstwa.app.ui.discounts.DiscountsFragment;
import pl.warstwa.app.ui.emails.EmailsFragment;
import pl.warstwa.app.ui.employees.EmployeesFragment;
import pl.warstwa.app.ui.inventory.InventoryFragment;
import pl.warstwa.app.ui.login.LoginActivity;
import pl.warstwa.app.ui.orders.OrdersFragment;
import pl.warstwa.app.ui.printers.PrintersFragment;
import pl.warstwa.app.ui.printjobs.PricingFragment;
import pl.warstwa.app.ui.printjobs.PrintJobsFragment;
import pl.warstwa.app.ui.production.ProductionFragment;
import pl.warstwa.app.ui.purchasing.PurchasingFragment;
import pl.warstwa.app.ui.reports.ReportsFragment;
import pl.warstwa.app.ui.trash.TrashFragment;

/** Główny ekran z dolną nawigacją. Zakładki zależą od roli zalogowanego pracownika. */
public final class MainActivity extends SecureActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SessionManager session = SessionManager.getInstance(this);
        if (!session.isLoggedIn()) {
            openLogin();
            return;
        }
        ActivityMainBinding binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        StaffRole role = session.role();
        binding.toolbar.setSubtitle(session.fullName() + " · " + role.displayName());
        Menu toolbarMenu = binding.toolbar.getMenu();
        toolbarMenu.findItem(R.id.action_print_jobs).setVisible(role.canHandlePrintJobs());
        toolbarMenu.findItem(R.id.action_pricing).setVisible(role.canEditPricing());
        toolbarMenu.findItem(R.id.action_purchasing).setVisible(role.canPurchase());
        toolbarMenu.findItem(R.id.action_discounts).setVisible(role.canManageDiscounts());
        toolbarMenu.findItem(R.id.action_emails).setVisible(role.canSeeEmployees());
        toolbarMenu.findItem(R.id.action_employees).setVisible(role.canSeeEmployees());
        toolbarMenu.findItem(R.id.action_reports).setVisible(role.canSeeReports());
        toolbarMenu.findItem(R.id.action_trash).setVisible(role.canUseTrash());
        binding.toolbar.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.action_print_jobs) {
                openOnTop(new PrintJobsFragment());
                return true;
            }
            if (id == R.id.action_pricing) {
                openOnTop(new PricingFragment());
                return true;
            }
            if (id == R.id.action_purchasing) {
                openOnTop(new PurchasingFragment());
                return true;
            }
            if (id == R.id.action_discounts) {
                openOnTop(new DiscountsFragment());
                return true;
            }
            if (id == R.id.action_emails) {
                openOnTop(new EmailsFragment());
                return true;
            }
            if (id == R.id.action_employees) {
                openOnTop(new EmployeesFragment());
                return true;
            }
            if (id == R.id.action_reports) {
                openOnTop(new ReportsFragment());
                return true;
            }
            if (id == R.id.action_trash) {
                openOnTop(new TrashFragment());
                return true;
            }
            if (id == R.id.action_logout) {
                session.clear();
                openLogin();
                return true;
            }
            return false;
        });

        Menu menu = binding.bottomNav.getMenu();
        menu.findItem(R.id.nav_orders).setVisible(role.canHandleOrders());
        menu.findItem(R.id.nav_production).setVisible(role.canSeeProductionWarehouse());
        menu.findItem(R.id.nav_printers).setVisible(role.canSeeProductionWarehouse());
        binding.bottomNav.setOnItemSelectedListener(item -> {
            show(fragmentFor(item.getItemId()));
            return true;
        });
        if (savedInstanceState == null) {
            binding.bottomNav.setSelectedItemId(R.id.nav_dashboard);
        }
        session.sessionExpired().observe(this, event -> {
            if (event.getContentIfNotHandled() != null) {
                openLogin();
            }
        });
    }

    private static Fragment fragmentFor(int itemId) {
        if (itemId == R.id.nav_dashboard) {
            return new DashboardFragment();
        }
        if (itemId == R.id.nav_orders) {
            return new OrdersFragment();
        }
        if (itemId == R.id.nav_production) {
            return new ProductionFragment();
        }
        if (itemId == R.id.nav_printers) {
            return new PrintersFragment();
        }
        return new InventoryFragment();
    }

    /** Zmiana zakładki zamyka otwarte szczegóły (np. zamówienia), żeby „wstecz” nie wracało do innej zakładki. */
    private void show(Fragment fragment) {
        FragmentManager fragments = getSupportFragmentManager();
        fragments.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
        fragments.beginTransaction().replace(R.id.fragment_container, fragment).commit();
    }

    /** Ekran spoza dolnej nawigacji: „wstecz” wraca do bieżącej zakładki. */
    private void openOnTop(Fragment fragment) {
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .addToBackStack(null)
                .commit();
    }

    private void openLogin() {
        startActivity(new Intent(this, LoginActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK));
        finish();
    }
}