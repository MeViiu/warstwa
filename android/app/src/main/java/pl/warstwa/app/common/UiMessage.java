package pl.warstwa.app.common;

import android.content.Context;

/** Komunikat dla użytkownika: gotowy tekst (np. z serwera) albo tekst z zasobów aplikacji. */
public abstract class UiMessage {

    public static UiMessage text(String text) {
        return new Text(text);
    }

    public static UiMessage resource(int resId, Object... args) {
        return new FromResources(resId, args);
    }

    public abstract String resolve(Context context);

    private static final class Text extends UiMessage {

        private final String text;

        private Text(String text) {
            this.text = text;
        }

        @Override
        public String resolve(Context context) {
            return text;
        }
    }

    private static final class FromResources extends UiMessage {

        private final int resId;
        private final Object[] args;

        private FromResources(int resId, Object[] args) {
            this.resId = resId;
            this.args = args;
        }

        @Override
        public String resolve(Context context) {
            return context.getString(resId, args);
        }
    }
}