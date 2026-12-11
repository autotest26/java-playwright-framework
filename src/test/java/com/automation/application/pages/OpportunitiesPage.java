package com.automation.application.pages;

import com.automation.application.components.NavigationMenu;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.assertions.LocatorAssertions;

import java.util.regex.Pattern;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

public final class OpportunitiesPage extends BasePage {
    private final NavigationMenu navigation;
    private final Locator grid;
    private final Locator viewSelector;
    private final Locator search;
    private final Locator closePane;

    public OpportunitiesPage(Page page) {
        super(page);
        navigation = new NavigationMenu(page);
        grid = page.getByRole(AriaRole.TREEGRID);
        viewSelector = page.getByRole(AriaRole.BUTTON).and(page.locator("[data-id^='ViewSelector_']"));
        search = page.getByRole(AriaRole.SEARCHBOX, new Page.GetByRoleOptions().setName(Pattern.compile(
                "^(Opportunity Filter by keyword|Apply begins with filter on these columns:.*)$")));
        closePane = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Close all").setExact(true));
    }

    @Override
    public void expectLoaded() {
        assertThat(grid).isVisible(new LocatorAssertions.IsVisibleOptions().setTimeout(RECORD_LOAD_TIMEOUT_MS));
        assertThat(search).isVisible(new LocatorAssertions.IsVisibleOptions().setTimeout(RECORD_LOAD_TIMEOUT_MS));
    }

    public void openMyOpenOpportunities() {
        click(navigation.opportunities(), "Open Opportunities");
        selectView("My Open Opportunities");
    }

    public void openWonOpportunities() {
        if (closePane.isVisible()) {
            click(closePane, "Close the opportunity pane");
        }
        selectView("Won Opportunities");
    }

    private void selectView(String view) {
        Locator currentView = viewSelector.and(page.getByRole(AriaRole.BUTTON,
                new Page.GetByRoleOptions().setName(view).setExact(true)).or(page.getByRole(AriaRole.BUTTON,
                new Page.GetByRoleOptions().setName(view + "*").setExact(true))));
        assertThat(viewSelector).isVisible(new LocatorAssertions.IsVisibleOptions().setTimeout(RECORD_LOAD_TIMEOUT_MS));
        if (!currentView.isVisible()) {
            click(viewSelector, "Open opportunity view selector");
            Locator views = page.getByRole(AriaRole.MENU, new Page.GetByRoleOptions().setName("Views").setExact(true));
            Locator viewOption = views.getByRole(AriaRole.MENUITEMRADIO).filter(new Locator.FilterOptions()
                    .setHas(page.getByText(view, new Page.GetByTextOptions().setExact(true))));
            click(viewOption, "Select " + view);
        }
        assertThat(currentView).isVisible(new LocatorAssertions.IsVisibleOptions().setTimeout(RECORD_LOAD_TIMEOUT_MS));
        expectLoaded();
    }

    public void searchByTopic(String topic) {
        fill(search, topic, "Filter opportunities by topic");
        search.press("Enter");
    }

    public Locator opportunityRow(String topic) {
        Locator topicCell = page.getByRole(AriaRole.GRIDCELL,
                new Page.GetByRoleOptions().setName(topic).setExact(true));
        return grid.getByRole(AriaRole.ROW).filter(new Locator.FilterOptions().setHas(topicCell));
    }

    public Locator cellInColumn(Locator row, String column) {
        Locator header = grid.getByRole(AriaRole.COLUMNHEADER,
                new Locator.GetByRoleOptions().setName(column).setExact(true));
        String columnIndex = header.getAttribute("aria-colindex");
        if (columnIndex == null || !columnIndex.matches("[1-9][0-9]*")) {
            throw new IllegalStateException("The opportunity grid does not expose an ARIA index for " + column);
        }
        return row.getByRole(AriaRole.GRIDCELL).and(row.locator("[aria-colindex='" + columnIndex + "']"));
    }

    public void openOpportunity(String topic) {
        click(opportunityRow(topic).getByRole(AriaRole.LINK,
                new Locator.GetByRoleOptions().setName(topic).setExact(true)), "Open the matching opportunity");
    }
}
