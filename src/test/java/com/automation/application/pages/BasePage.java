package com.automation.application.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;

public abstract class BasePage {
    private static final Logger LOG = LoggerFactory.getLogger(BasePage.class);

    protected static final double RECORD_LOAD_TIMEOUT_MS = 60_000;
    protected static final double SAVE_TIMEOUT_MS = 60_000;
    protected final Page page;

    protected BasePage(Page page) {
        this.page = Objects.requireNonNull(page, "page");
    }

    protected void navigate(String pathOrUrl) {
        LOG.info("Navigate to page");
        page.navigate(pathOrUrl);
    }

    protected void click(Locator locator, String description) {
        LOG.info("Click {}", description);
        locator.click();
    }

    protected void fill(Locator locator, String value, String description) {
        LOG.info("Fill {}", description);
        locator.fill(value);
    }

    protected void fillSensitive(Locator locator, String value, String description) {
        fill(locator, value, description);
    }

    public abstract void expectLoaded();
}
