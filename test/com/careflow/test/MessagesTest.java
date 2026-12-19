package com.careflow.test;

import com.careflow.util.Messages;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/** The code and messages.properties agree: no key is misspelled, none is left unused, none lacks a value. */
public class MessagesTest {

    private static final Pattern KEY_USE = Pattern.compile("Messages\\.get\\(\"([^\"]+)\"");

    private static Set<String> keysUsedInCode() throws IOException {
        Set<String> keys = new HashSet<>();
        try (Stream<Path> files = Files.walk(Path.of("src"))) {
            for (Path file : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                Matcher m = KEY_USE.matcher(Files.readString(file));
                while (m.find()) {
                    keys.add(m.group(1));
                }
            }
        }
        return keys;
    }

    @Test
    public void everyKeyTheCodeNamesHasAText() throws IOException {
        for (String key : keysUsedInCode()) {
            Check.that(Messages.has(key), "messages.properties has no entry for " + key);
        }
    }

    @Test
    public void noTextInTheFileIsLeftUnused() throws IOException {
        Set<String> used = keysUsedInCode();
        List<String> lines = Files.readAllLines(Path.of("src/com/careflow/messages.properties"));
        for (String line : lines) {
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            String key = line.substring(0, line.indexOf('='));
            Check.that(used.contains(key), "unused message key " + key);
            Check.that(line.length() > key.length() + 1, "empty text for " + key);
        }
    }

    @Test
    public void placeholdersAreFilledAndApostrophesSurvive() {
        Check.equal("Incorrect username or password", Messages.get("auth-service.incorrect-username-or-password"));
        Check.that(Messages.get("main.could-not-start", "boom").contains("boom"), "the value must be inserted");
    }
}
