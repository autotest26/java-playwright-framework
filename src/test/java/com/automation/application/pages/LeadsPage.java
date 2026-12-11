package com.automation.application.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

import java.util.regex.Pattern;

public final class LeadsPage extends BasePage {
    private final Locator grid;
    private final Locator gridSwitch;
    private final Locator leadCommands;
    private final Locator newLead;
    private final Locator moreCommands;
    private final Locator search;

    public LeadsPage(Page page) {
        super(page);
        grid = page.getByRole(AriaRole.TREEGRID, new Page.GetByRoleOptions().setName("My Open Leads").setExact(true));
        gridSwitch = page.getByRole(AriaRole.MENUITEM,
                new Page.GetByRoleOptions().setName("Read Only Grid").setExact(true));
        newLead = page.getByRole(AriaRole.MENUITEM,
                new Page.GetByRoleOptions().setName("New Create a new Lead record.").setExact(true));
        leadCommands = page.getByRole(AriaRole.MENUBAR,
                new Page.GetByRoleOptions().setName("Lead Commands").setExact(true));
        moreCommands = page.getByRole(AriaRole.MENUITEM,
                new Page.GetByRoleOptions().setName("More commands for Lead").setExact(true));
        search = page.getByRole(AriaRole.SEARCHBOX, new Page.GetByRoleOptions().setName(Pattern.compile(
                "^(Lead Filter by keyword|Apply begins with filter on these columns:.*)$")));
    }

    @Override
    public void expectLoaded() {
        grid.waitFor(new Locator.WaitForOptions().setTimeout(RECORD_LOAD_TIMEOUT_MS));
    }

    public void useReadOnlyGrid() {
        Locator view = grid.or(gridSwitch).filter(new Locator.FilterOptions().setVisible(true));
        page.getByRole(AriaRole.MAIN).filter(new Locator.FilterOptions().setHas(view)).waitFor(new Locator.WaitForOptions().setTimeout(RECORD_LOAD_TIMEOUT_MS));
        if (!grid.isVisible()) {
            click(gridSwitch, "Switch Leads to Read Only Grid");
        }
        expectLoaded();
    }

    public void openNewLead() {
        Locator commands = newLead.or(moreCommands).filter(new Locator.FilterOptions().setVisible(true));
        leadCommands.filter(new Locator.FilterOptions().setHas(commands)).waitFor(new Locator.WaitForOptions().setTimeout(RECORD_LOAD_TIMEOUT_MS));
        Locator directNewLead = leadCommands.locator(newLead);
        if (directNewLead.isVisible()) {
            click(directNewLead, "Open New Lead");
        } else {
            click(leadCommands.locator(moreCommands), "Open Leads grid commands");
            click(newLead, "Open New Lead");
        }
    }

    public void reopenLead(String topic) {
        Locator savedTopic = grid.getByRole(AriaRole.GRIDCELL,
                new Locator.GetByRoleOptions().setName(topic).setExact(true));
        if (!savedTopic.isVisible()) {
            fill(search, topic, "Filter Leads by topic");
            search.press("Enter");
        }
        savedTopic.dblclick(new Locator.DblclickOptions().setTimeout(RECORD_LOAD_TIMEOUT_MS));
    }
}
