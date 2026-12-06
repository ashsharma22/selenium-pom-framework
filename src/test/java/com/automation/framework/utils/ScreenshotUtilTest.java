package com.automation.framework.utils;

import com.automation.framework.config.ConfigReader;
import com.automation.framework.driver.BrowserType;
import com.automation.framework.driver.DriverManager;
import org.testng.annotations.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Optional;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

/**
 * Framework self-test for ScreenshotUtil (groups "framework", "browser").
 * (Self-tests may call the driver directly; real tests go through pages.)
 */
public class ScreenshotUtilTest {

    private static final byte[] PNG_SIGNATURE = {(byte) 0x89, 'P', 'N', 'G'};   // first 4 bytes of every PNG

    @Test(groups = "framework")
    public void verifyNoDriverReturnsEmpty() {
        DriverManager.quitDriver();                                     // make sure this thread has no driver
        assertTrue(ScreenshotUtil.capture("NoDriverTest").isEmpty(), "No driver → no file");
        assertTrue(ScreenshotUtil.captureAsBase64().isEmpty(), "No driver → no Base64");
    }

    @Test(groups = "framework")
    public void verifySafeName() {
        assertEquals(ScreenshotUtil.safeName("LoginTest.verify login [TC 01]"),
                "LoginTest.verify_login__TC_01_", "Spaces and brackets replaced");
        assertEquals(ScreenshotUtil.safeName("a:b*c?d\"e<f>g|h"), "a_b_c_d_e_f_g_h", "Windows-illegal characters");
        assertEquals(ScreenshotUtil.safeName(" "), "screenshot", "Blank name gets a default");
    }

    @Test(groups = {"framework", "browser"})
    public void verifyScreenshotSavedAsPng() throws IOException {
        DriverManager.initDriver(BrowserType.current(), true);
        try {
            DriverManager.getDriver().get(ConfigReader.get("ui.url"));
            Optional<Path> file = ScreenshotUtil.capture("ScreenshotUtilTest.verifyScreenshotSavedAsPng");

            assertTrue(file.isPresent(), "Screenshot path should be returned");
            assertTrue(Files.size(file.get()) > 0, "File should not be empty");
            assertTrue(startsWithPng(Files.readAllBytes(file.get())), "File should be a real PNG");
            Files.delete(file.get());                                   // 🧹 clean up after the self-test
        } finally {
            DriverManager.quitDriver();
        }
    }

    @Test(groups = {"framework", "browser"})
    public void verifyBase64IsPng() {
        DriverManager.initDriver(BrowserType.current(), true);
        try {
            DriverManager.getDriver().get(ConfigReader.get("ui.url"));
            Optional<String> base64 = ScreenshotUtil.captureAsBase64();

            assertTrue(base64.isPresent(), "Base64 should be returned");
            assertTrue(startsWithPng(Base64.getDecoder().decode(base64.get())), "Decoded Base64 should be a PNG");
        } finally {
            DriverManager.quitDriver();
        }
    }

    private static boolean startsWithPng(byte[] bytes) {
        if (bytes.length < PNG_SIGNATURE.length) {
            return false;
        }
        for (int i = 0; i < PNG_SIGNATURE.length; i++) {
            if (bytes[i] != PNG_SIGNATURE[i]) {
                return false;
            }
        }
        return true;
    }
}