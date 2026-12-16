package pl.warstwa.app.ui.reports;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.io.File;
import java.time.LocalDate;
import java.util.function.Supplier;

import pl.warstwa.app.common.Event;
import pl.warstwa.app.data.remote.dto.SalesReportDto;
import pl.warstwa.app.data.repository.ReportRepository;
import pl.warstwa.app.domain.ReportPeriod;
import pl.warstwa.app.ui.common.BaseViewModel;

/** Raport sprzedaży za wybrany okres i eksport tego samego okresu do CSV. */
public final class ReportsViewModel extends BaseViewModel {

    private final ReportRepository repository;
    private final Supplier<LocalDate> today;
    private final MutableLiveData<ReportPeriod> period = new MutableLiveData<>(ReportPeriod.LAST_30_DAYS);
    private final MutableLiveData<SalesReportDto> report = new MutableLiveData<>();
    private final MutableLiveData<Event<File>> exported = new MutableLiveData<>();

    public ReportsViewModel(ReportRepository repository) {
        this(repository, LocalDate::now);
    }

    ReportsViewModel(ReportRepository repository, Supplier<LocalDate> today) {
        this.repository = repository;
        this.today = today;
    }

    public LiveData<ReportPeriod> period() {
        return period;
    }

    public LiveData<SalesReportDto> report() {
        return report;
    }

    /** Gotowy plik CSV do udostępnienia (jednorazowe zdarzenie). */
    public LiveData<Event<File>> exported() {
        return exported;
    }

    public void select(ReportPeriod selected) {
        period.setValue(selected);
        refresh();
    }

    public void refresh() {
        ReportPeriod current = current();
        LocalDate now = today.get();
        track(repository.report(current.from(now), current.to(now)), report::setValue);
    }

    public void exportCsv() {
        ReportPeriod current = current();
        LocalDate now = today.get();
        track(repository.exportCsv(current.from(now), current.to(now)), file -> exported.setValue(new Event<>(file)));
    }

    private ReportPeriod current() {
        ReportPeriod value = period.getValue();
        return value == null ? ReportPeriod.LAST_30_DAYS : value;
    }
}
