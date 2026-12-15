package pl.warstwa.app.data.repository;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;

import java.io.IOException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;

import okhttp3.ResponseBody;
import pl.warstwa.app.common.Resource;
import pl.warstwa.app.data.remote.dto.Problem;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public abstract class BaseRepository {

    protected final Gson gson;

    protected BaseRepository(Gson gson) {
        this.gson = gson;
    }

    protected <T> LiveData<Resource<T>> enqueue(Call<T> call) {
        MutableLiveData<Resource<T>> result = new MutableLiveData<>(Resource.loading());
        call.enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<T> c, @NonNull Response<T> response) {
                if (response.isSuccessful()) {
                    result.postValue(Resource.success(response.body()));
                } else {
                    result.postValue(Resource.error(parseError(response)));
                }
            }

            @Override
            public void onFailure(@NonNull Call<T> c, @NonNull Throwable t) {
                result.postValue(Resource.error(mapFailure(t)));
            }
        });
        return result;
    }

    protected String parseError(Response<?> response) {
        try (ResponseBody body = response.errorBody()) {
            if (body != null) {
                String json = body.string();
                if (!json.isBlank()) {
                    Problem problem = gson.fromJson(json, Problem.class);
                    if (problem != null) {
                        return problem.describe();
                    }
                }
            }
        } catch (IOException | JsonSyntaxException ignored) {
        }
        return switch (response.code()) {
            case 400 -> "Nieprawidłowe dane żądania";
            case 401 -> "Sesja wygasła lub błędny login i hasło";
            case 403 -> "Brak uprawnień do wykonania tej operacji";
            case 404 -> "Nie znaleziono żądanego zasobu";
            case 409 -> "Konflikt danych — operacja nie może zostać wykonana";
            default -> "Błąd serwera (HTTP " + response.code() + ")";
        };
    }

    protected String mapFailure(Throwable t) {
        if (t instanceof SocketTimeoutException) {
            return "Przekroczono czas oczekiwania na odpowiedź serwera";
        }
        if (t instanceof UnknownHostException || t instanceof IOException) {
            return "Brak połączenia z serwerem pracowni";
        }
        return "Nieoczekiwany błąd komunikacji z serwerem";
    }
}