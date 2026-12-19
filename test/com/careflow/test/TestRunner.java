package com.careflow.test;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/** Runs every {@link Test} method of the listed classes and prints a summary. Exit code 1 if anything failed. */
public final class TestRunner {

    private TestRunner() {
    }

    public static void main(String[] args) throws Exception {
        List<Class<?>> suites = List.of(
                ValidationTest.class, BillingTest.class, StateMachineTest.class, PersistenceTest.class,
                BookingTest.class, QueueTest.class, ClinicalFlowTest.class, PharmacyTest.class, SecurityTest.class, ModelInvariantTest.class, PresenterTest.class, ScheduleGridTest.class, ScreenButtonsTest.class, MessagesTest.class, StressTest.class, HostileInputTest.class, CorruptDataTest.class, PropertyTest.class, CrashRecoveryTest.class, KilledProgramTest.class);
        int passed = 0;
        List<String> failures = new ArrayList<>();
        for (Class<?> suite : suites) {
            System.out.println(suite.getSimpleName());
            Method[] methods = Arrays.stream(suite.getDeclaredMethods())
                    .filter(m -> m.isAnnotationPresent(Test.class))
                    .sorted(Comparator.comparing(Method::getName))
                    .toArray(Method[]::new);
            for (Method method : methods) {
                String name = suite.getSimpleName() + "." + method.getName();
                try {
                    Object instance = suite.getDeclaredConstructor().newInstance();
                    method.invoke(instance);
                    passed++;
                    System.out.println("  PASS  " + method.getName());
                } catch (InvocationTargetException e) {
                    failures.add(name + ": " + e.getCause());
                    System.out.println("  FAIL  " + method.getName() + "  -> " + e.getCause());
                }
            }
        }
        System.out.println();
        System.out.println(passed + " passed, " + failures.size() + " failed");
        failures.forEach(f -> System.out.println("  " + f));
        if (!failures.isEmpty()) {
            System.exit(1);
        }
    }
}
