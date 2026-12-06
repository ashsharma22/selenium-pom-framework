package com.automation.framework.listeners;

import com.automation.framework.config.ConfigReader;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.testng.IMethodInstance;
import org.testng.IMethodInterceptor;
import org.testng.ITestContext;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * File 24a. WritesDataInterceptor – on a read-only env (UAT), tests in group "writes-data" are removed
 * before the run starts. Layer 3 of the UAT guard (after the DB grant and the read-only pool).
 *
 * Key line : return readOnly && Arrays.asList(groups).contains(WRITES_DATA);
 * Trick to remember : "UAT is the client's showroom – look, don't touch."
 */
public class WritesDataInterceptor implements IMethodInterceptor {

    static final String WRITES_DATA = "writes-data";

    private static final Logger LOG = LogManager.getLogger(WritesDataInterceptor.class);

    @Override
    public List<IMethodInstance> intercept(List<IMethodInstance> methods, ITestContext context) {
        boolean readOnly = ConfigReader.environment().isReadOnly();
        List<IMethodInstance> kept = new ArrayList<>();
        for (IMethodInstance method : methods) {
            if (shouldRemove(method.getMethod().getGroups(), readOnly)) {
                LOG.warn("Not run on read-only env '{}': {} (group {})", ConfigReader.environment().key(),
                        method.getMethod().getQualifiedName(), WRITES_DATA);
            } else {
                kept.add(method);
            }
        }
        return kept;
    }

    static boolean shouldRemove(String[] groups, boolean readOnly) {
        return readOnly && Arrays.asList(groups).contains(WRITES_DATA);   // ★ KEY LOGIC
    }
}
