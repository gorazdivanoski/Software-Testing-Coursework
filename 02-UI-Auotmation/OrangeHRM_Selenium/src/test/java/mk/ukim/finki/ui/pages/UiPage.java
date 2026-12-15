package mk.ukim.finki.ui.pages;

import java.time.Duration;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.*;

public class UiPage {

    protected final WebDriver driver;
    protected final WebDriverWait wait;

    protected UiPage(WebDriver driver) {
        this.driver = driver;

        wait = new WebDriverWait(driver, Duration.ofSeconds(
                Long.parseLong(System.getProperty("waitSeconds", "10"))
        ));
    }

    protected WebElement visible(By by) {
        return wait.until(
                ExpectedConditions.visibilityOfElementLocated(by)
        );
    }

    protected void type(By by, String value) {
        WebElement e = visible(by);
        e.clear();
        e.sendKeys(value);
    }

    protected void click(By by) {
        wait.until(ExpectedConditions.elementToBeClickable(by)
        ).click();
    }
}
