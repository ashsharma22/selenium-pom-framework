package com.automation.framework.data;

import com.automation.framework.config.ConfigReader;
import com.automation.framework.config.Environment;
import org.testng.annotations.Test;

import java.util.List;
import java.util.Set;

import static org.testng.Assert.assertEquals;

/**
 * Framework self-test for JsonDataReader (group "framework"). No browser.
 * Data: src/test/resources/testdata/common/framework/ and testdata/uat/framework/.
 * Works for any env: run with no -Denv (TEST) or with -Denv=dev / -Denv=uat.
 */
public class JsonDataReaderTest {

    private static final String ROWS_FILE = "framework/selftest-rows.json";
    private static final String USERS_FILE = "framework/selftest-users.json";
    private static final String ENV_FILE = "framework/selftest-env.json";     // in common/ AND uat/

    @Test(groups = "framework")
    public void verifyEnvFolderWinsOverCommon() {
        assertEquals(JsonDataReader.resolve(ENV_FILE, Environment.UAT), "testdata/uat/" + ENV_FILE,
                "uat copy should win");
        assertEquals(JsonDataReader.resolve(ENV_FILE, Environment.DEV), "testdata/common/" + ENV_FILE,
                "No dev copy → common");
    }

    @Test(groups = "framework")
    public void verifyReadAsUsesCurrentEnvironment() {
        String expected = ConfigReader.environment() == Environment.UAT ? "uat" : "common";
        assertEquals(JsonDataReader.readAs(ENV_FILE, EnvProbe.class).source(), expected,
                "File picked for env " + ConfigReader.environment().key());
    }

    @Test(groups = "framework")
    public void verifyReadList() {
        List<User> users = JsonDataReader.readList(USERS_FILE, User.class);
        assertEquals(users.size(), 2, "Users in the array");
        assertEquals(users.get(1).username(), "locked_out_user", "Second user");
    }

    @Test(groups = "framework")
    public void verifyDefaultsMergedAndDisabledRowSkipped() {
        Object[][] rows = JsonDataReader.toDataProvider(ROWS_FILE, RowData.class, Set.of(), Set.of());
        assertEquals(rows.length, 2, "3 rows, 1 disabled");

        RowData row = (RowData) rows[1][0];
        assertEquals(row.id(), "TC_SELF_02", "Row id");
        assertEquals(row.customer().firstName(), "", "Override from the row");
        assertEquals(row.customer().lastName(), "Rao", "Kept from defaults (deep merge)");
        assertEquals(row.expected().status(), "ERROR", "Override from the row");
    }

    @Test(groups = "framework")
    public void verifyIdAndTagFilters() {
        Object[][] byId = JsonDataReader.toDataProvider(ROWS_FILE, RowData.class, Set.of("TC_SELF_02"), Set.of());
        assertEquals(byId.length, 1, "Only the requested id");
        assertEquals(((RowData) byId[0][0]).id(), "TC_SELF_02", "Row kept by id");

        Object[][] byTag = JsonDataReader.toDataProvider(ROWS_FILE, RowData.class, Set.of(), Set.of("smoke"));
        assertEquals(byTag.length, 1, "Only rows tagged smoke");
        assertEquals(((RowData) byTag[0][0]).id(), "TC_SELF_01", "Row kept by tag");
    }

    @Test(groups = "framework",
            expectedExceptions = IllegalStateException.class,
            expectedExceptionsMessageRegExp = "Test data file 'no-such-file.json' not found.*")
    public void verifyMissingFileFailsFast() {
        JsonDataReader.readAs("no-such-file.json", EnvProbe.class);
    }

    @Test(groups = "framework",
            expectedExceptions = IllegalStateException.class,
            expectedExceptionsMessageRegExp = "Cannot map .*Unrecognized field \"source\".*")
    public void verifyUnknownFieldFailsFast() {
        JsonDataReader.readAs(ENV_FILE, WrongProbe.class);              // JSON has "source", record has "sourse"
    }

    // ---- Test-only data models: records are immutable; Jackson maps them by component name ----
    record EnvProbe(String source) { }

    record WrongProbe(String sourse) { }                                // deliberate typo

    record User(String username, String type) { }

    record Customer(String firstName, String lastName, String postalCode) { }

    record Expected(String status, String message) { }

    record RowData(String id, String description, Customer customer, Expected expected) { }
}