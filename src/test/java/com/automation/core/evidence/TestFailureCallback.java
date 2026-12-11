package com.automation.core.evidence;

import com.microsoft.playwright.Page;
import org.junit.jupiter.api.extension.AfterTestExecutionCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.opentest4j.TestAbortedException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.Supplier;

public final class TestFailureCallback implements AfterTestExecutionCallback {
    private final Supplier<EvidenceManager> evidence;
    private final Supplier<Page> page;

    public TestFailureCallback(Supplier<EvidenceManager> evidence, Supplier<Page> page) {
        this.evidence = evidence;
        this.page = page;
    }

    @Override
    public void afterTestExecution(ExtensionContext context) {
        Throwable result = context.getExecutionException().orElse(null);
        Throwable failure = result instanceof TestAbortedException ? null : result;
        EvidenceManager current = evidence.get();
        try {
            if (current != null) {
                current.bindToResult(context.getUniqueId());
                current.finish(page.get(), failure);
            }
        } finally {
            Logger log = LoggerFactory.getLogger(context.getRequiredTestClass());
            log.info("Completed test method {} ({})", context.getRequiredTestMethod().getName(),
                    failure != null ? "failed" : result != null ? "aborted" : "passed");
        }
    }
}
