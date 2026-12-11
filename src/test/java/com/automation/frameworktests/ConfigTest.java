package com.automation.frameworktests;

import com.automation.core.config.ConfigLoader;
import com.automation.core.config.TestConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigTest {
    private static final String FIXTURE_ENVIRONMENT = "config-test-fixture";

    @Test
    void loadsTheSelectedEnvironmentOrDefaultsToSit() {
        assertEquals(ConfigLoader.load(System.getProperty("env", "sit")), ConfigLoader.load());
    }

    @Test
    void loadsTypedFixtureSettings() {
        TestConfig config = ConfigLoader.load(FIXTURE_ENVIRONMENT);

        assertTrue(config.baseUrl().isEmpty());
        assertEquals(TestConfig.Browser.CHROMIUM, config.browser());
        assertTrue(config.headless());
        assertEquals(12_345, config.timeout());
        assertTrue(config.screenshotOnFailure());
        assertTrue(config.traceOnFailure());
        assertFalse(config.video());
    }

    @Test
    void applicationSetupRequiresAnApplicationUrl() {
        TestConfig config = ConfigLoader.load(FIXTURE_ENVIRONMENT);

        IllegalStateException error = assertThrows(IllegalStateException.class, config::requireBaseUrl);
        assertTrue(error.getMessage().contains("baseUrl"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"../sit", "SIT", "sit.properties", " sit", "sit/other"})
    void rejectsInvalidEnvironmentNames(String name) {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> ConfigLoader.load(name));
        assertTrue(error.getMessage().contains("Invalid environment name"));
    }

    @Test
    void rejectsMissingEnvironmentFiles() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> ConfigLoader.load("missing-config-test-environment"));
        assertTrue(error.getMessage().contains("/environments/missing-config-test-environment.properties"));
    }
}
