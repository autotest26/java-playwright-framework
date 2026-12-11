package com.automation.core.setup;

import com.automation.core.browser.PlaywrightManager;
import com.automation.core.config.ConfigLoader;
import com.automation.core.config.TestConfig;
import com.automation.core.evidence.EvidenceManager;
import com.automation.core.evidence.TestFailureCallback;
import com.microsoft.playwright.Page;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestInfo;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public abstract class BaseTest {
    private TestConfig config;
    private PlaywrightManager manager;
    private Page page;
    private EvidenceManager evidence;

    @RegisterExtension
    final TestFailureCallback testFailureCallback = new TestFailureCallback(() -> evidence, () -> page);

    @BeforeAll
    final void startBrowser() {
        config = ConfigLoader.load();
        manager = new PlaywrightManager(config);
    }

    @BeforeEach
    final void createTestPage(TestInfo testInfo) {
        LoggerFactory.getLogger(getClass()).info("Starting test method {}", testInfo.getTestMethod().orElseThrow().getName());
        evidence = new EvidenceManager(config, Path.of("target", "evidence"), evidenceEnabled(testInfo));
        page = manager.createPage(evidence.contextOptions());
        evidence.start(page, startFailureEvidenceImmediately());
    }

    /** Override for tests whose entire context must remain free of evidence recording. */
    protected boolean evidenceEnabled(TestInfo testInfo) {
        return true;
    }

    protected boolean startFailureEvidenceImmediately() {
        return true;
    }

    /** Start failure screenshots and tracing after sign-in. */
    protected final void startEvidenceAfterAuthentication() {
        evidence.startFailureEvidence(page);
    }

    @AfterEach
    final void closeTestContext() {
        try {
            if (manager != null) {
                manager.closeContext();
            }
            if (evidence != null) {
                evidence.attachFinalizedVideo();
            }
        } finally {
            page = null;
            evidence = null;
        }
    }

    @AfterAll
    final void stopBrowser() {
        if (manager != null) {
            manager.close();
        }
    }

    protected final Page page() {
        return page;
    }

    protected final TestConfig config() {
        return config;
    }
}
