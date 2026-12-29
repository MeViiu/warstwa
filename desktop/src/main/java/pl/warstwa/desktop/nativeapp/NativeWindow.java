package pl.warstwa.desktop.nativeapp;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.image.Image;
import javafx.scene.layout.VBox;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;
import javafx.stage.Screen;
import javafx.stage.Stage;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.server.context.WebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;
import pl.warstwa.desktop.DesktopApplication;
import pl.warstwa.desktop.platform.DesktopShell;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.file.Path;

/**
 * Okno programu Warstwa: uruchamia w tle serwer interfejsu (tylko dla tego komputera) i pokazuje go
 * we własnym oknie z ikoną, bez przeglądarki. Pamięta rozmiar i położenie okna, a zamknięcie okna kończy cały program.
 */
public class NativeWindow extends Application {

    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger(NativeWindow.class);

    private static String[] arguments = new String[0];
    private static String launchToken;
    private static Path folder;
    private static SingleInstance instance;

    private ConfigurableApplicationContext context;
    private Stage stage;
    private String base;
    private String lastInternal;
    private WindowState normal;

    static void launch(String[] args, String token, Path programFolder, SingleInstance singleInstance) {
        arguments = args.clone();
        launchToken = token;
        folder = programFolder;
        instance = singleInstance;
        Application.launch(NativeWindow.class, args);
    }

    @Override
    public void start(Stage primaryStage) {
        stage = primaryStage;
        stage.setTitle("Warstwa – pracownia");
        try (InputStream icon = getClass().getResourceAsStream("/META-INF/resources/icons/icon.png")) {
            if (icon != null) {
                stage.getIcons().add(new Image(icon));
            }
        } catch (IOException e) {
            // Bez ikony okno też działa.
        }
        Label text = new Label("Uruchamianie aplikacji Warstwa…");
        VBox loading = new VBox(16, new ProgressIndicator(), text);
        loading.setAlignment(Pos.CENTER);
        WindowState state = onScreen(WindowState.load(folder));
        stage.setScene(new Scene(loading));
        // Rozmiar całego okna (z ramką), tak jak jest zapisywany: okno nie rośnie przy kolejnych uruchomieniach.
        stage.setWidth(state.width());
        stage.setHeight(state.height());
        stage.setMinWidth(WindowState.MIN_WIDTH);
        stage.setMinHeight(WindowState.MIN_HEIGHT);
        if (state.equals(WindowState.firstRun())) {
            stage.centerOnScreen();
        } else {
            stage.setX(state.x());
            stage.setY(state.y());
        }
        stage.setMaximized(state.maximized());
        normal = state;
        trackNormalBounds();
        stage.setOnCloseRequest(event -> shutdown());
        stage.show();
        instance.onWindowRequest(() -> Platform.runLater(this::bringToFront));
        Thread starter = new Thread(this::startServer, "warstwa-start");
        starter.setDaemon(true);
        starter.start();
    }

    /** Okno z poprzedniego razu na ekranie, którego już nie ma (np. odłączony monitor), otwiera się od nowa. */
    private static WindowState onScreen(WindowState state) {
        boolean visible = !Screen.getScreensForRectangle(state.x(), state.y(), state.width(), state.height()).isEmpty();
        return visible ? state : WindowState.firstRun();
    }

    /** Zapamiętuje rozmiar „zwykłego” okna, żeby po odmaksymalizowaniu wróciło do niego. */
    private void trackNormalBounds() {
        Runnable remember = () -> {
            if (!stage.isMaximized() && !stage.isIconified() && stage.getWidth() >= WindowState.MIN_WIDTH) {
                normal = new WindowState(stage.getX(), stage.getY(), stage.getWidth(), stage.getHeight(), false);
            }
        };
        stage.xProperty().addListener((o, a, b) -> remember.run());
        stage.yProperty().addListener((o, a, b) -> remember.run());
        stage.widthProperty().addListener((o, a, b) -> remember.run());
        stage.heightProperty().addListener((o, a, b) -> remember.run());
    }

    private void bringToFront() {
        stage.setIconified(false);
        stage.show();
        stage.toFront();
        stage.requestFocus();
    }

    private void startServer() {
        try {
            DesktopShell shell = new FxShell(getHostServices(), () -> stage);
            context = new SpringApplicationBuilder(DesktopApplication.class)
                    .initializers(ctx -> ctx.getBeanFactory().registerSingleton("desktopShell", shell))
                    .run(NativeSettings.arguments(arguments, NativeSettings.properties(launchToken, folder.toString())));
            int port = ((WebServerApplicationContext) context).getWebServer().getPort();
            Platform.runLater(() -> showApplication("http://127.0.0.1:" + port));
        } catch (RuntimeException e) {
            LOG.error("Program Warstwa nie uruchomił się", e);
            Platform.runLater(() -> showError(e));
        }
    }

    private void showApplication(String address) {
        base = address;
        WebView view = new WebView();
        WebEngine engine = view.getEngine();
        com.sun.javafx.webkit.WebConsoleListener.setDefaultListener((webView, message, line, source) ->
                LOG.debug("Okno: {}:{} {}", source, line, message));
        engine.locationProperty().addListener((observable, previous, location) -> {
            if (ExternalLinks.internal(location, base)) {
                lastInternal = location;
                return;
            }
            openOutside(location);
            if (lastInternal != null) {
                Platform.runLater(() -> engine.load(lastInternal));
            }
        });
        // Nowe okna (target=_blank) trafiają do programów systemu, nie do okien bez paska adresu.
        engine.setCreatePopupHandler(features -> {
            WebEngine popup = new WebEngine();
            popup.locationProperty().addListener((observable, previous, location) -> openOutside(location));
            return popup;
        });
        stage.getScene().setRoot(view);
        engine.load(base + "/?" + "launch=" + launchToken);
    }

    private void openOutside(String location) {
        try {
            URI uri = URI.create(location);
            if (ExternalLinks.allowed(uri)) {
                getHostServices().showDocument(location);
            }
        } catch (IllegalArgumentException e) {
            // Nieprawidłowy adres: nic nie otwieramy.
        }
    }

    private void showError(Throwable error) {
        Label text = new Label("Nie udało się uruchomić aplikacji Warstwa.\n" + error.getMessage()
                + "\n\nSzczegóły są w pliku:\n" + NativeSettings.logFile(folder.toString()));
        text.setWrapText(true);
        text.setMaxWidth(640);
        Button close = new Button("Zamknij");
        close.setOnAction(event -> shutdown());
        VBox box = new VBox(16, text, close);
        box.setAlignment(Pos.CENTER);
        stage.getScene().setRoot(box);
    }

    private void shutdown() {
        try {
            new WindowState(normal.x(), normal.y(), normal.width(), normal.height(), stage.isMaximized()).save(folder);
        } catch (IOException | RuntimeException e) {
            LOG.warn("Nie zapisano położenia okna", e);
        }
        if (context != null) {
            context.close();
        }
        instance.close();
        Platform.exit();
        System.exit(0);
    }
}
