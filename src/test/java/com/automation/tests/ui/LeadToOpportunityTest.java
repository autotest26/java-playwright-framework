package com.automation.tests.ui;

import com.automation.application.components.DynamicsIntroduction;
import com.automation.application.models.LeadData;
import com.automation.application.pages.DashboardPage;
import com.automation.application.pages.LeadFormPage;
import com.automation.application.pages.LeadsPage;
import com.automation.application.pages.LoginPage;
import com.automation.application.pages.OpportunitiesPage;
import com.automation.application.pages.OpportunityFormPage;
import com.automation.core.setup.BaseTest;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.assertions.LocatorAssertions;
import io.qameta.allure.Allure;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Properties;
import java.util.UUID;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.qameta.allure.Allure.step;

@EnabledIfSystemProperty(named = "runDynamics", matches = "true")
class LeadToOpportunityTest extends BaseTest {
    private static final double RECORD_ASSERTION_TIMEOUT_MS = 60_000;
    private URI applicationUrl;
    @Override
    protected boolean startFailureEvidenceImmediately() {
        return false;
    }

    @BeforeAll
    void verifyEnvironment() {
        if (config().headless()) {
            throw new IllegalStateException("The Dynamics test requires headed Chromium for manual MFA.");
        }
        applicationUrl = config().requireBaseUrl();
    }

    @Test
    @DisplayName("Convert a new lead into a won opportunity")
    void convertsNewLeadIntoWonOpportunity() {
        var credentials = credentials();
        Allure.label("gherkinScenario", "Convert a new lead into a won opportunity");

        DynamicsIntroduction.install(page());
        var dashboard = new DashboardPage(page());
        step("3. Sign in with the trial account", () -> new LoginPage(page()).signIn(applicationUrl,
                credentials.getProperty("username"), credentials.getProperty("password"), dashboard));
        startEvidenceAfterAuthentication();

        String id = UUID.randomUUID().toString().substring(0, 8);
        var lead = new LeadData("Discovery " + id, "Avery", "Test-" + id,
                "Example " + id, "qa-" + id + "@example.com", "+1 202 555 0147");
        int revenue = 10_000;
        LocalDate closeDate = LocalDate.now().plusDays(10);
        String displayDate = closeDate.format(DateTimeFormatter.ofPattern("M/d/uuuu", Locale.US));
        String displayRevenue = NumberFormat.getCurrencyInstance(Locale.US).format(revenue);

        step("4. Open Leads from the navigation", dashboard::openLeads);
        var leads = new LeadsPage(page());
        step("5. Open New Lead", () -> {
            leads.useReadOnlyGrid();
            leads.openNewLead();
        });
        var leadForm = new LeadFormPage(page());
        leadForm.createAndSave(lead);

        var savedValue = new LocatorAssertions.HasValueOptions().setTimeout(RECORD_ASSERTION_TIMEOUT_MS);
        var recordVisible = new LocatorAssertions.IsVisibleOptions().setTimeout(RECORD_ASSERTION_TIMEOUT_MS);
        var resultCount = new LocatorAssertions.HasCountOptions().setTimeout(RECORD_ASSERTION_TIMEOUT_MS);
        var persistedText = new LocatorAssertions.ContainsTextOptions().setTimeout(RECORD_ASSERTION_TIMEOUT_MS);
        step("12. Reopen the saved Lead and verify its details", () -> {
            leads.reopenLead(lead.topic());
            leadForm.expectLoaded();
            assertThat(leadForm.savedField("Topic")).hasValue(lead.topic(), savedValue);
            assertThat(leadForm.savedField("First Name")).hasValue(lead.firstName(), savedValue);
            assertThat(leadForm.savedField("Last Name")).hasValue(lead.lastName(), savedValue);
            assertThat(leadForm.savedField("Company")).hasValue(lead.companyName(), savedValue);
            assertThat(leadForm.savedField("Email")).hasValue(lead.email(), savedValue);
            assertThat(leadForm.savedField("Mobile Phone")).hasValue(lead.phone(), savedValue);
            Allure.addAttachment("Verified Lead fields", """
                    Topic: %s
                    First name: %s
                    Last name: %s
                    Company: %s
                    Email: %s
                    Phone: %s
                    """.formatted(lead.topic(), lead.firstName(), lead.lastName(), lead.companyName(),
                    lead.email(), lead.phone()));
        });

        step("13. Qualify the reopened Lead", leadForm::qualify);
        var opportunity = new OpportunityFormPage(page(), lead.topic());
        step("14. Verify the created Opportunity form opens", opportunity::expectLoaded);
        step("15. Verify the linked Account and Contact names", () -> {
            String contactName = lead.firstName() + " " + lead.lastName();
            assertThat(opportunity.account(lead.companyName())).isVisible(recordVisible);
            assertThat(opportunity.contact(contactName)).isVisible(recordVisible);
            Allure.addAttachment("Verified record links", """
                    Account: %s
                    Contact: %s
                    """.formatted(lead.companyName(), contactName));
        });
        step("16. Set estimated revenue and calendar date, save, and verify the values", () -> {
            opportunity.updateEstimate(String.valueOf(revenue), displayRevenue, closeDate);
            assertThat(opportunity.savedStatus()).isVisible(recordVisible);
            opportunity.openEstimateEditor();
            assertThat(opportunity.estimatedCloseDate()).hasValue(displayDate, savedValue);
            assertThat(opportunity.estimatedRevenue()).hasValue(displayRevenue, savedValue);
            opportunity.closeEstimateEditor();
        });

        var opportunities = new OpportunitiesPage(page());
        step("17. Open My Open Opportunities and search by Topic", () -> {
            opportunities.openMyOpenOpportunities();
            opportunities.searchByTopic(lead.topic());
        });
        step("18. Verify Topic, Account, close date, and revenue in the grid", () -> {
            var openRow = opportunities.opportunityRow(lead.topic());
            assertThat(openRow).hasCount(1, resultCount);
            assertThat(openRow.getByRole(AriaRole.GRIDCELL,
                    new Locator.GetByRoleOptions().setName(lead.topic()).setExact(true))).isVisible(recordVisible);
            assertThat(opportunities.cellInColumn(openRow, "Account").getByRole(AriaRole.LINK,
                    new Locator.GetByRoleOptions().setName(lead.companyName()).setExact(true))).isVisible(recordVisible);
            assertThat(opportunities.cellInColumn(openRow, "Est. close date")).containsText(displayDate, persistedText);
            assertThat(opportunities.cellInColumn(openRow, "Est. revenue")).containsText(displayRevenue, persistedText);
            Allure.addAttachment("Verified open Opportunity row", """
                    Topic: %s
                    Account: %s
                    Est. close date: %s
                    Est. revenue: %s
                    """.formatted(lead.topic(), lead.companyName(), displayDate, displayRevenue));
        });
        step("19. Open the Opportunity, choose Close as Won, and confirm OK", () -> {
            opportunities.openOpportunity(lead.topic());
            opportunity.expectLoaded();
            opportunity.closeAsWon(String.valueOf(revenue), displayRevenue);
        });
        step("20. Verify the Opportunity status is Won", () -> {
            opportunities.openWonOpportunities();
            opportunities.searchByTopic(lead.topic());
            var wonRow = opportunities.opportunityRow(lead.topic());
            assertThat(wonRow).hasCount(1, resultCount);
            assertThat(wonRow.getByRole(AriaRole.GRIDCELL,
                    new Locator.GetByRoleOptions().setName("Won").setExact(true))).isVisible(recordVisible);
            Allure.addAttachment("Verified won Opportunity row", """
                    Topic: %s
                    Status: Won
                    """.formatted(lead.topic()));
        });
    }

    private Properties credentials() {
        var values = new Properties();
        Path path = Path.of("src", "test", "resources", "environments", "credentials.properties");
        try (var input = Files.newInputStream(path)) {
            values.load(input);
        } catch (IOException | IllegalArgumentException failure) {
            throw new IllegalStateException("Create a local environments/credentials.properties file with username and password entries.");
        }
        if (values.getProperty("username", "").isBlank() || values.getProperty("password", "").isBlank()) {
            throw new IllegalStateException("Fill in username and password in the local credentials file before running the Dynamics test.");
        }
        return values;
    }
}
