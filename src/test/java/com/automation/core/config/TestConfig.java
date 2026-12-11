package com.automation.core.config;

import java.net.URI;
import java.util.Optional;

public record TestConfig(
        Optional<URI> baseUrl,
        Browser browser,
        boolean headless,
        int timeout,
        boolean screenshotOnFailure,
        boolean traceOnFailure,
        boolean video) {

    public enum Browser {
        CHROMIUM
    }

    /**
     * Call from a BaseTest subclass's BeforeAll method, after configuration loads and before per-test contexts are created.
     */
    public URI requireBaseUrl() {
        return baseUrl.orElseThrow(() -> new IllegalStateException(
                "Property 'baseUrl' must contain an HTTP or HTTPS URL before application tests run."));
    }
}
