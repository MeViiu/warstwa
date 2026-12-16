package pl.warstwa.app.data.repository;

import androidx.lifecycle.LiveData;

import com.google.gson.Gson;

import java.util.List;

import pl.warstwa.app.common.Resource;
import pl.warstwa.app.data.remote.WarstwaApi;
import pl.warstwa.app.data.remote.dto.EmailDto;

/** Ostatnie maile do klientów (tylko podgląd: wysyła je serwer). */
public class EmailRepository extends BaseRepository {

    private final WarstwaApi api;

    public EmailRepository(WarstwaApi api, Gson gson) {
        super(gson);
        this.api = api;
    }

    public LiveData<Resource<List<EmailDto>>> recent() {
        return enqueue(api.emails());
    }
}
