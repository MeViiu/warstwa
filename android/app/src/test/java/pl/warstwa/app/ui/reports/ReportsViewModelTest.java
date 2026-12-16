package pl.warstwa.app.ui.reports;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import org.junit.Rule;
import org.junit.Test;

import java.io.File;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;

import pl.warstwa.app.common.Resource;
import pl.warstwa.app.data.remote.dto.SalesReportDto;
import pl.warstwa.app.data.repository.ReportRepository;
import pl.warstwa.app.domain.ReportPeriod;

/** Wybór okresu raportu, pobranie raportu i eksport CSV jako jednorazowe zdarzenie. */
public class ReportsViewModelTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 11, 6);

    @Rule
    public final InstantTaskExecutorRule instantExecutor = new InstantTaskExecutorRule();

    private final ReportRepository repository = mock(ReportRepository.class);
    private final ReportsViewModel viewModel = new ReportsViewModel(repository, () -> TODAY);

    private static SalesReportDto report(String from, String net) {
        SalesReportDto.Totals totals = new SalesReportDto.Totals(new BigDecimal(net), new BigDecimal(net),
                BigDecimal.ZERO, 0, new BigDecimal(net), 1, BigDecimal.ZERO, 0, new BigDecimal(net), BigDecimal.ZERO);
        return new SalesReportDto(from, "2026-11-06", totals, null, null, Collections.emptyList(), null);
    }

    private static <T> T latest(LiveData<T> liveData) {
        liveData.observeForever(value -> { });
        return liveData.getValue();
    }

    @Test
    public void startsWithLast30DaysAndSwitchesPeriod() {
        when(repository.report(LocalDate.of(2026, 10, 8), TODAY))
                .thenReturn(new MutableLiveData<>(Resource.success(report("2026-10-08", "120"))));
        when(repository.report(LocalDate.of(2026, 11, 1), TODAY))
                .thenReturn(new MutableLiveData<>(Resource.success(report("2026-11-01", "40"))));

        viewModel.refresh();
        assertEquals("2026-10-08", latest(viewModel.report()).from());

        viewModel.select(ReportPeriod.THIS_MONTH);
        assertEquals(ReportPeriod.THIS_MONTH, latest(viewModel.period()));
        assertEquals(new BigDecimal("40"), latest(viewModel.report()).totals().net());
        assertEquals(0, latest(viewModel.report()).safeDays().size());
        assertEquals(0, latest(viewModel.report()).safeMethods().size());
    }

    @Test
    public void exportedFileIsDeliveredOnce() {
        File csv = new File("sprzedaz.csv");
        when(repository.exportCsv(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31)))
                .thenReturn(new MutableLiveData<>(Resource.success(csv)));
        when(repository.report(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31)))
                .thenReturn(new MutableLiveData<>(Resource.success(report("2026-10-01", "0"))));
        viewModel.select(ReportPeriod.PREVIOUS_MONTH);

        viewModel.exportCsv();

        assertEquals(csv, latest(viewModel.exported()).getContentIfNotHandled());
        assertNull(latest(viewModel.exported()).getContentIfNotHandled());
    }

    @Test
    public void serverErrorIsShownAsMessage() {
        when(repository.report(LocalDate.of(2026, 10, 8), TODAY))
                .thenReturn(new MutableLiveData<>(Resource.error("Nie masz uprawnień do tej operacji.")));

        viewModel.refresh();

        assertNull(latest(viewModel.report()));
        assertEquals("Nie masz uprawnień do tej operacji.",
                latest(viewModel.messages()).getContentIfNotHandled().resolve(null));
    }
}
