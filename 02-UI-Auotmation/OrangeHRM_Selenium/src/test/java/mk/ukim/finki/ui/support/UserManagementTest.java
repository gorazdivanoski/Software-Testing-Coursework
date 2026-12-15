package mk.ukim.finki.ui.support;

import mk.ukim.finki.ui.pages.*;
import org.junit.jupiter.api.AfterEach;

import static org.junit.jupiter.api.Assertions.*;

public abstract class UserManagementTest extends UiTest {

    private UserData createdUser;

    protected String createdEmployeeName;

    protected UserData createTestUser() {

        UserData user = UserData.unique();

        UsersPage users = UsersPage.open(driver, baseUrl);

        users.searchByUsername(user.username());

        assertTrue(users.noRecordsFound(),
                "Test username must not already exist");

        AddUserPage addUser = users.goToAddUser();

        addUser.fillForm(user);

        createdEmployeeName = addUser.employeeNameValue();

        createdUser = user;

        System.out.println("Creating user: " + user.username());

        addUser.save();

        return user;
    }


    @AfterEach
    void cleanup() {

        if (createdUser == null) {
            return;
        }

        String username = createdUser.username();

        UsersPage users = UsersPage.open(driver, baseUrl);

        users.searchByUsername(username);

        if (users.userExists(username)) {

            users.deleteUser(username);
            users.confirmDelete();

            assertTrue(users.noRecordsFound());

            users = UsersPage.open(driver, baseUrl);

            users.searchByUsername(username);

            assertFalse(users.userExists(username),
                    "Cleanup failed for: " + username);

            System.out.println("Deleted user: " + username);
        }

        createdUser = null;
    }

}
