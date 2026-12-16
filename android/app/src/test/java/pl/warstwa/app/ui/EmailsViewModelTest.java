package pl.warstwa.app.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.lifecycle.MutableLiveData;

import org.junit.Rule;
import org.junit.Test;

import java.util.Collections;

import pl.warstwa.app.common.Resource;
import pl.warstwa.app.data.remote.dto.EmailDto;
import pl.warstwa.app.data.repository.EmailRepository;
import pl.warstwa.app.ui.emails.EmailsViewModel;

public class EmailsViewModelTest {

    @Rule
    public final InstantTaskExecutorRule instantExecutor = new InstantTaskExecutorRule();

    @Test
    public void listShowsDeliveryState() {
        EmailRepository repository = mock(EmailRepository.class);
        EmailDto failed = new EmailDto(1, "anna@example.com", "Zlecenie", "treść", "FAILED", 5, "SMTP", null, null);
        when(repository.recent()).thenReturn(new MutableLiveData<>(Resource.success(Collections.singletonList(failed))));
        EmailsViewModel viewModel = new EmailsViewModel(repository);

        viewModel.refresh();
        viewModel.emails().observeForever(value -> { });

        assertEquals("Błąd wysyłki", viewModel.emails().getValue().get(0).statusLabel());
        assertTrue(failed.problem());
        assertFalse(new EmailDto(2, "a@b.pl", "T", "x", "LOGGED", 0, null, null, null).problem());
        assertEquals("Bez wysyłki (brak poczty)", new EmailDto(2, "a@b.pl", "T", "x", "LOGGED", 0, null, null, null).statusLabel());
        assertEquals("Czeka na wysłanie", new EmailDto(3, "a@b.pl", "T", "x", "PENDING", 0, null, null, null).statusLabel());
    }
}
