package com.automation.frameworktests;

import com.automation.core.browser.PlaywrightManager;
import com.automation.core.config.TestConfig;
import com.automation.core.setup.BaseTest;
import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Route;
import com.microsoft.playwright.TimeoutError;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.platform.launcher.core.LauncherConfig;
import org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder;
import org.junit.platform.launcher.core.LauncherFactory;
import org.junit.platform.launcher.listeners.SummaryGeneratingListener;

import java.net.URI;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;

class BrowserManagementTest {
    private static final String PARALLEL_ENABLED = "junit.jupiter.execution.parallel.enabled";

    @Test
    void resolvesRelativeNavigationAgainstConfiguredBaseUrl() {
        var config = new TestConfig(Optional.of(URI.create("http://127.0.0.1/framework/")),
                TestConfig.Browser.CHROMIUM, true, 5_000, false, false, false);
        try (var manager = new PlaywrightManager(config)) {
            Page page = manager.createPage();
            page.route("**/*", route -> route.fulfill(new Route.FulfillOptions()
                    .setContentType("text/html")
                    .setBody("<title>Relative navigation</title>")));

            page.navigate("details");

            assertEquals("http://127.0.0.1/framework/details", page.url());
            assertEquals("Relative navigation", page.title());
        }
    }

    @Test
    void appliesActionAndNavigationTimeouts() {
        try (var manager = new PlaywrightManager(headlessConfig(TestConfig.Browser.CHROMIUM, 500))) {
            Page page = manager.createPage();

            TimeoutError actionTimeout = assertThrows(TimeoutError.class, () -> page.locator("#missing").click());
            assertTrue(actionTimeout.getMessage().contains("Timeout 500ms exceeded"));

            // Intercept the request locally so navigation can time out without any network access.
            page.route("http://127.0.0.1/**", route -> {});
            TimeoutError navigationTimeout = assertThrows(TimeoutError.class,
                    () -> page.navigate("http://127.0.0.1/"));
            assertTrue(navigationTimeout.getMessage().contains("Timeout 500ms exceeded"));
        }
    }

    @Test
    void closesActivePageAndBrowserWhenTestWorkFails() {
        var manager = new PlaywrightManager(headlessConfig(TestConfig.Browser.CHROMIUM, 5_000));
        Page page;
        Browser browser;
        var failure = new IllegalStateException("Simulated test failure");
        try (manager) {
            page = manager.createPage();
            browser = page.context().browser();

            assertSame(failure, assertThrows(IllegalStateException.class, () -> {
                try (manager) {
                    throw failure;
                }
            }));
        }

        assertTrue(page.isClosed());
        assertFalse(browser.isConnected());
    }

    @Test
    void baseTestReusesBrowserAndIsolatesContextsOnOwningThreads() {
        var request = LauncherDiscoveryRequestBuilder.request()
                .selectors(selectClass(FirstBrowserClass.class), selectClass(SecondBrowserClass.class))
                .build();
        var listener = new SummaryGeneratingListener();
        var launcherConfig = LauncherConfig.builder()
                .enableTestExecutionListenerAutoRegistration(false)
                .build();
        LauncherFactory.create(launcherConfig).execute(request, listener);

        var summary = listener.getSummary();
        assertTrue(summary.getFailures().isEmpty(), () -> summary.getFailures().stream()
                .map(failure -> failure.getTestIdentifier().getDisplayName() + ": " + failure.getException())
                .toList().toString());
        assertEquals(4, summary.getTestsSucceededCount());
    }

    private static TestConfig headlessConfig(TestConfig.Browser browser, int timeout) {
        return new TestConfig(Optional.empty(), browser, true, timeout, true, true, false);
    }

    @TestMethodOrder(MethodOrderer.OrderAnnotation.class)
    abstract static class LifecycleChecks extends BaseTest {
        private static final CyclicBarrier CLASS_RENDEZVOUS = new CyclicBarrier(2);
        private Thread owner;
        private Page previousPage;
        private BrowserContext previousContext;
        private Browser browser;

        @BeforeAll
        void rememberClassThread() {
            owner = Thread.currentThread();
        }

        @Test
        @Order(1)
        void ownsAnIndependentBrowserSession() throws Exception {
            assertSame(owner, Thread.currentThread());
            assertEquals(config().browser().name().toLowerCase(Locale.ROOT),
                    page().context().browser().browserType().name());
            assertEquals("about:blank", page().url());
            previousPage = page();
            previousContext = page().context();
            browser = previousContext.browser();

            boolean parallel = LauncherDiscoveryRequestBuilder.request().build().getConfigurationParameters()
                    .getBoolean(PARALLEL_ENABLED).orElse(false);
            if (parallel) {
                CLASS_RENDEZVOUS.await(20, TimeUnit.SECONDS);
            }
            assertEquals(1, browser.contexts().size());
            assertSame(previousContext, browser.contexts().getFirst());
            if (parallel) {
                CLASS_RENDEZVOUS.await(20, TimeUnit.SECONDS);
            }
        }

        @Test
        @Order(2)
        void keepsTheBrowserAndReplacesTheContext() {
            assertSame(owner, Thread.currentThread());
            assertTrue(previousPage.isClosed());
            assertNotSame(previousPage, page());
            assertNotSame(previousContext, page().context());
            assertSame(browser, page().context().browser());
            assertEquals(1, browser.contexts().size());
        }

        @AfterEach
        void runsTestCleanupOnTheClassThread() {
            assertSame(owner, Thread.currentThread());
        }

        @AfterAll
        void checksThatTheLastContextWasClosed() {
            assertSame(owner, Thread.currentThread());
            if (browser != null) {
                assertTrue(browser.contexts().isEmpty());
            }
        }
    }

    static class FirstBrowserClass extends LifecycleChecks {
    }

    static class SecondBrowserClass extends LifecycleChecks {
    }
}
