package mk.ukim.finki.ui.pages;
import org.openqa.selenium.*;

import org.openqa.selenium.support.ui.ExpectedConditions;

public final class UsersPage extends UiPage {

    private static final By HEADER =
            By.xpath("//h5[normalize-space()='System Users']");

    private static final By ADD_BUTTON =
            By.xpath("//button[normalize-space()='Add']");

    private static final By USERNAME = By.xpath(
            "//label[normalize-space()='Username']" +
                    "/../following-sibling::div//input");

    private static final By SEARCH_BUTTON =
            By.xpath("//button[normalize-space()='Search']");

    private static final By RESET_BUTTON =
            By.xpath("//button[normalize-space()='Reset']");

    private static final By NO_RECORDS =
            By.xpath("//span[normalize-space()='No Records Found']");

    //novi
    private static final By USER_ROLE = By.xpath(
            "//label[normalize-space()='User Role']" +
                    "/../following-sibling::div//div[@class='oxd-select-text-input']");

    private static final By STATUS = By.xpath(
            "//label[normalize-space()='Status']" +
                    "/../following-sibling::div//div[@class='oxd-select-text-input']");

    //filter po employee name
    private static final By EMPLOYEE_NAME =
            By.cssSelector("input[placeholder='Type for hints...']");

    private static final By RESULTS_HEADER = By.cssSelector(
            ".orangehrm-horizontal-padding.orangehrm-vertical-padding > span");

    public UsersPage(WebDriver driver) {
        super(driver);
        visible(HEADER);
    }

    public String heading() {
        return visible(HEADER).getText();
    }

    public AddUserPage goToAddUser() {
        click(ADD_BUTTON);
        return new AddUserPage(driver);
    }

    public void searchByUsername(String username) {

        type(USERNAME, username);

        clickAndWaitForResults(SEARCH_BUTTON);
    }

    public void resetFilters() {

        clickAndWaitForResults(RESET_BUTTON);
    }

    public boolean noRecordsFound() {
        return visible(NO_RECORDS).isDisplayed();
    }


    public boolean userExists(String username) {

        By user = By.xpath(
                "//div[contains(@class,'oxd-table-cell')]" +
                        "/div[normalize-space()='" + username + "']"
        );

        wait.until(d ->
                d.findElements(user).stream()
                        .anyMatch(WebElement::isDisplayed)
                        ||
                        d.findElements(NO_RECORDS).stream()
                                .anyMatch(WebElement::isDisplayed)
        );

        return driver.findElements(user).stream()
                .anyMatch(WebElement::isDisplayed);
    }


    public static UsersPage open(WebDriver driver, String baseUrl) {

        driver.get(baseUrl + "/web/index.php/admin/viewSystemUsers");

        UsersPage page = new UsersPage(driver);

        page.visible(RESULTS_HEADER);

        return page;
    }

    public void deleteUser(String username) {

        if (!username.matches("finki_[a-f0-9]{32}")) {
            throw new IllegalArgumentException(
                    "Only generated test users can be deleted");
        }

        By deleteButton = By.xpath(
                "//div[contains(concat(' ', normalize-space(@class), ' ')," +
                        " ' oxd-table-row ')]" +
                        "[./div[2]/div[normalize-space()='" + username + "']]" +
                        "//button[.//i[contains(@class,'bi-trash')]]"
        );

        click(deleteButton);
    }

    public void confirmDelete() {

        By confirmButton =
                By.xpath("//button[normalize-space()='Yes, Delete']");

        click(confirmButton);
    }

    //filtriranje

    private void selectOption(By dropdown, String value) {

        click(dropdown);

        click(By.xpath("//div[@role='option']" +
                "//span[normalize-space()='" + value + "']"));
    }

    public void filterByRole(String role) {
        selectOption(USER_ROLE, role);
    }

    public void filterByStatus(String status) {
        selectOption(STATUS, status);
    }

    public String usernameValue() {
        return visible(USERNAME).getAttribute("value");
    }

    public String selectedRole() {
        return visible(USER_ROLE).getText();
    }

    public String selectedStatus() {
        return visible(STATUS).getText();
    }


    public boolean isDeleteDialogDisplayed() {

        By confirmButton =
                By.xpath("//button[normalize-space()='Yes, Delete']");

        return visible(confirmButton).isDisplayed();
    }

    public void cancelDelete() {

        By cancelButton =
                By.xpath("//button[normalize-space()='No, Cancel']");

        click(cancelButton);

        wait.until(
                ExpectedConditions.invisibilityOfElementLocated(cancelButton)
        );
    }


    public void filterByEmployeeName(String employeeName) {

        type(EMPLOYEE_NAME, employeeName);

        By suggestions =
                By.xpath("//div[@role='option']/span");

        WebElement option = wait.until(d ->
                d.findElements(suggestions).stream()
                        .filter(WebElement::isDisplayed)
                        .filter(e -> e.getText().trim()
                                .equals(employeeName.trim()))
                        .findFirst()
                        .orElse(null)
        );

        option.click();
    }

    private void clickAndWaitForResults(By button) {

        WebElement previousResults = visible(RESULTS_HEADER);

        click(button);

        wait.until(
                ExpectedConditions.stalenessOf(previousResults)
        );

        visible(RESULTS_HEADER);
    }





}
