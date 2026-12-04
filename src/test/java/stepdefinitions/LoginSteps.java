package stepdefinitions;

import base.DriverFactory;
import io.cucumber.java.PendingException;
import io.cucumber.java.en.And;
import org.openqa.selenium.By;
import pages.LoginPage;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.When;
import io.cucumber.java.en.Then;

import org.junit.jupiter.api.Assertions;
import org.openqa.selenium.WebDriver;

public class LoginSteps{

    private static final String BASE_URL = "https://www.saucedemo.com/";

    WebDriver driver;
    LoginPage loginPage;

    @Given("user launches the application")
    public void launchApplication() {
        driver = DriverFactory.getDriver();
        driver.get(BASE_URL);
        loginPage = new LoginPage(driver);
    }

    @When("user enters username {string}")
    public void enterUsername(String username) {
        loginPage.enterUsername(username);
    }

    @When("user enters password {string}")
    public void enterPassword(String password) {
        loginPage.enterPassword(password);
    }

    @When("user clicks on login button")
    public void clickLogin() {
        loginPage.clickLogin();
    }

    @Then("user should be redirected to the products page")
    public void verifySuccessfulLogin() {
        Assertions.assertEquals("Products", loginPage.getPageTitle());
        Assertions.assertTrue(driver.getCurrentUrl().contains("inventory.html"),
                "Expected inventory page URL but was: " + driver.getCurrentUrl());
    }

    // Kept from the original file (generic check)
    @Then("login should display an error message")
    public void verifyErrorMessage() {
        String error = loginPage.getErrorMessage();
        Assertions.assertTrue(error.contains("Username and password do not match"), //Username and password do not match
                "Unexpected error message: " + error);
    }

    // New: checks the exact expected message per test case
    @Then("login should display error message {string}")
    public void verifyErrorMessage(String expected) {
        String actual = loginPage.getErrorMessage();
        Assertions.assertTrue(actual.contains(expected),
                "Expected error to contain '" + expected + "' but was '" + actual + "'");
    }

    @Then("password characters should be masked")
    public void verifyPasswordMasked() {
        Assertions.assertEquals("password", loginPage.getPasswordFieldType(),
                "Password field should be of type 'password'");
    }

    @Then("user should remain on the login page")
    public void verifyStillOnLoginPage() {
        Assertions.assertEquals(BASE_URL, driver.getCurrentUrl());
        Assertions.assertTrue(loginPage.isLoginButtonDisplayed());
    }

    @When("user enter the username {string}")
    public void userEnterTheUsername(String failed_usernamed) {

        driver.findElement(By.id("username")).sendKeys("failed_usernamed");
        Assertions.assertNotEquals("failed_usernamed", failed_usernamed,"Not eqals");
    }

    @And("user enters the password {string}")
    public void userEntersThePassword(String failed_password) {
        driver.findElement(By.id("password")).sendKeys("failed_usernamed");
        Assertions.assertNotEquals("failed_password", failed_password,"Not eqals");



    }
}
