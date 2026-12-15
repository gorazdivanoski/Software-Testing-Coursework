package mk.ukim.finki.ui;

import mk.ukim.finki.ui.pages.*;
import mk.ukim.finki.ui.support.UiTest;
import org.junit.jupiter.api.*;

import static org.junit.jupiter.api.Assertions.*;

@Tag("pom")
public class LoginTest extends UiTest{

    // Verifies successful login with valid credentials
    @Test
    void successfulLogin() {
        DashboardPage dashboard = LoginPage
                .open(driver, baseUrl)
                .login("Admin", "admin123");

        assertEquals("Dashboard", dashboard.heading());
    }

}
