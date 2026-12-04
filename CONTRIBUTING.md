# Contributing to selenium-pom-framework

Thank you for contributing. Read this once before your first pull request.

## 1. Set-up
- Install: Java 25 (Temurin), Maven 3.9+, Git, IntelliJ IDEA. MySQL 8.4 is needed only for DB tests.
- Clone the repo and open it in IntelliJ as a Maven project.
- Set the environment variable `FW_SECRET_KEY` (ask the test lead). Never put it in a file.
- Check your set-up: `mvn clean test -Dsuite=smoke -Denv=test -Dbrowser=chrome`

## 2. Git workflow
1. Every change starts from a Jira item in the `ECOM` project.
2. Branch from `main`: `feature/ECOM-12-login-tests` or `fix/ECOM-40-cart-locator`.
3. Commit in small steps: `type(scope): summary`
   Types: feat, fix, refactor, test, chore, docs, ci. Example: `feat(ui): add LoginTest`
4. Run smoke locally before you push.
5. Open a pull request into `main` and fill in the template.
6. Merge needs green smoke checks (Chrome + Edge) and 1 approval. We use "Squash and merge".
7. Keep framework changes and new tests in separate pull requests.

## 3. Architecture rules
- Framework code goes in `src/main/java`; tests only in `src/test/java`.
- Locators are `private final By` fields inside the page class only.
  Priority: id → name → data-test → CSS → XPath (relative only). No PageFactory.
- No assertions in page classes. Pages return values; navigation methods return the next page.
- Every UI action goes through `BasePage` (wait → act → log).
- The WebDriver lives in a ThreadLocal (`DriverManager`). No static WebDriver or static mutable state.
- Read config only through `ConfigReader`. No hard-coded URLs, users, passwords or browser names.

## 4. Naming conventions
| Item | Convention | Example |
|---|---|---|
| Package | lowercase | `com.automation.framework.pages` |
| Class | PascalCase + role | `LoginPage`, `LoginTest`, `BookingApi` |
| Method | camelCase verb | `enterUsername()`, `addProductToCart(name)` |
| Test method | verify + behaviour | `verifyLoginFailsForLockedOutUser()` |
| Locator field | camelCase + element type | `usernameInput`, `loginButton` |
| Constant | UPPER_SNAKE_CASE | `DEFAULT_TIMEOUT` |
| TestNG group | lowercase, hyphenated | `smoke`, `writes-data` |

## 5. Writing tests
- Arrange → Act → Assert, with a blank line between the blocks.
- One behaviour per test. Tests must not depend on each other or on run order.
- Every assertion has a message, e.g. `assertEquals(actual, expected, "Cart badge count")`.
- Tag every test with its groups: `smoke`, `regression`, `db`, `writes-data`.
- Inputs come from JSON in `testdata/`; unique values from Datafaker. Nothing hard-coded.
- Data-driven rows have an `id` and a `description`.
- A test that creates data cleans it up. `writes-data` tests never run on UAT.

## 6. Do and don't
| Do | Don't |
|---|---|
| Explicit waits through BasePage | `Thread.sleep()` |
| Log with Log4j2 | `System.out.println` |
| Let exceptions fail the test | Empty `catch` blocks that hide failures |
| Reuse BasePage methods | Copy Selenium code into tests |
| Keep pull requests small (under ~400 lines) | Mix a refactor with new tests |

## 7. Flaky tests
- Never hide a flaky test with retry.
- Tag it `flaky`, raise a Jira bug, remove it from the smoke gate, and fix it within the sprint.
- A disabled test must have a Jira ID in a comment.

## 8. Secrets
- Passwords and tokens are stored as `ENC(...)` values in the config files. Use `EncryptTool` to create them.
- The key comes only from the `FW_SECRET_KEY` environment variable or the GitHub Secret.
- Never commit, print or log a secret or a decrypted value.

## 9. Need help?
Ask in the pull request or contact the test lead. AI assistants (Claude Code) follow the same rules from `CLAUDE.md`.