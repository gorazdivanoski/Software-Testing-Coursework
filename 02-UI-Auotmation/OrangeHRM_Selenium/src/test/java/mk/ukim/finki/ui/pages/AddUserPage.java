package mk.ukim.finki.ui.pages;

import org.openqa.selenium.*;
import mk.ukim.finki.ui.support.UserData;


public final class AddUserPage extends UiPage {

    private static final By HEADER =
            By.xpath("//h6[normalize-space()='Add User']");

    private static final By USER_ROLE = By.xpath(
            "//label[normalize-space()='User Role']" +
                    "/../following-sibling::div//div[@class='oxd-select-text-input']");

    private static final By EMPLOYEE_NAME =
            By.cssSelector("input[placeholder='Type for hints...']");

    private static final By STATUS = By.xpath(
            "//label[normalize-space()='Status']" +
                    "/../following-sibling::div//div[@class='oxd-select-text-input']");

    private static final By USERNAME = By.xpath(
            "//label[normalize-space()='Username']" +
                    "/../following-sibling::div//input");

    private static final By PASSWORD = By.xpath(
            "//label[normalize-space()='Password']" +
                    "/../following-sibling::div//input");

    private static final By CONFIRM_PASSWORD = By.xpath(
            "//label[normalize-space()='Confirm Password']" +
                    "/../following-sibling::div//input");

    private static final By SAVE_BUTTON =
            By.xpath("//button[normalize-space()='Save']");

    private static final By CANCEL_BUTTON =
            By.xpath("//button[normalize-space()='Cancel']");

    public AddUserPage(WebDriver driver) {
        super(driver);
        visible(HEADER);
    }

    public String heading() {
        return visible(HEADER).getText();
    }

    private void selectOption(By dropdown, String value) {
        click(dropdown);

        click(By.xpath("//div[@role='option']" +
                "//span[normalize-space()='" + value + "']"));
    }

    public void selectUserRole(String role) {
        selectOption(USER_ROLE, role);
    }

    public void selectStatus(String status) {
        selectOption(STATUS, status);
    }

    public void enterEmployeeName(String name) {
        type(EMPLOYEE_NAME, name);
    }

    public void enterUsername(String username) {
        type(USERNAME, username);
    }

    public void enterPassword(String password) {
        type(PASSWORD, password);
    }

    public void enterConfirmPassword(String password) {
        type(CONFIRM_PASSWORD, password);
    }

    public void clickSave() {
        click(SAVE_BUTTON);
    }

    public UsersPage cancel() {
        click(CANCEL_BUTTON);
        return new UsersPage(driver);
    }


    public String validationMessage(String field) {

        By error = By.xpath(
                "//label[normalize-space()='" + field + "']" +
                        "/ancestor::div[contains(concat(' ', normalize-space(@class), ' '), ' oxd-input-group ')][1]" +
                        "//span[contains(@class,'oxd-input-field-error-message')]"
        );

        return visible(error).getText();
    }


    public void selectEmployee(String searchTerm) {

        enterEmployeeName(searchTerm);

        By suggestion = By.xpath(
                "(//div[@role='option']/span" +
                        "[normalize-space() != ''" +
                        " and not(contains(.,'Searching'))" +
                        " and not(contains(.,'No Records Found'))])[1]"
        );

        click(suggestion);
    }

    public void fillForm(UserData user) {

        selectUserRole(user.role());
        selectEmployee("a");
        selectStatus(user.status());
        enterUsername(user.username());
        enterPassword(user.password());
        enterConfirmPassword(user.password());
    }

    public UsersPage save() {

        clickSave();

        return new UsersPage(driver);
    }

    public String employeeNameValue() {
        return visible(EMPLOYEE_NAME).getDomProperty("value");
    }




}
