
Feature: Login functionality

  Background:
    Given user launches the application

  @smoke @TC001
  Scenario: Successful login with valid credentials
    When user enters username "standard_user"
    And user enters password "secret_sauce"
    And user clicks on login button
    Then user should be redirected to the products page

  @negative @TC002
  Scenario: Login with invalid username
    When user enters username "invalid_user"
    And user enters password "secret_sauce"
    And user clicks on login button
    Then login should display error message "Username and password do not match any user in this service"

  @negative @TC003
  Scenario: Login with invalid password
    When user enters username "standard_user"
    And user enters password "invalid_password"
    And user clicks on login button
    Then login should display error message "Username and password do not match any user in this service"

  @negative @TC004
  Scenario: Login with empty username and password
    When user enters username ""
    And user enters password ""
    And user clicks on login button
    Then login should display error message "Username is required"

  @boundary @TC005
  Scenario: Login with valid username and empty password
    When user enters username "standard_user"
    And user enters password ""
    And user clicks on login button
    Then login should display error message "Password is required"

  @boundary @TC006
  Scenario: Login with empty username and valid password
    When user enters username ""
    And user enters password "secret_sauce"
    And user clicks on login button
    Then login should display error message "Username is required"

  @ui @TC007
  Scenario: Password masking
    When user enters username "standard_user"
    And user enters password "secret_sauce"
    Then password characters should be masked

  @security @TC008
  Scenario: SQL injection protection
    When user enters username "standard_user"
    And user enters password "' OR '1'='1"
    And user clicks on login button
    Then login should display error message "Username and password do not match any user in this service"
    And user should remain on the login page

  @negative
  Scenario: Login with invalid credentials
    When user enters username "invalid_user"
    And user enters password "invalid_password"
    And user clicks on login button
    Then login should display an error message

    @failed
    Scenario: : Login with failed results new
      When user enter the username "failed_usernamed"
      And user enters the password "failed_password"
      And user clicks on login button
      Then user should be redirected to the products page
