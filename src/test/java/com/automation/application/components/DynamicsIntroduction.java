package com.automation.application.components;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

import java.util.regex.Pattern;

public final class DynamicsIntroduction {
    private DynamicsIntroduction() {
    }

    public static void install(Page page) {
        Locator confirmationText = page.getByRole(AriaRole.ALERT)
                .filter(new Locator.FilterOptions().setHas(page.getByText("Hide tours?",
                        new Page.GetByTextOptions().setExact(true))));
        Locator confirmHideTours = page.getByRole(AriaRole.NOTE)
                .filter(new Locator.FilterOptions().setHas(confirmationText))
                .getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Yes").setExact(true));
        page.addLocatorHandler(confirmHideTours, Locator::click);

        Pattern tourTitle = Pattern.compile(
                "^(?:Welcome\\b.*|Start your day with an overview of everything|"
                        + "Focus more on your records and activities|Switch back to your previous view|Review AI Suggestions)$");
        Locator dialogs = page.getByRole(AriaRole.DIALOG);
        Locator tourHeadings = page.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setName(tourTitle));
        Locator formAssistIntro = page.getByText("This new toolbar is your place to manage AI suggestions from:",
                new Page.GetByTextOptions().setExact(true));
        Locator tours = page.getByRole(AriaRole.DIALOG, new Page.GetByRoleOptions().setName(tourTitle))
                .or(dialogs.filter(new Locator.FilterOptions().setHas(tourHeadings.or(formAssistIntro))));
        Locator dismissTour = tours.getByRole(AriaRole.BUTTON,
                new Locator.GetByRoleOptions().setName(Pattern.compile("^(?:Close|Dismiss)$", Pattern.CASE_INSENSITIVE)));
        page.addLocatorHandler(dismissTour, Locator::click);
        Locator hideTours = page.getByRole(AriaRole.NOTE).getByRole(AriaRole.BUTTON,
                new Locator.GetByRoleOptions().setName("Hide tours").setExact(true));
        page.addLocatorHandler(hideTours, Locator::click);
    }
}
