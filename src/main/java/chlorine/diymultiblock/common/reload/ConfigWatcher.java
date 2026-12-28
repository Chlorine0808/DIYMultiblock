package chlorine.diymultiblock.common.reload;

import static java.nio.file.StandardWatchEventKinds.ENTRY_CREATE;
import static java.nio.file.StandardWatchEventKinds.ENTRY_DELETE;
import static java.nio.file.StandardWatchEventKinds.ENTRY_MODIFY;
import static java.nio.file.StandardWatchEventKinds.OVERFLOW;

import java.io.Closeable;
import java.io.IOException;
import java.nio.file.ClosedWatchServiceException;
import java.nio.file.DirectoryIteratorException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.WatchEvent;
import java.nio.file.WatchKey;
import java.nio.file.WatchService;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Watches the config folder and its sub folders on a daemon thread and reports each JSON file that changes,
 * by its path below the root, or null when events were lost. dump/ is never watched.
 */
public final class ConfigWatcher implements Closeable {

    private final Path root;
    private final Consumer<String> onChange;
    private final WatchService service;
    private final Map<WatchKey, Path> folders = new ConcurrentHashMap<>();

    private ConfigWatcher(Path root, Consumer<String> onChange) throws IOException {
        this.root = root;
        this.onChange = onChange;
        this.service = root.getFileSystem()
            .newWatchService();
    }

    public static ConfigWatcher start(Path root, Consumer<String> onChange) throws IOException {
        ConfigWatcher watcher = new ConfigWatcher(root, onChange);
        try {
            watcher.registerTree(root, false);
        } catch (IOException e) {
            watcher.close();
            throw e;
        }
        Thread thread = new Thread(watcher::run, "DIY Multiblock config watcher");
        thread.setDaemon(true);
        thread.start();
        return watcher;
    }

    private String relative(Path path) {
        return root.relativize(path)
            .toString()
            .replace(java.io.File.separatorChar, '/');
    }

    /**
     * Registers {@code folder} and every folder below it, skipping dump/; optionally reports the JSON found. Each
     * folder is registered before it is listed, so an entry made in between is reported by one or the other;
     * Files.walkFileTree opens the listing first and would lose it.
     */
    private void registerTree(Path folder, boolean reportFiles) throws IOException {
        if (!folder.equals(root) && ConfigChangeFilter.isIgnoredFolder(relative(folder))) return;
        folders.put(folder.register(service, ENTRY_CREATE, ENTRY_MODIFY, ENTRY_DELETE), folder);
        try (DirectoryStream<Path> entries = Files.newDirectoryStream(folder)) {
            for (Path entry : entries) {
                if (Files.isDirectory(entry, LinkOption.NOFOLLOW_LINKS)) {
                    registerTree(entry, reportFiles);
                } else if (reportFiles && ConfigChangeFilter.isReloadable(relative(entry))) {
                    onChange.accept(relative(entry));
                }
            }
        } catch (DirectoryIteratorException e) {
            throw e.getCause();
        }
    }

    private void run() {
        while (true) {
            WatchKey key;
            try {
                key = service.take();
            } catch (ClosedWatchServiceException | InterruptedException e) {
                return;
            }
            Path folder = folders.get(key);
            for (WatchEvent<?> event : key.pollEvents()) {
                if (event.kind() == OVERFLOW || folder == null) {
                    onChange.accept(null);
                    continue;
                }
                Path path = folder.resolve((Path) event.context());
                if (event.kind() == ENTRY_CREATE && Files.isDirectory(path)) {
                    watchNewFolder(path);
                } else if (ConfigChangeFilter.isReloadable(relative(path))) {
                    onChange.accept(relative(path));
                }
            }
            if (!key.reset()) folders.remove(key);
        }
    }

    // Files can land in a folder before it is registered, so the JSON already inside is reported as changed.
    private void watchNewFolder(Path path) {
        if (ConfigChangeFilter.isIgnoredFolder(relative(path))) return;
        try {
            registerTree(path, true);
        } catch (IOException | ClosedWatchServiceException e) {
            // The folder vanished again; its deletion is reported by its parent.
        }
    }

    @Override
    public void close() throws IOException {
        service.close();
    }
}
