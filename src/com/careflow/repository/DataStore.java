package com.careflow.repository;

import com.careflow.util.Messages;
import com.careflow.exception.PersistenceException;
import com.careflow.util.Result;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Owns all tables and provides all-or-nothing operations (a unit of work).
 *
 * <p>{@link #transact} takes a snapshot, runs the work, and saves. If the work
 * reports a failure, throws, or saving fails, the in-memory state is restored
 * from the snapshot, so a half-finished operation can never leave inconsistent
 * data behind (for example stock reduced but no dispensing record).
 */
public final class DataStore {

    private final StorageBackend backend;
    private final List<CsvRepository<?>> tables = new ArrayList<>();

    public DataStore(StorageBackend backend) {
        this.backend = backend;
    }

    public <R extends CsvRepository<?>> R register(R repository) {
        tables.add(repository);
        return repository;
    }

    /**
     * Loads every table. A missing table is simply empty.
     *
     * @return warnings about rows that had to be skipped
     * @throws PersistenceException if a data file exists but cannot be read
     */
    public List<String> loadAll() {
        List<String> warnings = new ArrayList<>();
        for (CsvRepository<?> table : tables) {
            try {
                table.deserialize(backend.read(table.tableName()), warnings);
            } catch (IOException e) {
                restoreFromBackup(table, warnings, e);
            }
        }
        return warnings;
    }

    /** An unreadable file is replaced by its previous version when there is one; otherwise starting is refused. */
    private void restoreFromBackup(CsvRepository<?> table, List<String> warnings, IOException cause) {
        String name = table.tableName();
        try {
            Optional<List<String>> backup = backend.readBackup(name);
            if (backup.isPresent()) {
                table.deserialize(backup.get(), warnings);
                warnings.add(Messages.get("data-store.csv-could-not-be-read", name, cause.getMessage()));
                return;
            }
        } catch (IOException ignored) {
            // the backup is damaged too: report the original failure below
        }
        throw new PersistenceException(Messages.get("repository.cannot-read-data-file", name, cause.getMessage()), cause);
    }

    /**
     * Runs {@code work} as one unit: committed only if it succeeds.
     * Failures never propagate as exceptions; they come back as a failed
     * {@link Result} with a message suitable for showing to the user.
     */
    public <T> Result<T> transact(Supplier<Result<T>> work) {
        Map<String, List<String>> before = snapshot();
        try {
            Result<T> outcome = work.get();
            if (outcome.isFailure()) {
                restore(before);
                return outcome;
            }
            Map<String, List<String>> after = snapshot();
            Map<String, List<String>> changed = new LinkedHashMap<>();
            for (Map.Entry<String, List<String>> table : after.entrySet()) {
                if (!table.getValue().equals(before.get(table.getKey()))) {
                    changed.put(table.getKey(), table.getValue());
                }
            }
            if (!changed.isEmpty()) {
                backend.writeAll(changed);
            }
            return outcome;
        } catch (IOException e) {
            restore(before);
            return Result.fail(Messages.get("data-store.the-data-could-not-be", e.getMessage()));
        } catch (RuntimeException e) {
            restore(before);
            return Result.fail(Messages.get("data-store.the-operation-failed-and-was", e.getMessage()));
        }
    }

    private Map<String, List<String>> snapshot() {
        Map<String, List<String>> copy = new LinkedHashMap<>();
        for (CsvRepository<?> table : tables) {
            copy.put(table.tableName(), table.serialize());
        }
        return copy;
    }

    private void restore(Map<String, List<String>> snapshot) {
        List<String> ignored = new ArrayList<>();
        for (CsvRepository<?> table : tables) {
            table.deserialize(snapshot.get(table.tableName()), ignored);
        }
    }
}
