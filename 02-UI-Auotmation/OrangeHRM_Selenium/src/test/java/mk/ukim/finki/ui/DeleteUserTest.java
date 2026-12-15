package mk.ukim.finki.ui;

import mk.ukim.finki.ui.pages.*;
import mk.ukim.finki.ui.support.UserManagementTest;
import mk.ukim.finki.ui.support.UserData;
import org.junit.jupiter.api.*;

import static org.junit.jupiter.api.Assertions.*;

@Tag("pom")
public class DeleteUserTest extends UserManagementTest {

    @BeforeEach
    void login() {

        LoginPage
                .open(driver, baseUrl)
                .login("Admin", "admin123")
                .goToAdmin();
    }

    // Verifies that a test user is successfully deleted after confirmation
    @Test
    void successfullyDeleteUser() {

        UserData user = createTestUser();

        UsersPage users = UsersPage.open(driver, baseUrl);

        users.searchByUsername(user.username());

        assertTrue(users.userExists(user.username()));

        users.deleteUser(user.username());

        assertTrue(users.isDeleteDialogDisplayed());

        users.confirmDelete();

        assertTrue(users.noRecordsFound());

        users = UsersPage.open(driver, baseUrl);

        users.searchByUsername(user.username());

        assertFalse(users.userExists(user.username()),
                "Deleted user should no longer exist");
    }

    // Verifies that cancelling deletion preserves the existing user
    @Test
    void cancelUserDeletion() {

        UserData user = createTestUser();

        UsersPage users = UsersPage.open(driver, baseUrl);

        users.searchByUsername(user.username());

        assertTrue(users.userExists(user.username()));

        users.deleteUser(user.username());

        assertTrue(users.isDeleteDialogDisplayed());

        users.cancelDelete();

        users = UsersPage.open(driver, baseUrl);

        users.searchByUsername(user.username());

        assertTrue(users.userExists(user.username()),
                "User should still exist after cancellation");
    }
}
