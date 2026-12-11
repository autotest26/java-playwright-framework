# Java Playwright UI Framework

This Maven project uses Playwright Java and JUnit 5 to test the Dynamics 365 Sales lead-to-opportunity workflow. It also includes framework regression tests and Allure reporting. The Gherkin feature describes the business scenario. JUnit executes the corresponding Java test.

## Set up the project

1. Clone this repository from GitHub. Open the folder containing `pom.xml` in your IDE and import it as an existing Maven project. Select JDK 21 for the project and Maven runner.
2. Install JDK 21 and Apache Maven 3.9 or later. Set `JAVA_HOME` to the JDK and add Maven's `bin` folder to your PATH. Reopen your terminal after changing these settings. [JDK 21 downloads](https://adoptium.net/temurin/releases/?version=21) · [Maven installation](https://maven.apache.org/install.html)
3. Open PowerShell on Windows. Use the project root, the folder containing `pom.xml`, as the working directory. Verify the tools:

   ```text
   java -version
   mvn -v
   ```

   Check that both commands report Java 21. The first build and report generation need access to the configured Maven repositories and download services.

4. If the Playwright-managed Chromium binary is missing, install the version selected by `pom.xml`. Run this command on one line in PowerShell. [Playwright browser installation](https://playwright.dev/java/docs/browsers)

   ```text
   mvn org.codehaus.mojo:exec-maven-plugin:3.5.0:java "-Dexec.classpathScope=test" "-Dexec.mainClass=com.microsoft.playwright.CLI" "-Dexec.args=install chromium"
   ```

**Verified platform:** The Dynamics scenario, framework regression tests, and Allure report generation passed on Windows using headed Chromium for the Dynamics scenario.

## Run the framework regression

You can run these 25 tests before setting up Dynamics. This configured copy includes the original trial URL. Use a graphical desktop session with the supplied `headless=false` setting.

```text
mvn clean test "-Dtest=BasePageTest,BrowserManagementTest,ConfigTest,ConfigValidationTest,EvidenceTest" "-DrunDynamics=false" "-Denv=sit"
```

Expect 25 tests with zero failures, errors or skips. This command selects only the framework tests. `mvn clean test` also discovers the opt-in Dynamics test, which is skipped by default. Generate and archive the regression report before the next clean build.

## Set up your Dynamics 365 Sales trial

1. Follow Microsoft's trial sign-up instructions using your own account. Launch the **Sales trial** app and confirm that its Sales dashboard and the **Leads** and **Opportunities** areas are available. Use a trial or test tenant. The scenario leaves its fictional records there for review. [Dynamics 365 Sales trial setup](https://learn.microsoft.com/en-us/dynamics365/sales/sign-up-for-sales-trial)
2. Use an account with access to the Sales app and permission to create and qualify leads, create linked customer records, update opportunities and close them as won. Confirm that qualification automatically creates the account, contact and opportunity and opens the opportunity without an additional selection dialog. An administrator can review the lead qualification settings if your trial behaves differently. [Lead qualification settings](https://learn.microsoft.com/en-us/dynamics365/sales/define-lead-qualification-experience)
3. Set the test user's display language and format to English (United States) and its currency to US Dollar. The test expects English labels, a date displayed as `M/d/yyyy`, and amounts displayed as `$10,000.00`. [Dynamics personal settings](https://learn.microsoft.com/en-us/power-apps/user/set-personal-options)
4. The original trial URL is already configured. If using a different trial, copy the signed-in Sales application's HTTPS launch link and paste it after `baseUrl=` in `src/test/resources/environments/sit.properties`. Use the link for your own app, including its `appid` if present. Use the app link without a specific record or view and leave out sign-in or session parameters. Keep your tenant link local. Keep `browser=chromium` and `headless=false` for manual MFA. Video defaults to `video=false`. Set `video=true` in `sit.properties` to record the complete browser session, including sign-in and MFA. [Model-driven app links](https://learn.microsoft.com/en-us/power-apps/maker/model-driven-apps/run-model-driven-app)
5. Open the included `src/test/resources/environments/credentials.properties` and fill in both blank entries with your own authorised Dynamics 365 Sales test account.

   ```properties
   username=
   password=
   ```

   Only commit the blank template. Keep completed credential values out of GitHub and submission archives. Use Java properties syntax without surrounding quotes. Escape literal backslashes as `\\` and encode non-ASCII characters using Java `\uXXXX` escapes.

6. Run the command below with `headless=false`. If Microsoft prompts for verification in Chromium, complete MFA using your own enrolled Microsoft Authenticator app or another verification method offered for your account. The test continues once the Sales dashboard loads. Use the Sales app URL for the test account you configured in step 4.

Reviewers can also open the supplied single-file Allure report to inspect the completed run without signing in.

## Run the Dynamics scenario

Run these commands from the project root in PowerShell:

```text
mvn clean test "-Dtest=LeadToOpportunityTest" "-DrunDynamics=true" "-Denv=sit"
mvn allure:report
```

The test waits for the opportunity header layout to settle before opening its editor. An AI Summary is optional.

Each execution uses fresh fictional lead and customer data. It verifies the six saved lead fields, qualifies the lead, checks the linked account and contact, sets estimated and actual revenue to $10,000, sets the estimated close date to today plus 10 days, and verifies the explicit **Won** status on the matching opportunity row. After authentication, leave the browser to the test.

For independent acceptance, first complete setup and pass the 25 framework tests. Then run the Dynamics scenario three consecutive times on the same Java sources. Each run should pass all 20 workflow steps and verify **Won**. Preserve each run separately. If a run fails, inspect the screenshot, trace and Surefire result before continuing or changing the implementation.

## View reports and preserve results

Run `mvn allure:report` after any test attempt with results, including a failed test. The self-contained report is in `target/allure-report/index.html`. Open that file directly in Edge, Chrome, or the VS Code browser. You can also run `mvn allure:serve` from the project root for a served preview. Press Ctrl+C in its terminal before the next Maven clean. Maven provisions the pinned Allure runtime. [Allure Maven reporting](https://allurereport.org/docs/integrations-maven/)

| Location | Contents |
| --- | --- |
| `target/surefire-reports/` | JUnit counts, failure details and captured test output. |
| `target/allure-results/` | Individual test result files and attachments. |
| `target/allure-report/index.html` | Self-contained HTML report. |
| `target/evidence/screenshots/` | Failure screenshots when `screenshotOnFailure=true`. |
| `target/evidence/traces/` | Failure trace ZIP files when `traceOnFailure=true`. |
| `target/evidence/videos/` | Finalised recordings when `video=true`, also attached to the test result in Allure. |

To open a trace locally, replace `TRACE_FILENAME.zip` with the file from the traces directory and run this on one line:

```text
mvn org.codehaus.mojo:exec-maven-plugin:3.5.0:java "-Dexec.classpathScope=test" "-Dexec.mainClass=com.microsoft.playwright.CLI" "-Dexec.args=show-trace target/evidence/traces/TRACE_FILENAME.zip"
```

The trace viewer shows action timing, locators, screenshots and page snapshots. Dynamics screenshot and trace collection starts once sign-in has completed and the dashboard is ready. Passed or aborted tests discard their traces. With video enabled, recording starts when the browser opens and can contain sensitive sign-in and MFA screens. Treat all test results and attachments as private. [Playwright Trace Viewer](https://playwright.dev/java/docs/trace-viewer)

**Before any subsequent Maven clean**, use File Explorer to create a separate private folder outside the project for that run. Name it with the date and time or run number. Copy the available `surefire-reports`, `allure-results`, `allure-report` and `evidence` folders from `target/`. Keep runs separate so Allure does not group distinct executions as retries. Keep the archived folders out of Git and delivery ZIPs. [Allure history and retries](https://allurereport.org/docs/history-and-retries/)

In Allure, open **Suites → LeadToOpportunityTest → Convert a new lead into a won opportunity**. The case lists numbered steps 3–20 with individual outcomes and durations. Open steps 12, 15, 18 and 20 for text attachments containing the verified synthetic lead fields, record links, opportunity grid values and final Won status. The sign-in step uses a fixed label and does not attach credentials. Numbered steps appear in reports generated from runs using this version of the test.

## Configuration and project layout

SIT is the default. Add another environment by copying `sit.properties` in `src/test/resources/environments/` and selecting the new name with `"-Denv=name"`. Start the name with a lowercase letter. The remaining characters can be lowercase letters, digits, hyphens or underscores. Keep all seven properties. The timeout is a positive integer in milliseconds. Chromium is the supported browser.

The configured base URL applies to each browser context and supports relative navigation. Application tests call `config().requireBaseUrl()` in the subclass's `@BeforeAll`, after configuration and class browser startup and before per-test contexts are created.

| Location | Responsibility |
| --- | --- |
| `src/test/java/com/automation/core` | Configuration, browser lifecycle, setup and failure evidence. Configuration validation tests live alongside the loader. |
| `src/test/java/com/automation/application` | Shared page actions and Dynamics page objects. |
| `src/test/java/com/automation/tests/ui` | Dynamics end-to-end scenario and business assertions. |
| `src/test/java/com/automation/frameworktests` | Framework regression tests. |
| `src/test/resources` | Environment properties, Gherkin feature, and JUnit, Logback and Allure settings. |

Each test class owns one Playwright instance and browser. Every test gets a fresh context and page. JUnit closes the context after each test and closes the browser and Playwright after the class. The default allows up to two concurrent test classes on separate owners. Methods and callbacks within each class run on its owning thread. Nested framework verification sessions use their own workers.

Action logs record descriptions without field values, credentials or URLs. Allure attachments are enabled by the evidence settings. Controlled failure fixtures stay out of the main report.
