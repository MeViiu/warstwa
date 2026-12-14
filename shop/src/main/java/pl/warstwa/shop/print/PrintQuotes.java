package pl.warstwa.shop.print;

import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Wyceny tego odwiedzającego: numer wyceny i jej klucz. Klucz zostaje w sesji na serwerze,
 * więc cudzej wyceny nie da się otworzyć, znając sam numer z adresu.
 */
public class PrintQuotes implements Serializable {

    static final int LIMIT = 10;

    private final Map<Long, String> tokens = new LinkedHashMap<>();

    public synchronized void remember(long id, String token) {
        tokens.put(id, token);
        while (tokens.size() > LIMIT) {
            tokens.remove(tokens.keySet().iterator().next());
        }
    }

    public synchronized Optional<String> token(long id) {
        return Optional.ofNullable(tokens.get(id));
    }

    public synchronized void forget(long id) {
        tokens.remove(id);
    }
}
