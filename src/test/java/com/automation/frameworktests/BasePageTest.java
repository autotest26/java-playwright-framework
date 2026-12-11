package com.automation.frameworktests;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.automation.application.pages.BasePage;
import com.automation.core.setup.BaseTest;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BasePageTest extends BaseTest {
    @Test
    void navigatesToAnAbsoluteUrl() {
        new ExamplePage(page()).open("about:blank#base-page");
        assertEquals("about:blank#base-page", page().url());
    }

    @Test
    void usesNativeActionsAndReadinessAssertions() {
        page().setContent("""
                <h1>Example page</h1>
                <label>Name <input></label>
                <button disabled>Save</button>
                <output aria-label="Result"></output>
                <script>
                  const button = document.querySelector('button');
                  document.querySelector('input').addEventListener('input', () => {
                    requestAnimationFrame(() => requestAnimationFrame(() => button.disabled = false));
                  });
                  button.addEventListener('click', () => {
                    document.querySelector('output').textContent = document.querySelector('input').value;
                  });
                </script>
                """);
        ExamplePage example = new ExamplePage(page());

        example.expectLoaded();
        example.enterName("Sample name");
        example.save();

        assertThat(page().getByLabel("Result")).hasText("Sample name");
    }

    @Test
    void logsDescriptionsWithoutInputValuesOrUrlParameters() {
        Logger logger = (Logger) LoggerFactory.getLogger(BasePage.class);
        var events = new ListAppender<ILoggingEvent>();
        events.start();
        logger.addAppender(events);
        try {
            ExamplePage example = new ExamplePage(page());
            example.open("about:blank#private-url-marker");
            page().setContent("<label>Name <input></label><label>Password <input type='password'></label>");
            example.enterName("private-name-marker");
            example.enterPassword("private-password-marker");
            assertThat(page().getByLabel("Password")).hasValue("private-password-marker");

            var messages = events.list.stream().map(ILoggingEvent::getFormattedMessage).toList();
            assertTrue(messages.contains("Navigate to page"));
            assertTrue(messages.contains("Fill Name"));
            assertTrue(messages.contains("Fill Password"));
            assertFalse(messages.stream().anyMatch(message -> message.contains("private-")));
        } finally {
            logger.detachAppender(events);
            events.stop();
        }
    }

    private static final class ExamplePage extends BasePage {
        private ExamplePage(Page page) {
            super(page);
        }

        private void open(String url) {
            navigate(url);
        }

        private void enterName(String value) {
            fill(page.getByLabel("Name"), value, "Name");
        }

        private void enterPassword(String value) {
            fillSensitive(page.getByLabel("Password"), value, "Password");
        }

        private void save() {
            click(page.getByRole(AriaRole.BUTTON,
                    new Page.GetByRoleOptions().setName("Save")), "Save");
        }

        @Override
        public void expectLoaded() {
            assertThat(page.getByRole(AriaRole.HEADING,
                    new Page.GetByRoleOptions().setName("Example page"))).isVisible();
        }
    }
}
