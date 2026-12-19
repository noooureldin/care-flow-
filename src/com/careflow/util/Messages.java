package com.careflow.util;

import java.util.Locale;
import java.util.ResourceBundle;

/**
 * Every sentence a user can read as an outcome (a refusal, a validation problem, a warning)
 * lives in {@code messages.properties}, not in the code that decides to say it. The code
 * names a key and supplies the values; the wording is changed, or translated by adding a
 * {@code messages_ar.properties}, without touching any class.
 *
 * <p>Placeholders are written {@code {0}}, {@code {1}}, ... and are replaced by plain text
 * substitution, so apostrophes and other punctuation need no escaping.
 */
public final class Messages {

    private static final ResourceBundle BUNDLE = ResourceBundle.getBundle("com.careflow.messages", Locale.getDefault());

    private Messages() {
    }

    public static String get(String key, Object... values) {
        String text = BUNDLE.getString(key);
        for (int i = 0; i < values.length; i++) {
            text = text.replace("{" + i + "}", String.valueOf(values[i]));
        }
        return text;
    }

    /** True when the bundle has the key; used by the test that checks every key the code names. */
    public static boolean has(String key) {
        return BUNDLE.containsKey(key);
    }
}
