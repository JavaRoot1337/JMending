package ru.javaroot.jmending.text;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TextFormatterTest {

    @Test
    void normalizesBothHexForms() {
        assertEquals("&#7CE7FFText", TextFormatter.normalizeHex("&7CE7FFText"));
        assertEquals("&#7CE7FFText", TextFormatter.normalizeHex("&#7CE7FFText"));
    }

    @Test
    void stripsColorCodesAndReplacesPlaceholders() {
        assertEquals("Hello world", TextFormatter.strip("&#7CE7FFHello &7world"));
        assertTrue(TextFormatter.isHexColor("#7CE7FF"));
        assertTrue(TextFormatter.isHexColor("&7CE7FF"));
    }
}
