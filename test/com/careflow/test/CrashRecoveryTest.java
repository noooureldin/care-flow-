package com.careflow.test;

import com.careflow.repository.FileStorageBackend;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Stream;

/** The program is killed at each possible moment of a save; the next start must find all-old or all-new tables. */
public class CrashRecoveryTest {

    private Path folderWithOldTables() throws IOException {
        Path dir = Files.createTempDirectory("careflow-crash");
        Files.writeString(dir.resolve("a.csv"), "old-a\n");
        Files.writeString(dir.resolve("b.csv"), "old-b\n");
        return dir;
    }

    private String read(Path dir, String file) throws IOException {
        return Files.readString(dir.resolve(file), StandardCharsets.UTF_8).trim();
    }

    private List<String> files(Path dir) throws IOException {
        try (Stream<Path> s = Files.list(dir)) {
            return s.map(p -> p.getFileName().toString()).sorted().toList();
        }
    }

    @Test
    public void killedBeforeTheSaveWasDecidedKeepsEveryTableOld() throws IOException {
        Path dir = folderWithOldTables();
        Files.writeString(dir.resolve("a.csv.tmp"), "new-a\n");
        Files.writeString(dir.resolve("b.csv.tmp"), "new-"); // cut short
        new FileStorageBackend(dir);
        Check.equal("old-a", read(dir, "a.csv"));
        Check.equal("old-b", read(dir, "b.csv"));
        Check.equal(List.of("a.csv", "b.csv"), files(dir));
    }

    @Test
    public void killedRightAfterTheDecisionFinishesTheWholeSave() throws IOException {
        Path dir = folderWithOldTables();
        Files.writeString(dir.resolve("a.csv.tmp"), "new-a\n");
        Files.writeString(dir.resolve("b.csv.tmp"), "new-b\n");
        Files.writeString(dir.resolve("save.journal"), "a\nb\n");
        new FileStorageBackend(dir);
        Check.equal("new-a", read(dir, "a.csv"));
        Check.equal("new-b", read(dir, "b.csv"));
        Check.equal(List.of("a.csv", "a.csv.bak", "b.csv", "b.csv.bak"), files(dir));
        Check.equal("old-a", read(dir, "a.csv.bak"));
    }

    @Test
    public void killedBetweenTwoMovesFinishesTheRest() throws IOException {
        Path dir = folderWithOldTables();
        Files.writeString(dir.resolve("a.csv"), "new-a\n"); // already moved
        Files.writeString(dir.resolve("b.csv.tmp"), "new-b\n");
        Files.writeString(dir.resolve("save.journal"), "a\nb\n");
        new FileStorageBackend(dir);
        Check.equal("new-a", read(dir, "a.csv"));
        Check.equal("new-b", read(dir, "b.csv"));
        Check.that(!Files.exists(dir.resolve("save.journal")) && !Files.exists(dir.resolve("b.csv.tmp")), "nothing may be left over");
    }

    @Test
    public void aNormalSaveLeavesNoTemporaryFilesAndReadsBackExactly() throws IOException {
        Path dir = Files.createTempDirectory("careflow-normal");
        FileStorageBackend backend = new FileStorageBackend(dir);
        Random r = new Random(5);
        Map<String, List<String>> expected = new HashMap<>();
        for (int i = 0; i < 100; i++) {
            Map<String, List<String>> change = new LinkedHashMap<>();
            for (String table : List.of("t1", "t2", "t3")) {
                if (r.nextBoolean()) {
                    List<String> rows = new ArrayList<>();
                    for (int k = r.nextInt(5); k >= 0; k--) rows.add("row " + r.nextInt() + " é ,\"");
                    change.put(table, rows);
                    expected.put(table, rows);
                }
            }
            if (!change.isEmpty()) backend.writeAll(change);
            for (var e : expected.entrySet()) Check.equal(e.getValue(), backend.read(e.getKey()));
            Check.that(files(dir).stream().noneMatch(n -> n.endsWith(".tmp") || n.equals("save.journal")), "left over: " + files(dir));
        }
    }

    @Test
    public void aSaveThatCannotWriteLeavesTheFolderAsItWas() throws IOException {
        Path dir = folderWithOldTables();
        FileStorageBackend backend = new FileStorageBackend(dir);
        Files.createDirectory(dir.resolve("c.csv.tmp")); // a folder is in the way of the temporary file
        Map<String, List<String>> change = new LinkedHashMap<>();
        change.put("a", List.of("new-a"));
        change.put("c", List.of("new-c"));
        boolean failed = false;
        try {
            backend.writeAll(change);
        } catch (IOException expected) {
            failed = true;
        }
        Check.that(failed, "the save must report the failure");
        Check.equal("old-a", read(dir, "a.csv"));
        Check.equal("old-b", read(dir, "b.csv"));
        Check.that(!Files.exists(dir.resolve("a.csv.tmp")) && !Files.exists(dir.resolve("save.journal")), "no half-finished save may remain");
    }
}
