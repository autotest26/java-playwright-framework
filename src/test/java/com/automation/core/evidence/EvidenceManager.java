package com.automation.core.evidence;

import com.automation.core.config.TestConfig;
import com.microsoft.playwright.Browser;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Tracing;
import com.microsoft.playwright.Video;
import io.qameta.allure.Allure;
import io.qameta.allure.junitplatform.AllureJunitPlatform;
import io.qameta.allure.model.Attachment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

/** Owns evidence settings and paths for one test invocation. */
public final class EvidenceManager {
    private static final Logger LOG = LoggerFactory.getLogger(EvidenceManager.class);

    private final TestConfig config;
    private final Path root;
    private final String id = UUID.randomUUID().toString();
    private final boolean enabled;
    private boolean failureEvidenceEnabled;
    private boolean tracing;
    private Video video;
    private String resultId;

    public EvidenceManager(TestConfig config, Path root, boolean enabled) {
        this.config = config;
        this.root = root;
        this.enabled = enabled;
    }

    public Browser.NewContextOptions contextOptions() {
        var options = new Browser.NewContextOptions();
        if (enabled && config.video()) {
            options.setRecordVideoDir(directory("videos").resolve(id));
        }
        return options;
    }

    public void start(Page page) {
        start(page, true);
    }

    public void start(Page page, boolean captureFailureEvidence) {
        if (enabled && config.video()) {
            video = page.video();
        }
        if (captureFailureEvidence) {
            startFailureEvidence(page);
        }
    }

    public void startFailureEvidence(Page page) {
        if (!enabled || failureEvidenceEnabled) {
            return;
        }
        if (config.traceOnFailure()) {
            page.context().tracing().start(new Tracing.StartOptions().setScreenshots(true).setSnapshots(true));
            tracing = true;
        }
        failureEvidenceEnabled = true;
    }

    void bindToResult(String junitId) {
        var lifecycle = Allure.getLifecycle();
        lifecycle.getCurrentTestCase().ifPresent(uuid -> lifecycle.updateTestCase(uuid, result -> {
            if (result.getLabels().stream().anyMatch(label ->
                    AllureJunitPlatform.JUNIT_PLATFORM_UNIQUE_ID.equals(label.getName())
                            && junitId.equals(label.getValue()))) {
                resultId = uuid;
            }
        }));
    }

    void finish(Page page, Throwable failure) {
        if (page == null) {
            return;
        }

        if (failure != null && failureEvidenceEnabled && config.screenshotOnFailure() && !page.isClosed()) {
            collect("save screenshot", failure, () -> {
                Path path = directory("screenshots").resolve(id + ".png");
                page.screenshot(new Page.ScreenshotOptions().setPath(path));
                attachSavedFile("Failure screenshot", "image/png", path);
            });
        }

        if (tracing) {
            tracing = false;
            collect("stop trace", failure, () -> {
                if (failure == null) {
                    page.context().tracing().stop();
                } else {
                    Path path = directory("traces").resolve(id + ".zip");
                    page.context().tracing().stop(new Tracing.StopOptions().setPath(path));
                    attachSavedFile("Playwright trace", "application/zip", path);
                }
            });
        }
    }

    /** Call only after the browser context has been closed successfully. */
    public void attachFinalizedVideo() {
        if (video != null && resultId != null) {
            collect("attach video", null, () -> attachSavedFile("Playwright video", "video/webm", video.path()));
        }
    }

    void attachSavedFile(String name, String type, Path path) {
        if (resultId == null || !enabled) {
            return;
        }
        var lifecycle = Allure.getLifecycle();
        String extension = path.getFileName().toString().substring(path.getFileName().toString().lastIndexOf('.'));
        String source = UUID.randomUUID() + "-attachment" + extension;
        try (var input = Files.newInputStream(path)) {
            lifecycle.writeAttachment(source, input);
            lifecycle.updateTestCase(resultId, result -> result.getAttachments()
                    .add(new Attachment().setName(name).setType(type).setSource(source)));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private Path directory(String name) {
        try {
            return Files.createDirectories(root.resolve(name));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void collect(String operation, Throwable failure, Runnable action) {
        try {
            action.run();
        } catch (RuntimeException error) {
            // Playwright exception messages may contain page content, URLs or input values.
            String message = "Could not " + operation + " (" + error.getClass().getSimpleName() + ")";
            LOG.warn("{}", message);
            if (failure != null) {
                failure.addSuppressed(new IllegalStateException(message));
            }
        }
    }
}
