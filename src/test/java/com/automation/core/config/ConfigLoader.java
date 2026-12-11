package com.automation.core.config;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.util.Locale;
import java.util.Optional;
import java.util.Properties;

public final class ConfigLoader {
    private ConfigLoader() {
    }

    public static TestConfig load() {
        return load(System.getProperty("env", "sit"));
    }

    public static TestConfig load(String environment) {
        if (environment == null || !environment.matches("[a-z][a-z0-9_-]*")) {
            throw new IllegalArgumentException(
                    "Invalid environment name. Use a lowercase letter followed by lowercase letters, digits, hyphens or underscores.");
        }

        String resource = "/environments/" + environment + ".properties";
        Properties properties = new Properties();
        InputStream stream = ConfigLoader.class.getResourceAsStream(resource);
        if (stream == null) {
            throw new IllegalArgumentException("Environment configuration file not found: " + resource);
        }
        try (stream) {
            properties.load(stream);
        } catch (IOException | IllegalArgumentException e) {
            // Properties can include input values in parsing errors.
            throw new IllegalArgumentException("Cannot read properties file: " + resource);
        }

        return parse(properties);
    }

    static TestConfig parse(Properties properties) {
        return new TestConfig(
                parseBaseUrl(required(properties, "baseUrl")),
                parseBrowser(required(properties, "browser")),
                parseBoolean(properties, "headless"),
                parseTimeout(required(properties, "timeout")),
                parseBoolean(properties, "screenshotOnFailure"),
                parseBoolean(properties, "traceOnFailure"),
                parseBoolean(properties, "video"));
    }

    private static String required(Properties properties, String name) {
        String value = properties.getProperty(name);
        if (value == null) {
            throw new IllegalArgumentException("Missing required property '" + name + "'.");
        }
        return value.strip();
    }

    private static TestConfig.Browser parseBrowser(String value) {
        if (!"chromium".equalsIgnoreCase(value)) {
            throw new IllegalArgumentException("Property 'browser' must be chromium.");
        }
        return TestConfig.Browser.CHROMIUM;
    }

    private static boolean parseBoolean(Properties properties, String name) {
        return switch (required(properties, name).toLowerCase(Locale.ROOT)) {
            case "true" -> true;
            case "false" -> false;
            default -> throw new IllegalArgumentException("Property '" + name + "' must be true or false.");
        };
    }

    private static int parseTimeout(String value) {
        try {
            int timeout = Integer.parseInt(value);
            if (timeout > 0) {
                return timeout;
            }
        } catch (NumberFormatException e) {
            // Report the same requirement for malformed and out-of-range values.
        }
        throw new IllegalArgumentException("Property 'timeout' must be a positive integer in milliseconds.");
    }

    private static Optional<URI> parseBaseUrl(String value) {
        if (value.isEmpty()) {
            return Optional.empty();
        }

        try {
            URI uri = URI.create(value);
            String scheme = uri.getScheme();
            if (("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme))
                    && uri.getHost() != null && uri.getRawUserInfo() == null && uri.getPort() <= 65535) {
                return Optional.of(uri);
            }
        } catch (IllegalArgumentException e) {
            // The URI parser can include the supplied URL in its exception.
        }
        throw new IllegalArgumentException(
                "Property 'baseUrl' must be an absolute HTTP or HTTPS URL with a valid host, no embedded credentials and a valid port if specified.");
    }
}
