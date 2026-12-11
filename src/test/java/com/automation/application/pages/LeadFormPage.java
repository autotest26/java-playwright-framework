package com.automation.application.pages;

import com.automation.application.models.LeadData;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.assertions.LocatorAssertions;
import com.microsoft.playwright.options.WaitForSelectorState;

import java.util.regex.Pattern;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.qameta.allure.Allure.step;

public final class LeadFormPage extends BasePage {
    private final Locator quickCreate;
    private final Locator summary;
    private final Locator saveAndClose;
    private final Locator discardSuggestions;
    private final Locator saveNotice;
    private final Locator leadCommands;
    private final Locator moreCommands;
    private final Locator qualifyMenuItem;

    public LeadFormPage(Page page) {
        super(page);
        quickCreate = page.getByRole(AriaRole.DIALOG,
                new Page.GetByRoleOptions().setName("Quick Create: Lead").setExact(true).setIncludeHidden(true));
        summary = page.getByRole(AriaRole.TABPANEL, new Page.GetByRoleOptions().setName("Summary").setExact(true));
        saveAndClose = quickCreate.getByRole(AriaRole.BUTTON,
                new Locator.GetByRoleOptions().setName("Save and Close").setExact(true));
        discardSuggestions = page.getByRole(AriaRole.DIALOG,
                new Page.GetByRoleOptions().setName("Discard suggestions?").setExact(true));
        saveNotice = page.getByRole(AriaRole.ALERT).filter(new Locator.FilterOptions()
                .setHasText(Pattern.compile("^New Success notification:\\s+Your changes were saved\\.\\s*$")));
        leadCommands = page.getByRole(AriaRole.MENUBAR)
                .and(page.locator("[data-lp-id='commandbar-Form:lead']"));
        moreCommands = page.getByRole(AriaRole.MENUITEM,
                new Page.GetByRoleOptions().setName("More commands for Lead").setExact(true));
        // The business process stage is also labeled Qualify.
        qualifyMenuItem = page.getByRole(AriaRole.MENUITEM,
                new Page.GetByRoleOptions().setName(Pattern.compile("^Qualify Create a new opportunity\\b")));
    }

    @Override
    public void expectLoaded() {
        var ready = new LocatorAssertions.IsVisibleOptions().setTimeout(RECORD_LOAD_TIMEOUT_MS);
        assertThat(summary).isVisible(ready);
        assertThat(savedField("Topic")).isVisible(ready);
    }

    public void createAndSave(LeadData data) {
        page.addLocatorHandler(discardSuggestions, dialog -> click(dialog.getByRole(AriaRole.BUTTON,
                new Locator.GetByRoleOptions().setName("Continue anyway").setExact(true)),
                "Continue without AI suggestions"));
        try {
            quickCreate.waitFor(new Locator.WaitForOptions().setTimeout(RECORD_LOAD_TIMEOUT_MS));
            step("6. Enter Topic", () -> fill(field(quickCreate, "Topic"), data.topic(), "Lead topic"));
            step("7. Enter First Name and Last Name", () -> {
                fill(field(quickCreate, "First Name"), data.firstName(), "First name");
                fill(field(quickCreate, "Last Name"), data.lastName(), "Last name");
            });
            step("8. Enter Company Name",
                    () -> fill(field(quickCreate, "Company Name"), data.companyName(), "Company"));
            step("9. Enter Email", () -> fill(field(quickCreate, "Email"), data.email(), "Lead email"));
            step("10. Enter Phone", () -> fill(field(quickCreate, "Mobile Phone"), data.phone(), "Lead mobile phone"));
            step("11. Select Save and Close", () -> {
                assertThat(saveAndClose).isEnabled(new LocatorAssertions.IsEnabledOptions().setTimeout(SAVE_TIMEOUT_MS));
                saveAndClose.press("Enter", new Locator.PressOptions().setTimeout(SAVE_TIMEOUT_MS));
                quickCreate.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.HIDDEN).setTimeout(SAVE_TIMEOUT_MS));
                Locator savedTopic = page.getByRole(AriaRole.TREEGRID,
                        new Page.GetByRoleOptions().setName("My Open Leads").setExact(true))
                        .getByRole(AriaRole.GRIDCELL, new Locator.GetByRoleOptions().setName(data.topic()).setExact(true));
                Locator completion = savedTopic.or(saveNotice).filter(new Locator.FilterOptions().setVisible(true));
                page.locator("body").filter(new Locator.FilterOptions().setHas(completion))
                        .waitFor(new Locator.WaitForOptions().setTimeout(SAVE_TIMEOUT_MS));
            });
        } finally {
            page.removeLocatorHandler(discardSuggestions);
        }
    }

    public Locator savedField(String name) {
        return field(summary, name);
    }

    public void qualify() {
        Locator visibleCommands = qualifyMenuItem.or(moreCommands)
                .filter(new Locator.FilterOptions().setVisible(true));
        leadCommands.filter(new Locator.FilterOptions().setHas(visibleCommands))
                .waitFor(new Locator.WaitForOptions().setTimeout(RECORD_LOAD_TIMEOUT_MS));
        Locator directQualify = leadCommands.locator(qualifyMenuItem);
        if (directQualify.isVisible()) {
            click(directQualify, "Qualify the lead");
        } else {
            click(leadCommands.locator(moreCommands), "Open lead commands");
            click(qualifyMenuItem, "Qualify the lead");
        }
    }

    private Locator field(Locator scope, String name) {
        return scope.getByRole(AriaRole.TEXTBOX, new Locator.GetByRoleOptions().setName(name).setExact(true));
    }
}
