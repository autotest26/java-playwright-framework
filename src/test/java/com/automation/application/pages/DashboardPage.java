package com.automation.application.pages;

import com.automation.application.components.NavigationMenu;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

public final class DashboardPage extends BasePage {
    private final NavigationMenu navigation;
    private final Locator dashboard;

    public DashboardPage(Page page) {
        super(page);
        navigation = new NavigationMenu(page);
        dashboard = page.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setName("Sales dashboard").setExact(true));
    }

    @Override
    public void expectLoaded() {
        dashboard.waitFor(new Locator.WaitForOptions().setTimeout(RECORD_LOAD_TIMEOUT_MS));
        navigation.leads().waitFor(new Locator.WaitForOptions().setTimeout(RECORD_LOAD_TIMEOUT_MS));
    }

    public void openLeads() {
        click(navigation.leads(), "Open Leads");
    }
}
