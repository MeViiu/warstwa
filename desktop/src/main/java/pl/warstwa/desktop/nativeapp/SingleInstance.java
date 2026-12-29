package pl.warstwa.desktop.nativeapp;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.file.ClosedWatchServiceException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.StandardWatchEventKinds;
import java.nio.file.WatchEvent;
import java.nio.file.WatchKey;
import java.nio.file.WatchService;
import java.time.Instant;
import java.util.Optional;

/**
 * Jedna kopia programu naraz. Pierwsza trzyma blokadę pliku w folderze programu; kolejne uruchomienie
 * (np. drugi klik w skrót) zostawia tylko znak „pokaż okno” i kończy się, a pierwsza kopia wysuwa okno na wierzch.
 * Bez portów sieciowych: tylko pliki w folderze użytkownika.
 */
public final class SingleInstance implements AutoCloseable {

    static final String LOCK = "warstwa.lock";
    static final String SIGNAL = "pokaz-okno.znak";

    private final Path folder;
    private final FileChannel channel;
    private final FileLock lock;
    private WatchService watcher;

    private SingleInstance(Path folder, FileChannel channel, FileLock lock) {
        this.folder = folder;
        this.channel = channel;
        this.lock = lock;
    }

    /** Blokada dla tej kopii programu albo pusty wynik, gdy program już działa. */
    public static Optional<SingleInstance> acquire(Path folder) {
        try {
            Files.createDirectories(folder);
            FileChannel channel = FileChannel.open(folder.resolve(LOCK), StandardOpenOption.CREATE,
                    StandardOpenOption.WRITE);
            FileLock lock;
            try {
                lock = channel.tryLock();
            } catch (OverlappingFileLockException e) {
                lock = null;
            }
            if (lock == null) {
                channel.close();
                return Optional.empty();
            }
            return Optional.of(new SingleInstance(folder, channel, lock));
        } catch (IOException e) {
            throw new UncheckedIOException("Nie udało się sprawdzić, czy program Warstwa już działa", e);
        }
    }

    /** Prośba do działającej kopii o pokazanie okna. */
    public static void requestWindow(Path folder) {
        try {
            Files.writeString(folder.resolve(SIGNAL), Instant.now().toString());
        } catch (IOException e) {
            throw new UncheckedIOException("Nie udało się poprosić działającego programu o pokazanie okna", e);
        }
    }

    /** Wywołuje {@code show} (w osobnym wątku) za każdym razem, gdy inna kopia poprosi o okno. */
    public synchronized void onWindowRequest(Runnable show) {
        if (watcher != null) {
            throw new IllegalStateException("Nasłuch próśb o okno już działa");
        }
        try {
            watcher = folder.getFileSystem().newWatchService();
            folder.register(watcher, StandardWatchEventKinds.ENTRY_CREATE, StandardWatchEventKinds.ENTRY_MODIFY);
        } catch (IOException e) {
            throw new UncheckedIOException("Nie udało się nasłuchiwać próśb o okno", e);
        }
        WatchService service = watcher;
        Thread thread = new Thread(() -> listen(service, show), "warstwa-jedna-kopia");
        thread.setDaemon(true);
        thread.start();
    }

    private static void listen(WatchService service, Runnable show) {
        try {
            while (true) {
                WatchKey key = service.take();
                boolean asked = false;
                for (WatchEvent<?> event : key.pollEvents()) {
                    asked |= event.context() instanceof Path changed && SIGNAL.equals(changed.toString());
                }
                key.reset();
                if (asked) {
                    show.run();
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (ClosedWatchServiceException e) {
            // Program się zamyka.
        }
    }

    @Override
    public synchronized void close() {
        try {
            if (watcher != null) {
                watcher.close();
            }
            lock.release();
            channel.close();
        } catch (IOException e) {
            throw new UncheckedIOException("Nie udało się zwolnić blokady programu", e);
        }
    }
}
