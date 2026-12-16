package pl.warstwa.app.common;

/**
 * Wynik operacji sieciowej. Trzy stany są osobnymi klasami, a ekran pyta obiekt o jego stan
 * zamiast sprawdzać pola.
 */
public abstract class Resource<T> {

    public static <T> Resource<T> loading() {
        return new Loading<>();
    }

    public static <T> Resource<T> success(T data) {
        return new Success<>(data);
    }

    public static <T> Resource<T> error(String message) {
        return new Error<>(message);
    }

    public boolean isLoading() {
        return false;
    }

    public boolean isError() {
        return false;
    }

    public T data() {
        return null;
    }

    public String message() {
        return null;
    }

    private static final class Loading<T> extends Resource<T> {

        @Override
        public boolean isLoading() {
            return true;
        }
    }

    private static final class Success<T> extends Resource<T> {

        private final T data;

        private Success(T data) {
            this.data = data;
        }

        @Override
        public T data() {
            return data;
        }
    }

    private static final class Error<T> extends Resource<T> {

        private final String message;

        private Error(String message) {
            this.message = message;
        }

        @Override
        public boolean isError() {
            return true;
        }

        @Override
        public String message() {
            return message;
        }
    }
}