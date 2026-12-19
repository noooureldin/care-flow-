package com.careflow.test;

import com.careflow.repository.FileStorageBackend;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Started by {@link KilledProgramTest}: saves two tables over and over until it is killed. */
public final class CrashWriter {

    public static void main(String[] args) throws Exception {
        FileStorageBackend backend = new FileStorageBackend(Path.of(args[0]));
        for (int n = 1; ; n++) {
            Map<String, List<String>> both = new LinkedHashMap<>();
            both.put("a", List.of("version " + n, "x".repeat(2000)));
            both.put("b", List.of("version " + n, "y".repeat(2000)));
            backend.writeAll(both);
            if (n == 1) {
                System.out.println("ready");
                System.out.flush();
            }
        }
    }
}
