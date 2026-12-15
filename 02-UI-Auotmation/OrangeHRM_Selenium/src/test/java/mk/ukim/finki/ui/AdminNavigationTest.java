package mk.ukim.finki.ui;

import mk.ukim.finki.ui.pages.*;
import mk.ukim.finki.ui.support.UiTest;
import org.junit.jupiter.api.*;

import static org.junit.jupiter.api.Assertions.*;

@Tag("pom")
public class AdminNavigationTest extends UiTest {

    // Verifies navigation from the dashboard to the Add User page
    // navigation: Dashboard -> Add user form
    @Test
    void navigateToAddUserPage() {

        UsersPage users = LoginPage
                .open(driver, baseUrl)
                .login("Admin", "admin123")
                .goToAdmin();

        assertEquals("System Users", users.heading());

        AddUserPage addUser = users.goToAddUser();

        assertEquals("Add User", addUser.heading());
    }

}
