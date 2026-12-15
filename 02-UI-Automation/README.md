# OrangeHRM UI Automation

I automated 16 browser tests for the [OrangeHRM demo](https://opensource-demo.orangehrmlive.com/) as part of my Software Testing coursework at FINKI. The tests cover login, navigation and user management, including how the application handles invalid input and cancelled actions.

**Author:** Gorazd Ivanoski  
**Last reported run:** 16 of 16 tests passed in Mozilla Firefox.

## Test coverage

| Area | Tests | Scenarios |
| --- | ---: | --- |
| Login and navigation | 2 | Sign in successfully and open the Add User form. |
| User creation | 5 | Create a user with valid details. Check validation for empty required fields, mismatched passwords, a duplicate username and a password that is too short. |
| Search and filtering | 7 | Search for an existing user and a nonexistent user. Filter by role, by status and by multiple criteria. Reset filters. Combine Employee Name and Username in one search. |
| User deletion | 2 | Confirm deletion of a test user and cancel a deletion request. |

## How the tests are organized

The project uses the **Page Object Model** to keep element locators and browser interactions separate from test scenarios.

| Class | Responsibility |
| --- | --- |
| `UiPage` | Provides shared methods for interacting with page elements. |
| `UiTest` | Starts and closes WebDriver. |
| `UserManagementTest` | Creates test users and cleans them up automatically. |
| `UserData` | Generates unique test data using UUIDs. |

The demo is shared with other users. Unique test data reduces naming conflicts, and cleanup targets only accounts created by the tests.

## Run the tests

Install Java 17, Maven and Mozilla Firefox. Make sure the demo site is reachable. The project uses Selenium WebDriver 4.27.0 and JUnit 5.11.4.

From the directory containing this project's `pom.xml`, run:

```sh
mvn clean test
```

In IntelliJ IDEA, open the **Maven** tool window, expand **Lifecycle**, then run **clean** followed by **test**.

Check the Maven test summary for the current result. The shared demo's data and availability can change between runs.
