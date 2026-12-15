package mk.ukim.finki.ui.pages;
import org.openqa.selenium.*;

public final class LoginPage extends UiPage {

    private static final By USERNAME = By.name("username");
    private static final By PASSWORD = By.name("password");
    private static final By LOGIN_BUTTON = By.cssSelector("button[type='submit']");

    public LoginPage(WebDriver driver) {
        super(driver);
        visible(USERNAME);
    }

    public static LoginPage open(WebDriver driver, String baseUrl) {
        driver.get(baseUrl + "/web/index.php/auth/login");
        return new LoginPage(driver);
    }

    public DashboardPage login(String username, String password) {
        type(USERNAME, username);
        type(PASSWORD, password);
        click(LOGIN_BUTTON);

        return new DashboardPage(driver);
    }
}
