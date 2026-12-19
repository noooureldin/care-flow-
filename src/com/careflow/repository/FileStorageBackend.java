package com.careflow.repository;

import com.careflow.exception.PersistenceException;
import com.careflow.util.Messages;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.OverlappingFileLockException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Stores each table as a UTF-8 CSV file in one directory.
 *
 * <p>Writes are crash-safe: every table is first written to a temporary file
 * next to its target. Once every temporary file is complete, a small journal
 * naming them is written: that is the moment the save is decided. The files are
 * then moved over the real ones and the journal is removed. The previous version
 * is kept as {@code .bak}.
 *
 * <p>If the program dies in the middle, the next start looks at the journal:
 * with a journal the unfinished moves are completed (the whole save happens),
 * without one the leftover temporary files are thrown away (none of it
 * happens). Either way the tables never end up half old and half new.
 */
public final class FileStorageBackend implements StorageBackend {

    private final Path directory;

    public FileStorageBackend(Path directory) {
        this.directory = directory;
        finishInterruptedSave();
    }

    private Path journal() {
        return directory.resolve("save.journal");
    }

    private void finishInterruptedSave() {
        try {
            if (!Files.isDirectory(directory)) {
                return;
            }
            if (Files.exists(journal())) {
                for (String table : Files.readAllLines(journal(), StandardCharsets.UTF_8)) {
                    Path temp = directory.resolve(table + ".csv.tmp");
                    if (!table.isBlank() && Files.exists(temp)) {
                        moveIntoPlace(temp, fileFor(table));
                    }
                }
                Files.deleteIfExists(journal());
            }
            try (var leftovers = Files.newDirectoryStream(directory, "*.csv.tmp")) {
                for (Path leftover : leftovers) {
                    Files.deleteIfExists(leftover);
                }
            }
        } catch (IOException e) {
            throw new PersistenceException(Messages.get("repository.cannot-open-the-data-folder", e.getMessage()), e);
        }
    }

    /**
     * A backend that owns its folder: a second CareFlow started on the same data
     * folder is refused instead of the two programs overwriting each other's
     * files. The lock is released when the program exits.
     *
     * @throws PersistenceException if another program already holds the folder
     */
    public static FileStorageBackend exclusiveOn(Path directory) {
        try {
            Files.createDirectories(directory);
            FileChannel channel = FileChannel.open(directory.resolve(".lock"),
                    StandardOpenOption.CREATE, StandardOpenOption.WRITE);
            if (channel.tryLock() == null) {
                throw new PersistenceException(Messages.get("repository.already-running"));
            }
        } catch (OverlappingFileLockException e) {
            throw new PersistenceException(Messages.get("repository.already-running"), e);
        } catch (IOException e) {
            throw new PersistenceException(Messages.get("repository.cannot-open-the-data-folder", e.getMessage()), e);
        }
        return new FileStorageBackend(directory);
    }

    @Override
    public List<String> read(String tableName) throws IOException {
        Path file = fileFor(tableName);
        if (!Files.exists(file)) {
            return new ArrayList<>();
        }
        return new ArrayList<>(Files.readAllLines(file, StandardCharsets.UTF_8));
    }

    @Override
    public Optional<List<String>> readBackup(String tableName) throws IOException {
        Path backup = Path.of(fileFor(tableName) + ".bak");
        return Files.exists(backup)
                ? Optional.of(new ArrayList<>(Files.readAllLines(backup, StandardCharsets.UTF_8)))
                : Optional.empty();
    }

    @Override
    public void writeAll(Map<String, List<String>> tables) throws IOException {
        Files.createDirectories(directory);
        List<Path> temps = new ArrayList<>();
        try {
            for (Map.Entry<String, List<String>> table : tables.entrySet()) {
                Path temp = directory.resolve(table.getKey() + ".csv.tmp");
                temps.add(temp);
                writeDurably(temp, table.getValue());
            }
            Path pending = directory.resolve("save.journal.tmp");
            temps.add(pending);
            writeDurably(pending, new ArrayList<>(tables.keySet()));
            Files.move(pending, journal(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException | RuntimeException e) {
            for (Path temp : temps) {
                Files.deleteIfExists(temp);
            }
            throw e;
        }
        for (String table : tables.keySet()) {
            moveIntoPlace(directory.resolve(table + ".csv.tmp"), fileFor(table));
        }
        Files.deleteIfExists(journal());
    }

    private void moveIntoPlace(Path temp, Path target) throws IOException {
        if (Files.exists(target)) {
            Files.copy(target, Path.of(target + ".bak"), StandardCopyOption.REPLACE_EXISTING);
        }
        try {
            Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static void writeDurably(Path file, List<String> lines) throws IOException {
        Files.write(file, lines, StandardCharsets.UTF_8);
        try (FileChannel channel = FileChannel.open(file, StandardOpenOption.WRITE)) {
            channel.force(true);
        }
    }

    private Path fileFor(String tableName) {
        return directory.resolve(tableName + ".csv");
    }
}
