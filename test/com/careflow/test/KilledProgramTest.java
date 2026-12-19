package com.careflow.test;

import com.careflow.repository.FileStorageBackend;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Random;

/** A real second program is killed (kill -9 style) at random moments in the middle of saving. */
public class KilledProgramTest {

    @Test
    public void twoTablesSavedTogetherAreNeverFoundFromDifferentVersions() throws Exception {
        Path dir = Files.createTempDirectory("careflow-kill");
        Random r = new Random(3);
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        int recoveredFromJournal = 0;
        for (int round = 0; round < 40; round++) {
            Process child = new ProcessBuilder(java, "-cp", System.getProperty("java.class.path"),
                    "com.careflow.test.CrashWriter", dir.toString()).redirectErrorStream(true).start();
            try (BufferedReader out = new BufferedReader(new InputStreamReader(child.getInputStream()))) {
                String line;
                while ((line = out.readLine()) != null && !line.equals("ready")) {
                    // the JVM may print notices of its own first
                }
                Check.equal("ready", line);
                Thread.sleep(r.nextInt(60));
                child.destroyForcibly();
                child.waitFor();
            }
            boolean journalLeft = Files.exists(dir.resolve("save.journal"));
            FileStorageBackend after = new FileStorageBackend(dir);
            if (journalLeft) recoveredFromJournal++;
            List<String> a = after.read("a"), b = after.read("b");
            Check.that(!a.isEmpty() && !b.isEmpty(), "a table went missing in round " + round);
            Check.equal(a.get(0), b.get(0));
            Check.that(a.get(1).length() == 2000 && b.get(1).length() == 2000, "a table is cut short in round " + round);
            Check.that(!Files.exists(dir.resolve("save.journal")) && !Files.exists(dir.resolve("a.csv.tmp")), "leftovers in round " + round);
        }
        System.out.println("    (40 kills, " + recoveredFromJournal + " of them needed the journal to finish the save)");
    }
}
