package com.automation.framework.listeners;

import org.testng.IAnnotationTransformer;
import org.testng.annotations.ITestAnnotation;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

/**
 * File 24a. RetryTransformer – puts RetryAnalyzer on every @Test while TestNG reads the annotations.
 * Must be registered in a suite XML or the ServiceLoader file – @Listeners ignores transformers.
 */
public class RetryTransformer implements IAnnotationTransformer {

    @Override
    @SuppressWarnings("rawtypes")                                  // TestNG's signature uses raw Class/Constructor
    public void transform(ITestAnnotation annotation, Class testClass, Constructor testConstructor, Method testMethod) {
        annotation.setRetryAnalyzer(RetryAnalyzer.class);          // ★ KEY LOGIC – global retry rule
    }
}
