package com.automation.frameworktests;

import com.automation.core.browser.PlaywrightManager;
import com.automation.core.config.TestConfig;
import com.automation.core.evidence.EvidenceManager;
import com.automation.core.evidence.TestFailureCallback;
import com.microsoft.playwright.Page;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.platform.launcher.core.LauncherConfig;
import org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder;
import org.junit.platform.launcher.core.LauncherFactory;
import org.junit.platform.launcher.listeners.SummaryGeneratingListener;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;

class EvidenceTest {
    @Test
    void verifiesEvidenceWithoutReportingFixtureFailuresAsSuiteFailures() {
        var request = LauncherDiscoveryRequestBuilder.request()
                .selectors(selectClass(EvidenceScenarios.class))
                .build();
        var summaryListener = new SummaryGeneratingListener();
        var launcherConfig = LauncherConfig.builder()
                .enableTestExecutionListenerAutoRegistration(false)
                .build();
        LauncherFactory.create(launcherConfig).execute(request, summaryListener);

        var summary = summaryListener.getSummary();
        assertEquals(1, summary.getTestsSucceededCount(), () -> summary.getFailures().stream()
                .map(failure -> failure.getException().toString()).toList().toString());
        assertEquals(5, summary.getTestsFailedCount());
        var failedScenarios = new HashSet<Scenario>();
        for (var result : summary.getFailures()) {
            var failure = assertInstanceOf(ControlledFailure.class, result.getException());
            failedScenarios.add(failure.scenario);
            var suppressed = failure.getSuppressed();
            assertEquals(failure.scenario == Scenario.SCREENSHOT_ERROR ? 1 : 0, suppressed.length,
                    () -> Arrays.toString(suppressed));
            if (failure.scenario == Scenario.SCREENSHOT_ERROR) {
                assertTrue(suppressed[0].getMessage().startsWith("Could not save screenshot"));
            }
        }
        assertEquals(Set.of(Scenario.FAILURE, Scenario.REPEAT_FAILURE, Scenario.DISABLED,
                Scenario.SENSITIVE, Scenario.SCREENSHOT_ERROR), failedScenarios);
    }

    enum Scenario {
        FAILURE, REPEAT_FAILURE, SUCCESS_WITH_VIDEO, DISABLED, SENSITIVE, SCREENSHOT_ERROR
    }

    static final class ControlledFailure extends AssertionError {
        private final Scenario scenario;

        ControlledFailure(Scenario scenario) {
            super("Controlled evidence fixture failure");
            this.scenario = scenario;
        }
    }

    @TestInstance(TestInstance.Lifecycle.PER_CLASS)
    static class EvidenceScenarios {
        @TempDir
        static Path temp;

        private PlaywrightManager browser;
        private EvidenceManager evidence;
        private Page page;
        private Scenario scenario;
        private Path root;
        private Set<Path> existingFiles;

        @RegisterExtension
        final TestFailureCallback callback = new TestFailureCallback(() -> evidence, () -> page);

        @BeforeAll
        void startBrowser() {
            browser = new PlaywrightManager(config(false, false));
        }

        @ParameterizedTest
        @EnumSource(Scenario.class)
        void exercisesEvidence(Scenario current) throws IOException {
            scenario = current;
            root = temp.resolve(scenario == Scenario.FAILURE || scenario == Scenario.REPEAT_FAILURE
                    ? "shared" : scenario.name());
            if (scenario == Scenario.SCREENSHOT_ERROR) {
                Files.createDirectories(root);
                Files.createFile(root.resolve("screenshots"));
            }
            existingFiles = files();

            boolean failureEvidence = scenario != Scenario.DISABLED;
            boolean video = scenario == Scenario.SUCCESS_WITH_VIDEO || scenario == Scenario.SENSITIVE;
            evidence = new EvidenceManager(config(failureEvidence, video), root, scenario != Scenario.SENSITIVE);
            page = browser.createPage(evidence.contextOptions());
            evidence.start(page);
            page.setContent("<p>Evidence fixture</p>");

            if (scenario != Scenario.SUCCESS_WITH_VIDEO) {
                throw new ControlledFailure(scenario);
            }
        }

        @AfterEach
        void verifiesCaptureAndAlwaysClosesContext() throws IOException {
            try {
                assertFalse(page.isClosed());
                var created = new HashSet<>(files());
                created.removeAll(existingFiles);
                int screenshots = scenario == Scenario.FAILURE || scenario == Scenario.REPEAT_FAILURE ? 1 : 0;
                int traces = screenshots == 1 || scenario == Scenario.SCREENSHOT_ERROR ? 1 : 0;
                assertEquals(screenshots, count(created, ".png"));
                assertEquals(traces, count(created, ".zip"));
                if (scenario == Scenario.DISABLED || scenario == Scenario.SENSITIVE) {
                    assertFalse(Files.exists(root));
                }
            } finally {
                browser.closeContext();
            }
            assertTrue(page.isClosed());

            var created = new HashSet<>(files());
            created.removeAll(existingFiles);
            assertEquals(scenario == Scenario.SUCCESS_WITH_VIDEO ? 1 : 0, count(created, ".webm"));
        }

        @AfterAll
        void stopBrowser() {
            if (browser != null) {
                browser.close();
            }
        }

        private Set<Path> files() throws IOException {
            if (!Files.exists(root)) {
                return Set.of();
            }
            try (var paths = Files.walk(root)) {
                return paths.filter(Files::isRegularFile).collect(Collectors.toSet());
            }
        }

        private long count(Set<Path> paths, String extension) {
            return paths.stream().filter(path -> path.toString().endsWith(extension)).count();
        }

        private static TestConfig config(boolean failureEvidence, boolean video) {
            return new TestConfig(Optional.empty(), TestConfig.Browser.CHROMIUM, true,
                    5_000, failureEvidence, failureEvidence, video);
        }
    }
}
