# Software Testing Coursework

**Gorazd Ivanoski** · Computer Science student at FINKI, Skopje · [LinkedIn](https://www.linkedin.com/in/gorazd-ivanoski)

I wrote these three test suites for my Software Testing course at FINKI. They cover a workshop booking system, user management in a web browser and a REST API.

## Projects and results

| Project | Test type | Tools | Recorded result |
| --- | --- | --- | --- |
| [Workshop Booking](./01-Integration-Testing/) | Integration | Java 17, JUnit 5, Maven, H2 | 27 tests passed |
| [OrangeHRM](./02-UI-Automation/) | Browser automation | Java 17, Selenium WebDriver, JUnit 5, Firefox | 16 tests passed |
| [GoRest v3](./03-API-Testing/) | REST API | Postman, JavaScript, Newman | 296 assertions passed across 110 requests |

These results come from local runs. For GoRest, I ran each of the three collections twice, executing 55 requests per round.

## How I designed the tests

### Workshop Booking

The course provided two Spring Boot applications. I wrote integration tests for the booking system, which checks membership eligibility before saving a registration.

One important requirement is that a batch must succeed or fail as a whole. If a second registration fails, the first one must also be rolled back. A useful check is to look up both references after the error. This can reveal a partial save even when the API returns the expected error code.

### OrangeHRM

I automated login, navigation and user management. The tests cover successful actions and cases such as duplicate usernames, mismatched passwords and cancelled deletions.

I used the Page Object Model to keep browser interactions separate from test scenarios. Because the demo is shared, I generated unique test data with UUIDs and limited cleanup to accounts created by the tests.

### GoRest v3

I built independent collections for users, posts and comments. Each collection creates its own test data and passes record IDs between requests. The tests cover CRUD operations, invalid input and access restrictions.

For example, after a successful DELETE returns `204`, the collection sends a GET for the same ID and expects `404`. This checks that the deleted record is no longer accessible.

## Run the tests

Open a project using the links above for prerequisites and setup instructions.

- **Workshop Booking** — Run `mvn verify` from the directory containing the parent `pom.xml`.
- **OrangeHRM** — Install Firefox and run `mvn clean test` from the project directory.
- **GoRest v3** — Import the three collections and environment into Postman or use Newman. Supply your own token locally and keep it out of Git.
