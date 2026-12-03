package org.example.interviewlab.i18n;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.MessageFormat;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lightweight runtime localization for the application chrome.
 *
 * <p>Content (topics, problems, explanations) is authored in Russian and is not translated here;
 * this service switches navigation, headings, buttons and hints. Bundles are UTF-8
 * {@code .properties} files under {@code /i18n/}. Russian is the default and the fallback
 * language, so a missing key never shows a raw key in the default locale.</p>
 */
public final class I18n {

    public static final String RUSSIAN = "ru";
    public static final String ENGLISH = "en";

    private static final Map<String, Map<String, String>> CACHE = new ConcurrentHashMap<>();
    private static volatile String language = RUSSIAN;

    private I18n() {
    }

    public static String language() {
        return language;
    }

    public static Locale locale() {
        return Locale.forLanguageTag(language);
    }

    public static void setLanguage(String tag) {
        String normalized = normalize(tag);
        if (!normalized.equals(language)) {
            language = normalized;
        }
    }

    public static boolean isRussian() {
        return RUSSIAN.equals(language);
    }

    public static String tr(String key) {
        if (key == null || key.isBlank()) {
            return "";
        }
        String value = bundle(language).get(key);
        if (value == null) {
            value = bundle(RUSSIAN).get(key);
        }
        return value == null ? key : value;
    }

    public static String tr(String key, Object... args) {
        String pattern = tr(key);
        return args == null || args.length == 0 ? pattern : MessageFormat.format(pattern, args);
    }

    /**
     * Keys of a bundle, primarily for parity tests and tooling.
     */
    public static Map<String, String> keys(String tag) {
        return Collections.unmodifiableMap(bundle(normalize(tag)));
    }

    public static String normalize(String tag) {
        if (tag == null) {
            return RUSSIAN;
        }
        String value = tag.strip().toLowerCase(Locale.ROOT);
        if (value.startsWith("en")) {
            return ENGLISH;
        }
        if (value.startsWith("ru")) {
            return RUSSIAN;
        }
        return RUSSIAN;
    }

    private static Map<String, String> bundle(String tag) {
        return CACHE.computeIfAbsent(tag, I18n::load);
    }

    private static Map<String, String> load(String tag) {
        String resource = "/i18n/messages_" + tag + ".properties";
        Map<String, String> values = new LinkedHashMap<>();
        try (InputStream stream = I18n.class.getResourceAsStream(resource)) {
            if (stream == null) {
                throw new MissingResourceException("Bundle not found", I18n.class.getName(), resource);
            }
            Properties properties = new Properties();
            properties.load(new InputStreamReader(stream, StandardCharsets.UTF_8));
            for (String name : properties.stringPropertyNames()) {
                values.put(name, properties.getProperty(name));
            }
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read " + resource, e);
        }
        return values;
    }
}
