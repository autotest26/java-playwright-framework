package com.automation.application.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.assertions.LocatorAssertions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.util.regex.Pattern;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

public final class LoginPage extends BasePage {
    private static final Logger LOG = LoggerFactory.getLogger(LoginPage.class);
    private final Locator username;
    private final Locator next;
    private final Locator password;
    private final Locator signIn;
    private final Locator staySignedIn;
    private final Locator no;
    private final Locator dashboard;

    public LoginPage(Page page) {
        super(page);
        username = page.getByRole(AriaRole.TEXTBOX,
                new Page.GetByRoleOptions().setName(Pattern.compile("email, phone, or Skype", Pattern.CASE_INSENSITIVE)));
        next = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Next").setExact(true));
        password = page.locator("input[type=password]:visible");
        signIn = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Sign in").setExact(true));
        staySignedIn = page.getByText("Stay signed in?", new Page.GetByTextOptions().setExact(true));
        no = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("No").setExact(true));
        dashboard = page.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setName("Sales dashboard").setExact(true));
    }

    @Override
    public void expectLoaded() {
        assertThat(username).isVisible(new LocatorAssertions.IsVisibleOptions().setTimeout(RECORD_LOAD_TIMEOUT_MS));
    }

    public void signIn(URI applicationUrl, String user, String secret, DashboardPage salesDashboard) {
        String stage = "opening the configured Sales app";
        try {
            navigate(applicationUrl.toString());
            page.waitForCondition(() -> dashboard.isVisible() || username.isVisible(),
                    new Page.WaitForConditionOptions().setTimeout(RECORD_LOAD_TIMEOUT_MS));
            if (!dashboard.isVisible()) {
                stage = "entering Microsoft credentials";
                expectLoaded();
                requireMicrosoftSignIn();
                fillSensitive(username, user, "Microsoft account");
                click(next, "Continue Microsoft sign-in");
                password.waitFor(new Locator.WaitForOptions().setTimeout(RECORD_LOAD_TIMEOUT_MS));
                requireMicrosoftSignIn();
                fillSensitive(password, secret, "Microsoft password");
                click(signIn, "Submit Microsoft sign-in");
                stage = "waiting for Microsoft sign-in or MFA to finish";
                LOG.info("Complete MFA in the Chromium window if Microsoft requests it");
                page.waitForCondition(() -> dashboard.isVisible() || staySignedIn.isVisible(),
                        new Page.WaitForConditionOptions().setTimeout(180_000));
                if (staySignedIn.isVisible()) {
                    stage = "declining the Stay signed in prompt";
                    requireMicrosoftSignIn();
                    click(no, "Decline staying signed in");
                }
            }
            stage = "waiting for the redirect back to Dynamics";
            page.waitForURL(url -> {
                URI current = URI.create(url);
                return "https".equalsIgnoreCase(current.getScheme())
                        && applicationUrl.getHost().equalsIgnoreCase(current.getHost());
            }, new Page.WaitForURLOptions().setTimeout(RECORD_LOAD_TIMEOUT_MS));
            stage = "waiting for the Sales dashboard and Leads navigation";
            salesDashboard.expectLoaded();
        } catch (RuntimeException | AssertionError failure) {
            // Playwright errors during sign-in can include submitted values or redirect parameters.
            throw new IllegalStateException("Dynamics sign-in stopped while " + stage
                    + ". Check the headed browser for a sign-in message or unfinished MFA.");
        }
    }

    private void requireMicrosoftSignIn() {
        URI current = URI.create(page.url());
        if (!"https".equalsIgnoreCase(current.getScheme())
                || !"login.microsoftonline.com".equalsIgnoreCase(current.getHost())) {
            throw new IllegalStateException("Unexpected Microsoft sign-in host");
        }
    }
}
