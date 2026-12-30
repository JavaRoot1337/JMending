package ru.javaroot.jmending.text;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class TextFormatter {

    private static final Pattern HEX_PATTERN = Pattern.compile("&?#?([A-Fa-f0-9]{6})");
    private static final Pattern AND_HEX_PATTERN = Pattern.compile("&#([A-Fa-f0-9]{6})|&([A-Fa-f0-9]{6})");
    private static final LegacyComponentSerializer SERIALIZER = LegacyComponentSerializer.builder()
            .character('&')
            .hexColors()
            .useUnusualXRepeatedCharacterHexFormat()
            .build();

    private TextFormatter() {
    }

    public static Component format(String input) {
        if (input == null || input.isEmpty()) {
            return Component.empty();
        }
        String normalized = normalizeHex(input);
        return SERIALIZER.deserialize(normalized).decoration(TextDecoration.ITALIC, false);
    }

    public static Component format(String input, String... pairs) {
        if (input == null || input.isEmpty()) {
            return Component.empty();
        }
        String result = input;
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            String key = pairs[i];
            String value = pairs[i + 1] == null ? "" : pairs[i + 1];
            result = result.replace("%" + key + "%", value);
        }
        return format(result);
    }

    public static String normalizeHex(String input) {
        Matcher matcher = AND_HEX_PATTERN.matcher(input);
        StringBuilder out = new StringBuilder(input.length() + 16);
        while (matcher.find()) {
            String hex = matcher.group(1) != null ? matcher.group(1) : matcher.group(2);
            matcher.appendReplacement(out, Matcher.quoteReplacement("&#" + hex));
        }
        matcher.appendTail(out);
        return out.toString();
    }

    public static String strip(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        String normalized = normalizeHex(input);
        return LegacyComponentSerializer.legacySection().serialize(SERIALIZER.deserialize(normalized))
                .replaceAll("§[0-9a-fA-Fk-oK-OrRxX]", "");
    }

    public static boolean isHexColor(String value) {
        return value != null && HEX_PATTERN.matcher(value).matches();
    }
}
