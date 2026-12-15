package mk.ukim.finki.ui;

import mk.ukim.finki.ui.pages.*;
import mk.ukim.finki.ui.support.UiTest;
import org.junit.jupiter.api.*;

import mk.ukim.finki.ui.support.UserData;
import static org.junit.jupiter.api.Assertions.*;
import mk.ukim.finki.ui.support.UserManagementTest;

@Tag("pom")
public class AddUserTest extends UserManagementTest {

    private AddUserPage addUser;

    @BeforeEach
    void openAddUserPage() {

        addUser = LoginPage
                .open(driver, baseUrl)
                .login("Admin", "admin123")
                .goToAdmin()
                .goToAddUser();
    }

    // Verifies that an empty user form cannot be submitted
    @Test
    void cannotAddUserWithEmptyRequiredFields() {

        addUser.clickSave();

        assertAll(
                () -> assertEquals("Required",
                        addUser.validationMessage("User Role")),

                () -> assertEquals("Required",
                        addUser.validationMessage("Employee Name")),

                () -> assertEquals("Required",
                        addUser.validationMessage("Status")),

                () -> assertEquals("Required",
                        addUser.validationMessage("Username")),

                () -> assertEquals("Required",
                        addUser.validationMessage("Password")),

                () -> assertEquals("Passwords do not match",
                        addUser.validationMessage("Confirm Password"))
        );

        assertEquals("Add User", addUser.heading());
    }

    // Verifies that mismatched passwords are rejected
    @Test
    void cannotAddUserWithMismatchedPasswords() {

        addUser.enterPassword("TestPassword123!");
        addUser.enterConfirmPassword("DifferentPassword123!");

        addUser.clickSave();

        assertEquals("Passwords do not match",
                addUser.validationMessage("Confirm Password"));

        assertEquals("Add User", addUser.heading());
    }

    // Verifies that a user can be created with valid data
    @Test
    void successfullyAddUser() {

        UserData user = createTestUser(); // generira unique korisnik

        UsersPage users = UsersPage.open(driver, baseUrl);

        users.searchByUsername(user.username());

        assertTrue(users.userExists(user.username()),
                "The created user should exist");
    }

    //test za duplikat username
    // Verifies that duplicate usernames are rejected
    @Test
    void cannotAddUserWithDuplicateUsername() {

        UserData user = createTestUser();

        AddUserPage duplicate = UsersPage // otvara nova forma Add User
                .open(driver, baseUrl)
                .goToAddUser();

        duplicate.enterUsername(user.username());

        duplicate.clickSave();

        assertTrue(
                duplicate.validationMessage("Username")
                        .toLowerCase(java.util.Locale.ROOT)
                        .contains("already exists"),
                "Duplicate username should be rejected"
        );

        assertEquals("Add User", duplicate.heading());
    }

    // test za prekratka lozinka
    // Verifies that passwords below the minimum length are rejected
    @Test
    void cannotAddUserWithShortPassword() {

        String shortPassword = "Aa1!";

        addUser.enterPassword(shortPassword);
        addUser.enterConfirmPassword(shortPassword);

        addUser.clickSave();

        String message = addUser.validationMessage("Password");

        assertTrue(
                message.contains("at least") &&
                        message.contains("characters"),
                "Password length validation expected: " + message
        );

        assertEquals("Add User", addUser.heading());
    }
}
