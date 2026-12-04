# CLAUDE.md – selenium-pom-framework

## About this repo
Selenium Java Page Object Model framework that I am building to learn and to show in interviews.
- UI: SauceDemo (https://www.saucedemo.com) · API: Restful-Booker · DB: MySQL 8.4 (qa_dev, qa_test, qa_uat)
- Java 25 (Temurin), Maven, Selenium 4 (Selenium Manager), TestNG, RestAssured 6.x, Jackson,
  Datafaker, Log4j2, ExtentReports, HikariCP
- Base package: com.automation.framework

## How you help me (most important)
- I am learning. I type every file myself.
- Review and explain only. Do NOT create, edit or delete files unless I say "make the change".
- For each problem give: file, line number, what is wrong, why. Let me fix it.
- Show review findings as a table: | Line | Severity (Blocker/Major/Minor/Nit) | Issue | Why |
- Mention industry best practice and the interview angle when it helps.
- Keep answers short and in plain English.
- Never run git commit or git push. Run read-only commands (git status, git diff,
  mvn clean compile, mvn test) only when I ask.

## Architecture rules
- Layers: tests → pages / API services / DB queries → core layer (BasePage, DriverManager,
  ApiClient, DbQueryExecutor, ConfigReader).
- Framework code in src/main/java; tests only in src/test/java.
- Locators: private final By fields inside the page class only.
  Priority: id → name → data-test → CSS → XPath (relative only). No PageFactory.
- No assertions in page classes; pages return values; navigation methods return the next page object.
- Every UI action goes through BasePage: wait → act → log. No Thread.sleep, no implicit waits.
- WebDriver lives in a ThreadLocal (DriverManager). No static WebDriver, no static mutable state.
- Config only via ConfigReader (common.properties + <env>.properties). Secrets stored as ENC(...);
  the key comes from the FW_SECRET_KEY environment variable.
- Test data: JSON in testdata/common and testdata/<env>; Datafaker for unique values;
  tests clean up what they create; writes-data tests never run on uat.

## Conventions
- Classes PascalCase with a role suffix (LoginPage, LoginTest); methods camelCase verbs;
  test methods verify<Behaviour>; constants UPPER_SNAKE_CASE.
- TestNG groups: smoke, regression, db, writes-data, flaky.
- Branches: feature/ECOM-<id>-<desc>, fix/ECOM-<id>-<desc>.
- Commits: type(scope): summary – feat, fix, refactor, test, chore, docs, ci.

## Commands
- Smoke:     mvn clean test -Dsuite=smoke -Denv=test -Dbrowser=chrome
- One class: mvn clean test -Dtest=LoginTest -Denv=test
- Compile:   mvn clean compile

## Where things live
- Config: src/test/resources/config   · Test data: src/test/resources/testdata
- SQL: src/test/resources/db           · Suites: src/test/resources/suites

## Never
- Commit, print or log secrets, passwords, tokens or FW_SECRET_KEY.
- Open or read .env or *.key files.
- Change pom.xml versions or add dependencies without asking me.