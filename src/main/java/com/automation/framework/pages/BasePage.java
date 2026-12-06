package com.automation.framework.pages;

import com.automation.framework.config.ConfigReader;
import com.automation.framework.driver.DriverManager;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.Alert;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;
import java.util.function.Supplier;

/**
 * File 14. BasePage – parent of every page object. Wraps Selenium once: Wait → Act → Log.
 *
 * Purpose  : pages hold locators + business methods only; no findElement, no waits, no driver calls.
 * Rules    : no assertions, no business logic, no static state; driver comes from DriverManager (per thread).
 * Used by  : LoginPage, ProductsPage, CartPage, CheckoutPage (File 22)
 *
 * Logic:
 *   1. Constructor takes this thread's driver and builds one WebDriverWait (timeout.explicit).
 *   2. Every action waits for the right condition first (visible / clickable / present).
 *   3. Then it acts (click, type, read) and logs what it did – never the typed text.
 *   4. A StaleElementReferenceException is retried once – the wait finds the element fresh.
 *   5. isDisplayed() never waits, so negative checks are instant.
 * Key line : waitForClickable(locator).click();
 *
 * Trick to remember : "Wait → Act → Log. Pages say WHERE, BasePage says HOW."
 */
public abstract class BasePage {

    protected final Logger log = LogManager.getLogger(getClass());   // logger named after the page (LoginPage)

    private final WebDriver driver;
    private final WebDriverWait wait;

    protected BasePage() {
        this.driver = DriverManager.getDriver();                       // 🧵 this thread's browser
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(ConfigReader.getInt("timeout.explicit")));
    }

    // ===================== Navigation =====================

    protected void navigateTo(String url) {
        driver.get(url);
        log.info("Opened {}", url);
    }

    protected void refresh() {
        driver.navigate().refresh();
        log.info("Refreshed page");
    }

    public String getTitle() {
        return driver.getTitle();
    }

    public String getCurrentUrl() {
        return driver.getCurrentUrl();
    }

    // ===================== Waits =====================

    protected WebElement waitForVisible(By locator) {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(locator));
    }

    protected WebElement waitForClickable(By locator) {
        return wait.until(ExpectedConditions.elementToBeClickable(locator));
    }

    protected boolean waitForInvisible(By locator) {
        return wait.until(ExpectedConditions.invisibilityOfElementLocated(locator));
    }

    /** Waits until at least one matching element is visible, then returns all of them. */
    protected List<WebElement> getElements(By locator) {
        return wait.until(ExpectedConditions.visibilityOfAllElementsLocatedBy(locator));
    }

    // ===================== Element actions =====================

    protected void click(By locator) {
        runWithStaleRetry(locator, () -> waitForClickable(locator).click());   // ★ KEY LOGIC – wait, then act
        log.info("Clicked {}", locator);
    }

    /** Clears the field and types. Logs only the length – the text may be a password. */
    protected void type(By locator, String text) {
        runWithStaleRetry(locator, () -> {
            WebElement field = waitForVisible(locator);
            field.clear();
            field.sendKeys(text);
        });
        log.info("Typed {} chars into {}", text.length(), locator);
    }

    protected String getText(By locator) {
        String text = retryOnStale(locator, () -> waitForVisible(locator).getText());
        log.debug("Text of {} = '{}'", locator, text);
        return text;
    }

    /** Text of every matching element, e.g. all product prices on a page. */
    protected List<String> getTexts(By locator) {
        return retryOnStale(locator, () -> getElements(locator).stream().map(WebElement::getText).toList());
    }

    /** HTML attribute as written in the page source, e.g. placeholder, data-test, href. */
    protected String getAttribute(By locator, String name) {
        return retryOnStale(locator, () -> waitForVisible(locator).getDomAttribute(name));
    }

    /** Current value of an input field (what the user typed), not the original HTML value. */
    protected String getInputValue(By locator) {
        return retryOnStale(locator, () -> waitForVisible(locator).getDomProperty("value"));
    }

    /** true if present AND visible right now – never waits, so negative checks are instant. */
    protected boolean isDisplayed(By locator) {
        List<WebElement> found = driver.findElements(locator);         // empty list, no exception, no wait
        try {
            return !found.isEmpty() && found.get(0).isDisplayed();
        } catch (StaleElementReferenceException e) {
            return false;                                              // it vanished while we looked
        }
    }

    // ===================== Dropdown, mouse, JavaScript =====================

    protected void selectByVisibleText(By locator, String text) {
        runWithStaleRetry(locator, () -> new Select(waitForVisible(locator)).selectByVisibleText(text));
        log.info("Selected '{}' in {}", text, locator);
    }

    protected void selectByValue(By locator, String value) {
        runWithStaleRetry(locator, () -> new Select(waitForVisible(locator)).selectByValue(value));
        log.info("Selected value '{}' in {}", value, locator);
    }

    protected void hover(By locator) {
        runWithStaleRetry(locator, () -> new Actions(driver).moveToElement(waitForVisible(locator)).perform());
        log.info("Hovered over {}", locator);
    }

    protected void scrollIntoView(By locator) {
        runWithStaleRetry(locator, () -> js().executeScript(
                "arguments[0].scrollIntoView({block: 'center'});", waitForVisible(locator)));
        log.debug("Scrolled to {}", locator);
    }

    /** Last resort when a normal click is blocked; a real user can't do this, so use it rarely. */
    protected void jsClick(By locator) {
        runWithStaleRetry(locator, () -> js().executeScript("arguments[0].click();", waitForVisible(locator)));
        log.warn("JS-clicked {} (normal click bypassed)", locator);
    }

    // ===================== Frames, windows, alerts =====================

    protected void switchToFrame(By frameLocator) {
        wait.until(ExpectedConditions.frameToBeAvailableAndSwitchToIt(frameLocator));
        log.info("Switched to frame {}", frameLocator);
    }

    protected void switchToDefault() {
        driver.switchTo().defaultContent();
        log.info("Switched to main page");
    }

    /** Switches to the window that opened after the current one (call it right after the click). */
    protected void switchToNewWindow() {
        String original = driver.getWindowHandle();
        wait.until(d -> d.getWindowHandles().size() > 1);
        for (String handle : driver.getWindowHandles()) {
            if (!handle.equals(original)) {
                driver.switchTo().window(handle);
                log.info("Switched to new window '{}'", driver.getTitle());
                return;
            }
        }
    }

    protected void acceptAlert() {
        wait.until(ExpectedConditions.alertIsPresent()).accept();
        log.info("Accepted alert");
    }

    protected String getAlertText() {
        Alert alert = wait.until(ExpectedConditions.alertIsPresent());
        return alert.getText();
    }

    // ===================== Helpers =====================

    private JavascriptExecutor js() {
        return (JavascriptExecutor) driver;
    }

    /** Runs a step that returns a value; on a stale element, finds it again and retries once. */
    private <T> T retryOnStale(By locator, Supplier<T> step) {
        try {
            return step.get();
        } catch (StaleElementReferenceException e) {
            log.debug("Stale element {} – finding it again and retrying once", locator);
            return step.get();                                         // the wait inside re-finds the element
        }
    }

    /** Same as retryOnStale, for steps that return nothing (click, type). */
    private void runWithStaleRetry(By locator, Runnable step) {
        retryOnStale(locator, () -> {
            step.run();
            return null;
        });
    }
}