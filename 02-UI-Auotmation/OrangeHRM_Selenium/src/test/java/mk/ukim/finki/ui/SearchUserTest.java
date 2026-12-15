package mk.ukim.finki.ui;

import mk.ukim.finki.ui.pages.*;
import mk.ukim.finki.ui.support.UserManagementTest;
import mk.ukim.finki.ui.support.UserData;
import org.junit.jupiter.api.*;

import static org.junit.jupiter.api.Assertions.*;

@Tag("pom")
public class SearchUserTest extends UserManagementTest {

    private UsersPage users;

    @BeforeEach
    void openUsersPage() {

        users = LoginPage
                .open(driver, baseUrl)
                .login("Admin", "admin123")
                .goToAdmin();
    }

    // Verifies that searching for a non-existing user returns no results
    @Test
    void searchNonExistingUser() {

        UserData user = UserData.unique();

        users.searchByUsername(user.username());

        assertTrue(users.noRecordsFound());

        assertFalse(users.userExists(user.username()));
    }

    // Verifies that an existing user can be found by username
    @Test
    void searchExistingUser() {

        UserData user = createTestUser();

        users = UsersPage.open(driver, baseUrl);

        users.searchByUsername(user.username());

        assertTrue(users.userExists(user.username()));
    }

    // Verifies filtering users by matching and non-matching roles
    @Test
    void filterByUserRole() {

        UserData user = createTestUser();

        users = UsersPage.open(driver, baseUrl);

        users.filterByRole("ESS");
        users.searchByUsername(user.username());

        assertTrue(users.userExists(user.username()));

        users = UsersPage.open(driver, baseUrl);

        users.filterByRole("Admin");
        users.searchByUsername(user.username());

        assertTrue(users.noRecordsFound());
    }

    // Verifies filtering users by matching and non-matching statuses
    @Test
    void filterByUserStatus() {

        UserData user = createTestUser();

        users = UsersPage.open(driver, baseUrl);

        users.filterByStatus("Disabled");
        users.searchByUsername(user.username());

        assertTrue(users.userExists(user.username()));

        users = UsersPage.open(driver, baseUrl);

        users.filterByStatus("Enabled");
        users.searchByUsername(user.username());

        assertTrue(users.noRecordsFound());
    }

    // Verifies user filtering by multiple search criteria
    @Test
    void filterByMultipleCriteria() {

        UserData user = createTestUser();

        users = UsersPage.open(driver, baseUrl);

        users.filterByRole(user.role());
        users.filterByStatus(user.status());
        users.searchByUsername(user.username());

        assertTrue(users.userExists(user.username()));
    }

    // Verifies that resetting search filters restores their default values
    @Test
    void resetSearchFilters() {

        users.filterByRole("ESS");
        users.filterByStatus("Disabled");
        users.searchByUsername(UserData.unique().username());

        assertTrue(users.noRecordsFound());

        users.resetFilters();

        assertAll(
                () -> assertEquals("", users.usernameValue()),
                () -> assertEquals("-- Select --",
                        users.selectedRole()),
                () -> assertEquals("-- Select --",
                        users.selectedStatus())
        );
    }

    // Verifies filtering users by employee name and username
    @Test
    void filterByEmployeeName() {

        UserData user = createTestUser();

        assertNotNull(createdEmployeeName);
        assertFalse(createdEmployeeName.isBlank());

        users = UsersPage.open(driver, baseUrl);

        users.filterByEmployeeName(createdEmployeeName);

        users.searchByUsername(user.username());

        assertTrue(users.userExists(user.username()),
                "User should be found by employee name");
    }
}
