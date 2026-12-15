package mk.ukim.finki.ui.support;

import java.time.Duration;

import org.junit.jupiter.api.*;
import org.openqa.selenium.*;
import org.openqa.selenium.chrome.*;
import org.openqa.selenium.firefox.*;
import org.openqa.selenium.edge.*;
import org.openqa.selenium.support.ui.*;

public class UiTest {

    protected WebDriver driver;
    protected WebDriverWait wait;

    protected final String baseUrl = System.getProperty(
            "baseUrl",
            "https://opensource-demo.orangehrmlive.com"
    ).replaceAll("/+$", "");


    @BeforeEach
    void startBrowser() {
        boolean headless = Boolean.parseBoolean(
                System.getProperty("headless", "false"));

        String browser = System.getProperty("browser", "chrome");

        if(browser.equals("firefox")) {
            var options = new FirefoxOptions();

            if(headless)
                options.addArguments("-headless");

            options.addPreference("intl.accept_languages", "en-US,en");

            driver = new FirefoxDriver(options);
        }
        else if (browser.equals("edge")) {

            var options = new EdgeOptions();

            options.addArguments("--lang=en-US");

            if (headless)
                options.addArguments("--headless=new");

            driver = new EdgeDriver(options);

        } else {
            throw new IllegalArgumentException("Use chrome, firefox or edge");
        }

        driver.manage().window().setSize(new Dimension(1365, 900));

        driver.manage().timeouts().implicitlyWait(Duration.ZERO);

        driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(30));

        wait = new WebDriverWait(driver, Duration.ofSeconds(
                Long.parseLong(System.getProperty("waitSeconds", "10"))
        ));
    }

    @AfterEach
    void closeBrowser() {
        if(driver != null) {
            driver.quit();
        }
    }
}
