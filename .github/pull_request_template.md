## Jira
<!-- Link the Jira item, e.g. ECOM-12 -->
ECOM-

## What changed
<!-- One or two lines per change -->
-

## Why
-

## Type of change
- [ ] New test(s)
- [ ] Framework / core change
- [ ] Fix (locator, wait, assertion)
- [ ] Refactor (no behaviour change)
- [ ] Config / CI / dependencies
- [ ] Docs

## How it was tested
- [ ] `mvn clean test -Dsuite=smoke -Denv=test -Dbrowser=chrome` passed locally
- [ ] New or changed tests ran 3 times locally and once in parallel
- Env / browser used:

## Screenshots / report
<!-- For UI changes: screenshot or Extent report snippet. Delete this section if not needed. -->

## Review checklist (tick before asking for review)

### Structure
- [ ] Tests don't call driver, findElement, JDBC or HTTP directly
- [ ] Locators only in page classes; no assertions in page classes
- [ ] Correct groups: smoke / regression / db / writes-data
- [ ] Test data from JSON or Datafaker; created data is cleaned up

### Stability
- [ ] No Thread.sleep; explicit waits through BasePage
- [ ] No static WebDriver or static mutable state
- [ ] The test passes without relying on retry

### Safety
- [ ] No plain passwords, tokens or keys (ENC(...) only); nothing secret is logged
- [ ] No hard-coded URLs, env or browser names
- [ ] pom.xml changes are justified and versions are pinned

### Style
- [ ] Naming conventions followed; no System.out, commented-out code or unused imports
- [ ] Every assertion has a message
- [ ] One Jira item per PR; small and focused