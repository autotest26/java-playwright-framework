package com.automation.core.browser;

import com.automation.core.config.TestConfig;
import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Playwright;

final class BrowserFactory {
    private BrowserFactory() {
    }

    static Browser launch(Playwright playwright, TestConfig config) {
        return playwright.chromium().launch(new BrowserType.LaunchOptions().setHeadless(config.headless()));
    }
}
