package com.automation.application.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.JSHandle;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.assertions.LocatorAssertions;
import com.microsoft.playwright.options.AriaRole;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.regex.Pattern;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

public final class OpportunityFormPage extends BasePage {
    private static final double FORM_READY_TIMEOUT_MS = 90_000;
    private static final double HEADER_EDIT_TIMEOUT_MS = 60_000;

    private final Locator form;
    private final Locator formHeader;
    private final Locator headerEditor;
    private final Locator headerFlyout;
    private final Locator revenue;
    private final Locator closeDate;
    private final Locator calendarIcon;
    private final Locator calendar;
    private final Locator nextMonth;
    private final Locator opportunityCommands;
    private final Locator moreCommands;
    private final Locator save;
    private final Locator saved;
    private final Locator closeAsWon;
    private final Locator confirmation;
    private final Locator actualRevenue;
    private final Locator confirm;

    public OpportunityFormPage(Page page, String topic) {
        super(page);
        form = page.getByRole(AriaRole.FORM, new Page.GetByRoleOptions().setName(topic).setExact(true));
        formHeader = form.locator("[data-id='form-header']");
        headerEditor = form.getByRole(AriaRole.BUTTON,
                new Locator.GetByRoleOptions().setName("More Header Editable Fields").setExact(true));
        // Dynamics renders the header flyout outside the opportunity form.
        headerFlyout = page.locator("[data-id='headerFieldsFlyout']");
        revenue = headerFlyout.getByRole(AriaRole.TEXTBOX,
                new Locator.GetByRoleOptions().setName("Est. revenue").setExact(true));
        closeDate = headerFlyout.getByRole(AriaRole.COMBOBOX,
                new Locator.GetByRoleOptions().setName("Est. close date").setExact(true));
        calendarIcon = headerFlyout.locator("[data-id='header_estimatedclosedate'] .fui-Input__contentAfter > svg");
        calendar = page.getByRole(AriaRole.DIALOG, new Page.GetByRoleOptions().setName("Calendar").setExact(true));
        nextMonth = calendar.getByRole(AriaRole.BUTTON,
                new Locator.GetByRoleOptions().setName(Pattern.compile("^Navigate to next month")));
        save = form.getByRole(AriaRole.MENUITEM, new Locator.GetByRoleOptions()
                .setName("Save (CTRL+S) Save this Opportunity.")
                .setDescription("Save this Opportunity.").setExact(true));
        saved = form.getByRole(AriaRole.STATUS,
                new Locator.GetByRoleOptions().setName("Save status - Saved").setExact(true));
        // The toolbar belongs to the grid when the record opens in a side pane.
        opportunityCommands = page.getByRole(AriaRole.MENUBAR,
                new Page.GetByRoleOptions().setName(Pattern.compile("^(Opportunity )?Commands$")));
        moreCommands = page.getByRole(AriaRole.MENUITEM,
                new Page.GetByRoleOptions().setName("More commands for Opportunity").setExact(true));
        closeAsWon = page.getByRole(AriaRole.MENUITEM, new Page.GetByRoleOptions()
                .setName("Close as won Close this opportunity as won and update the status reason.").setExact(true));
        confirmation = page.getByRole(AriaRole.DIALOG, new Page.GetByRoleOptions().setName("Close opportunity").setExact(true));
        actualRevenue = confirmation.getByRole(AriaRole.TEXTBOX,
                new Locator.GetByRoleOptions().setName("Actual revenue").setExact(true));
        confirm = confirmation.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("OK").setExact(true));
    }

    @Override
    public void expectLoaded() {
        var readiness = new LocatorAssertions.IsVisibleOptions().setTimeout(FORM_READY_TIMEOUT_MS);
        assertThat(formHeader).isVisible(readiness);
        assertThat(saved).isVisible(readiness);
        assertThat(headerEditor).isVisible(readiness);
        assertThat(headerEditor).isEnabled(new LocatorAssertions.IsEnabledOptions().setTimeout(FORM_READY_TIMEOUT_MS));
    }

    public Locator account(String company) {
        return form.getByRole(AriaRole.LINK, new Locator.GetByRoleOptions().setName(company).setExact(true));
    }

    public Locator contact(String fullName) {
        return form.getByRole(AriaRole.LIST, new Locator.GetByRoleOptions().setName("Contact").setExact(true))
                .getByRole(AriaRole.LINK, new Locator.GetByRoleOptions().setName(fullName).setExact(true));
    }

    public void updateEstimate(String amount, String displayAmount, LocalDate date) {
        openEstimateEditor();
        fill(revenue, amount, "Estimated revenue");
        revenue.press("Tab");
        assertThat(revenue).hasValue(displayAmount, new LocatorAssertions.HasValueOptions().setTimeout(HEADER_EDIT_TIMEOUT_MS));
        closeEstimateEditor();
        save.press("Enter", new Locator.PressOptions().setTimeout(SAVE_TIMEOUT_MS));
        saved.waitFor(new Locator.WaitForOptions().setTimeout(SAVE_TIMEOUT_MS));

        // The revenue save can mark the form Saved while its refresh is still pending.
        page.reload(new Page.ReloadOptions().setTimeout(RECORD_LOAD_TIMEOUT_MS));
        expectLoaded();
        assertThat(formHeader.getByText(displayAmount, new Locator.GetByTextOptions().setExact(true)))
                .isVisible(new LocatorAssertions.IsVisibleOptions().setTimeout(RECORD_LOAD_TIMEOUT_MS));
        updateEstimatedCloseDate(date);
    }

    public void updateEstimatedCloseDate(LocalDate date) {
        openEstimateEditor();
        click(calendarIcon, "Open the estimated close date calendar");
        calendar.waitFor(new Locator.WaitForOptions().setTimeout(HEADER_EDIT_TIMEOUT_MS));
        String label = date.format(DateTimeFormatter.ofPattern("d, MMMM, uuuu", Locale.US));
        Locator day = calendar.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(label).setExact(true));
        YearMonth currentMonth = YearMonth.now();
        if (YearMonth.from(date).equals(currentMonth.plusMonths(1))) {
            Locator monthPicker = calendar.getByRole(AriaRole.BUTTON,
                    new Locator.GetByRoleOptions().setName(Pattern.compile("^Year picker ")));
            String shownMonth = monthPicker.getAttribute("aria-label");
            String currentMonthLabel = currentMonth.format(DateTimeFormatter.ofPattern("MMMM uuuu", Locale.US));
            if (shownMonth != null && shownMonth.startsWith("Year picker " + currentMonthLabel + ",")) {
                click(nextMonth, "Show next calendar month");
            }
        }
        click(day, "Select the estimated close date");
        assertThat(calendar).isHidden();
        String displayDate = date.format(DateTimeFormatter.ofPattern("M/d/uuuu", Locale.US));
        assertThat(closeDate).hasValue(displayDate, new LocatorAssertions.HasValueOptions().setTimeout(HEADER_EDIT_TIMEOUT_MS));
        // The calendar can display a value before Dynamics accepts it as a form edit.
        form.getByRole(AriaRole.STATUS, new Locator.GetByRoleOptions()
                .setName(Pattern.compile("^Save status - Unsaved")))
                .waitFor(new Locator.WaitForOptions().setTimeout(SAVE_TIMEOUT_MS));
        closeEstimateEditor();

        assertThat(save).hasCount(1);
        save.click(new Locator.ClickOptions().setTimeout(SAVE_TIMEOUT_MS));
        saved.waitFor(new Locator.WaitForOptions().setTimeout(SAVE_TIMEOUT_MS));
        assertThat(formHeader).containsText(displayDate, new LocatorAssertions.ContainsTextOptions().setTimeout(SAVE_TIMEOUT_MS));
    }

    public Locator savedStatus() {
        return saved;
    }

    public void openEstimateEditor() {
        expectLoaded();
        if ("false".equals(headerEditor.getAttribute("aria-expanded"))) {
            waitForHeaderLayout();
            headerEditor.click(new Locator.ClickOptions().setTimeout(HEADER_EDIT_TIMEOUT_MS));
        }
        var expanded = new LocatorAssertions.HasAttributeOptions().setTimeout(HEADER_EDIT_TIMEOUT_MS);
        var visible = new LocatorAssertions.IsVisibleOptions().setTimeout(HEADER_EDIT_TIMEOUT_MS);
        var editable = new LocatorAssertions.IsEditableOptions().setTimeout(HEADER_EDIT_TIMEOUT_MS);
        assertThat(headerEditor).hasAttribute("aria-expanded", "true", expanded);
        assertThat(headerFlyout).isVisible(visible);
        assertThat(revenue).isVisible(visible);
        assertThat(revenue).isEditable(editable);
        assertThat(closeDate).isVisible(visible);
        assertThat(closeDate).isEditable(editable);
        assertThat(calendarIcon).isVisible(visible);
        assertThat(headerEditor).hasAttribute("aria-expanded", "true", expanded);
    }

    private void waitForHeaderLayout() {
        // The optional card can mount after Saved and move the header. Allow an initial
        // quiet window, then restart it whenever the header or summary changes.
        JSHandle state = form.evaluateHandle("root => ({ root })");
        try {
            page.waitForFunction("""
                    state => {
                        const { root } = state;
                        const editor = root.querySelector("[data-id='header_overflowButton']");
                        if (!editor || !root.isConnected) return false;

                        const now = performance.now();
                        state.started ??= now;
                        const bounds = editor.getBoundingClientRect();
                        const header = root.querySelector("[data-id^='outerHeaderContainer_']") ?? root;
                        const summary = header.querySelector("#PeekCardContainer");
                        const generating = header.innerText.includes("Generating summary...");
                        const layout = [bounds.x, bounds.y, bounds.width, bounds.height,
                                        Boolean(summary), summary?.textContent, generating].join("|");
                        if (layout !== state.layout) {
                            state.layout = layout;
                            state.changed = now;
                        }

                        // A stalled optional summary must not hold up a stable form.
                        const summaryPending = generating && now - state.started < 20_000;
                        return !summaryPending && now - state.changed >= 2_500;
                    }
                    """, state, new Page.WaitForFunctionOptions().setTimeout(HEADER_EDIT_TIMEOUT_MS)).dispose();
        } finally {
            state.dispose();
        }
    }

    public void closeEstimateEditor() {
        if (headerFlyout.isVisible()) {
            // The portal can cover the header toggle while its lookup controls are open.
            formHeader.locator("[data-id='header_title']")
                    .click(new Locator.ClickOptions().setTimeout(HEADER_EDIT_TIMEOUT_MS));
        }
        assertThat(headerFlyout).isHidden(new LocatorAssertions.IsHiddenOptions().setTimeout(HEADER_EDIT_TIMEOUT_MS));
        assertThat(headerEditor).hasAttribute("aria-expanded", "false",
                new LocatorAssertions.HasAttributeOptions().setTimeout(HEADER_EDIT_TIMEOUT_MS));
    }

    public Locator estimatedRevenue() {
        return revenue;
    }

    public Locator estimatedCloseDate() {
        return closeDate;
    }

    public void closeAsWon(String amount, String displayAmount) {
        Locator visibleCommands = closeAsWon.or(moreCommands).filter(new Locator.FilterOptions().setVisible(true));
        Locator readyToolbar = opportunityCommands.filter(new Locator.FilterOptions().setHas(visibleCommands));
        readyToolbar.waitFor(new Locator.WaitForOptions().setTimeout(RECORD_LOAD_TIMEOUT_MS));
        Locator directClose = readyToolbar.locator(closeAsWon);
        if (directClose.isVisible()) {
            click(directClose, "Open Close as Won");
        } else {
            click(readyToolbar.locator(moreCommands), "Open opportunity commands");
            click(closeAsWon, "Open Close as Won");
        }
        fill(actualRevenue, amount, "Actual revenue");
        actualRevenue.press("Tab");
        assertThat(actualRevenue).hasValue(displayAmount, new LocatorAssertions.HasValueOptions().setTimeout(SAVE_TIMEOUT_MS));
        click(confirm, "Confirm opportunity as won");
        assertThat(confirmation).isHidden(new LocatorAssertions.IsHiddenOptions().setTimeout(SAVE_TIMEOUT_MS));
    }
}
