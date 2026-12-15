package pl.warstwa.app.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import org.junit.Rule;
import org.junit.Test;

import pl.warstwa.app.common.Event;
import pl.warstwa.app.common.Resource;
import pl.warstwa.app.common.UiMessage;
import pl.warstwa.app.data.remote.dto.LoginResponse;
import pl.warstwa.app.data.repository.AuthRepository;
import pl.warstwa.app.ui.login.LoginViewModel;

/** ViewModele testowane bez Androida: repozytoria są atrapami, a LiveData działa synchronicznie. */
public class ViewModelsTest {

    @Rule
    public final InstantTaskExecutorRule instantExecutor = new InstantTaskExecutorRule();

    private static <T> T latest(LiveData<T> liveData) {
        liveData.observeForever(value -> { });
        return liveData.getValue();
    }

    @Test
    public void loginWithEmptyFieldsShowsMessageWithoutCallingServer() {
        AuthRepository repository = mock(AuthRepository.class);
        LoginViewModel viewModel = new LoginViewModel(repository);

        viewModel.login(" ", "");

        Event<UiMessage> event = latest(viewModel.messages());
        assertNotNull(event);
        assertNotNull(event.getContentIfNotHandled());
        verify(repository, never()).login(anyString(), anyString());
    }

    @Test
    public void successfulLoginEmitsNavigationEvent() {
        AuthRepository repository = mock(AuthRepository.class);
        MutableLiveData<Resource<LoginResponse>> response = new MutableLiveData<>(Resource.loading());
        when(repository.login("anna", "haslo")).thenReturn(response);
        LoginViewModel viewModel = new LoginViewModel(repository);

        viewModel.login(" anna ", "haslo");
        assertTrue(latest(viewModel.busy()));
        response.setValue(Resource.success(new LoginResponse("jwt", "2026-11-03T20:00:00Z", "anna", "Anna", "SALES")));

        assertFalse(latest(viewModel.busy()));
        assertEquals(Boolean.TRUE, latest(viewModel.loggedIn()).getContentIfNotHandled());
    }

    @Test
    public void failedLoginShowsServerMessage() {
        AuthRepository repository = mock(AuthRepository.class);
        when(repository.login("anna", "zle")).thenReturn(new MutableLiveData<>(Resource.error("Nieprawidłowy login lub hasło")));
        LoginViewModel viewModel = new LoginViewModel(repository);

        viewModel.login("anna", "zle");

        assertEquals("Nieprawidłowy login lub hasło",
                latest(viewModel.messages()).getContentIfNotHandled().resolve(null));
        assertNull(latest(viewModel.loggedIn()));
    }
}