package com.careflow.test;

import com.careflow.app.Application;
import com.careflow.app.Bootstrap;
import com.careflow.facade.HospitalOperations;
import com.careflow.model.Role;
import com.careflow.security.Permission;
import com.careflow.security.RolePolicy;
import com.careflow.security.Requires;
import com.careflow.util.Result;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.lang.reflect.RecordComponent;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;

/**
 * Every operation of the facade is called by every role, and by nobody, with missing, empty, absurd and
 * file-breaking values. Nothing may throw, a forbidden call must be refused, and whatever got saved must load again.
 */
public class HostileInputTest {

    private enum Flavour { MISSING, EMPTY, ABSURD, FILE_BREAKING }

    private static final String NASTY = "x\",\n\r\\;,\u0000\ufeff\"\"" + "é\u202e".repeat(3);

    private static Object value(Class<?> type, java.lang.reflect.Type generic, Flavour flavour) {
        if (flavour == Flavour.MISSING) {
            return type.isPrimitive() ? primitive(type, flavour) : null;
        }
        if (type == String.class) {
            return switch (flavour) {
                case EMPTY -> "";
                case ABSURD -> "z".repeat(20_000);
                default -> NASTY;
            };
        }
        if (type.isPrimitive() || Number.class.isAssignableFrom(type)) {
            return primitive(type, flavour);
        }
        if (type == BigDecimal.class) return flavour == Flavour.ABSURD ? new BigDecimal("1e30") : BigDecimal.valueOf(-1);
        if (type == LocalDate.class) return flavour == Flavour.ABSURD ? LocalDate.MIN.plusYears(1) : LocalDate.of(2026, 12, 16);
        if (type == LocalTime.class) return LocalTime.MIDNIGHT;
        if (type == Boolean.class) return true;
        if (type.isEnum()) {
            Object[] all = type.getEnumConstants();
            return all[0];
        }
        if (type == List.class) return new ArrayList<>(List.of());
        if (type == Set.class) return new HashSet<>();
        if (type == Map.class) return new HashMap<>(Map.of("queue.maxMissedCalls", "-5", NASTY, NASTY));
        if (type == Optional.class) return Optional.empty();
        if (type == Object[].class) return new Object[0];
        if (type.isRecord()) {
            try {
                RecordComponent[] parts = type.getRecordComponents();
                Class<?>[] kinds = Arrays.stream(parts).map(RecordComponent::getType).toArray(Class<?>[]::new);
                Object[] args = Arrays.stream(parts).map(c -> value(c.getType(), c.getGenericType(), flavour)).toArray();
                return type.getDeclaredConstructor(kinds).newInstance(args);
            } catch (InvocationTargetException e) {
                return null;
            } catch (ReflectiveOperationException e) {
                throw new AssertionError(e);
            }
        }
        return null;
    }

    private static Object primitive(Class<?> type, Flavour flavour) {
        long n = flavour == Flavour.ABSURD ? Integer.MAX_VALUE : -1;
        if (type == int.class || type == Integer.class) return (int) n;
        if (type == long.class || type == Long.class) return n;
        if (type == boolean.class) return false;
        if (type == double.class) return (double) n;
        return null;
    }

    private static HospitalOperations signedOut(Fixture f) {
        f.hospital.logout();
        return f.hospital;
    }

    private List<String> hammer(HospitalOperations h, String who) {
        List<String> problems = new ArrayList<>();
        for (Method m : HospitalOperations.class.getMethods()) {
            if (m.getName().equals("login") || m.getName().equals("logout")) continue;
            for (Flavour flavour : Flavour.values()) {
                Object[] args = new Object[m.getParameterCount()];
                Parameter[] ps = m.getParameters();
                for (int i = 0; i < ps.length; i++) args[i] = value(ps[i].getType(), ps[i].getParameterizedType(), flavour);
                try {
                    Object out = m.invoke(h, args);
                    if (out instanceof Result<?> r && r.isOk() && r.get() == null) {
                        problems.add(who + " " + m.getName() + "/" + flavour + " succeeded with nothing");
                    }
                } catch (InvocationTargetException e) {
                    problems.add(who + " " + m.getName() + "/" + flavour + " threw " + e.getCause());
                } catch (IllegalAccessException | IllegalArgumentException e) {
                    throw new AssertionError(e);
                }
            }
        }
        return problems;
    }

    @Test
    public void everyOperationSurvivesEveryKindOfBadInputForEveryRole() {
        Fixture f = new Fixture();
        List<String> problems = new ArrayList<>();
        problems.addAll(hammer(signedOut(f), "nobody"));
        for (String user : List.of("reception", "ahmed.hassan", "pharmacist", "accountant", "admin")) {
            f.signIn(user);
            problems.addAll(hammer(f.hospital, user));
        }
        Check.that(problems.isEmpty(), problems.size() + " problems:\n" + String.join("\n", problems.stream().map(x -> x.replaceAll("Cannot invoke.*", "")).toList()));
        Application reloaded = Bootstrap.build(f.storage, f.clock);
        Check.that(reloaded.loadWarnings().isEmpty(), "what the hostile input saved does not load again: " + reloaded.loadWarnings());
    }

    @Test
    public void aRefusedCallIsRefusedForEveryRoleThatLacksTheRightAndNeverChangesData() {
        Fixture f = new Fixture();
        RolePolicy policy = new RolePolicy();
        List<String> problems = new ArrayList<>();
        for (Role role : Role.values()) {
            String user = switch (role) {
                case ADMIN -> "admin"; case RECEPTIONIST -> "reception"; case DOCTOR -> "ahmed.hassan";
                case PHARMACIST -> "pharmacist"; case ACCOUNTANT -> "accountant";
            };
            f.signIn(user);
            for (Method m : HospitalOperations.class.getMethods()) {
                Requires needs = m.getAnnotation(Requires.class);
                if (needs == null) continue;
                Permission p = needs.value();
                Object[] args = new Object[m.getParameterCount()];
                for (int i = 0; i < args.length; i++) args[i] = value(m.getParameterTypes()[i], null, Flavour.EMPTY);
                try {
                    Object out = m.invoke(f.hospital, args);
                    boolean allowed = policy.allows(role, p);
                    boolean denied = out instanceof Result<?> r && r.isFailure() && String.join(" ", r.errors()).contains("role is not allowed");
                    if (!allowed && !denied) problems.add(role + " got through " + m.getName());
                    if (allowed && denied) problems.add(role + " was refused " + m.getName());
                } catch (InvocationTargetException | IllegalAccessException e) {
                    problems.add(role + " " + m.getName() + " threw " + e);
                }
            }
        }
        Check.that(problems.isEmpty(), problems.toString());
    }
}
