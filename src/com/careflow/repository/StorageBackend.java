package com.careflow.repository;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Where tables physically live. The data store depends on this interface, so
 * tests can substitute an in-memory or deliberately failing backend (the file
 * backend and the test doubles are interchangeable: Liskov substitution).
 */
public interface StorageBackend {

    /** Lines of the named table, or an empty list when it has never been written. */
    List<String> read(String tableName) throws IOException;

    /** The previous version of a table, kept when it was last replaced; empty if there is none. */
    default Optional<List<String>> readBackup(String tableName) throws IOException {
        return Optional.empty();
    }

    /** Writes the given tables; either all of them are replaced or the failure is reported. */
    void writeAll(Map<String, List<String>> tables) throws IOException;
}
