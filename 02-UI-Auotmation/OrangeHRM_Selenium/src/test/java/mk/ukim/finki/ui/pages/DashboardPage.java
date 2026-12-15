package mk.ukim.finki.ui.pages;
import org.openqa.selenium.*;

public final class DashboardPage extends UiPage {

    private static final By HEADER = By.cssSelector("h6.oxd-topbar-header-breadcrumb-module");

    private static final By ADMIN_MENU =
            By.xpath("//span[normalize-space()='Admin']");

    public DashboardPage(WebDriver driver) {
        super(driver);
        visible(HEADER);
    }

    public String heading() {
        return visible(HEADER).getText();
    }

    public UsersPage goToAdmin() {
        click(ADMIN_MENU);
        return new UsersPage(driver);
    }
}
