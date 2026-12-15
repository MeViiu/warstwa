package pl.warstwa.app.common;

/** Zdarzenie jednorazowe (komunikat, nawigacja), które nie powtarza się po obrocie ekranu. */
public final class Event<T> {

    private final T content;
    private boolean handled;

    public Event(T content) {
        this.content = content;
    }

    public T getContentIfNotHandled() {
        if (handled) {
            return null;
        }
        handled = true;
        return content;
    }
}