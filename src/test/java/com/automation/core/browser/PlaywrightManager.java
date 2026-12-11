package com.automation.core.browser;

import com.automation.core.config.TestConfig;
import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;

/**
 * Owns one browser and at most one active test context on the calling thread.
 */
public final class PlaywrightManager implements AutoCloseable {
    private final Playwright playwright;
    private final Browser browser;
    private final TestConfig config;
    private BrowserContext context;
    private boolean closed;

    public PlaywrightManager(TestConfig config) {
        this.config = config;
        playwright = Playwright.create();
        try {
            browser = BrowserFactory.launch(playwright, config);
        } catch (RuntimeException | Error failure) {
            try (playwright) {
                throw failure;
            }
        }
    }

    public Page createPage() {
        return createPage(new Browser.NewContextOptions());
    }

    public Page createPage(Browser.NewContextOptions options) {
        if (closed || context != null) {
            throw new IllegalStateException("Creating a test page requires an open manager with no active context.");
        }

        config.baseUrl().ifPresent(url -> options.setBaseURL(url.toString()));
        BrowserContext newContext = browser.newContext(options);
        try {
            newContext.setDefaultTimeout(config.timeout());
            newContext.setDefaultNavigationTimeout(config.timeout());
            Page page = newContext.newPage();
            context = newContext;
            return page;
        } catch (RuntimeException | Error failure) {
            try (newContext) {
                throw failure;
            }
        }
    }

    public void closeContext() {
        if (context != null) {
            BrowserContext current = context;
            context = null;
            current.close();
        }
    }

    @Override
    public void close() {
        if (!closed) {
            closed = true;
            try (playwright; browser) {
                closeContext();
            }
        }
    }
}
