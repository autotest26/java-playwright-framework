package com.automation.application.components;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

public final class NavigationMenu {
    private final Locator navigation;

    public NavigationMenu(Page page) {
        navigation = page.getByRole(AriaRole.NAVIGATION,
                new Page.GetByRoleOptions().setName("Navigate Dynamics 365").setExact(true));
    }

    public Locator leads() {
        return navigation.getByRole(AriaRole.TREEITEM, new Locator.GetByRoleOptions().setName("Leads").setExact(true));
    }

    public Locator opportunities() {
        return navigation.getByRole(AriaRole.TREEITEM,
                new Locator.GetByRoleOptions().setName("Opportunities").setExact(true));
    }
}
