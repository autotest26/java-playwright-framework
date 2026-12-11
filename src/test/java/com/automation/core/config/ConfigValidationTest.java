package com.automation.core.config;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigValidationTest {
    @ParameterizedTest
    @CsvSource({
            "browser, firefox",
            "browser, webkit",
            "headless, yes",
            "timeout, 0",
            "baseUrl, https://user:private-marker@example.test/",
            "video,"
    })
    void rejectsInvalidSettingsWithoutIncludingSecrets(String key, String value) {
        var properties = new Properties();
        properties.setProperty("baseUrl", "");
        properties.setProperty("browser", "chromium");
        properties.setProperty("headless", "false");
        properties.setProperty("timeout", "30000");
        properties.setProperty("screenshotOnFailure", "true");
        properties.setProperty("traceOnFailure", "true");
        properties.setProperty("video", "false");

        if (value == null) {
            properties.remove(key);
        } else {
            properties.setProperty(key, value);
        }

        var error = assertThrows(IllegalArgumentException.class, () -> ConfigLoader.parse(properties));
        assertTrue(error.getMessage().contains("'" + key + "'"));
        assertFalse(error.getMessage().contains("private-marker"));
    }
}
