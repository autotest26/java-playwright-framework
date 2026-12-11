Feature: Lead to opportunity management

  As a sales user
  I want to qualify a lead and manage its opportunity
  So that a successful sales transaction can be recorded

  Scenario: Convert a new lead into a won opportunity

    Given the sales user is logged into Dynamics 365

    When the user creates and saves a new lead
    Then the saved lead should contain the correct details

    When the user qualifies the lead
    Then the corresponding opportunity should be created and displayed
    And the newly created account and contact should be correctly linked

    When the user updates the opportunity's estimated revenue and close date
    Then the opportunity should be displayed in My Open Opportunities
    And its topic, account, estimated revenue and close date should be correct

    When the user closes the opportunity as won and confirms the closure
    Then the opportunity status should be Won
