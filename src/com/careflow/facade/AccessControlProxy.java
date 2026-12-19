package com.careflow.facade;

import com.careflow.util.Messages;
import com.careflow.model.User;
import com.careflow.security.RolePolicy;
import com.careflow.security.Requires;
import com.careflow.security.Session;
import com.careflow.util.Result;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.locks.Lock;

/**
 * Protection Proxy: stands in front of the real facade and checks the caller's
 * rights before any operation runs. The rights are read from the
 * {@link Requires} annotations on {@link HospitalOperations}, so a new
 * operation is protected simply by annotating it; no check is ever repeated
 * inside the services or the screens.
 *
 * <p>It also lets one call at a time through: the data lives in memory tables that are not
 * safe to change from two threads, so several people using the hospital at once take turns.
 */
public final class AccessControlProxy implements InvocationHandler {

    private final Map<Class<?>, Object> areas = new HashMap<>();
    private final Session session;
    private final RolePolicy policy;
    private final Lock oneAtATime;

    private AccessControlProxy(Session session, RolePolicy policy, Lock oneAtATime, Object[] implementations) {
        this.session = session;
        this.policy = policy;
        this.oneAtATime = oneAtATime;
        for (Object implementation : implementations) {
            for (Class<?> area : implementation.getClass().getInterfaces()) {
                areas.put(area, implementation);
            }
        }
    }

    /**
     * @param oneAtATime shared by every session of the same hospital data
     * @param areas one implementation per area interface; a call is routed to the
     *              implementation of the interface that declares the method
     */
    public static HospitalOperations protect(Session session, RolePolicy policy, Lock oneAtATime, Object... areas) {
        return (HospitalOperations) Proxy.newProxyInstance(
                HospitalOperations.class.getClassLoader(),
                new Class<?>[]{HospitalOperations.class},
                new AccessControlProxy(session, policy, oneAtATime, areas));
    }

    @Override
    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
        if (method.getDeclaringClass() == Object.class) {
            return method.invoke(this, args);
        }
        oneAtATime.lock();
        try {
            return checkedCall(method, args);
        } finally {
            oneAtATime.unlock();
        }
    }

    private Object checkedCall(Method method, Object[] args) throws Throwable {
        Requires requirement = method.getAnnotation(Requires.class);
        if (requirement != null) {
            Optional<User> user = session.user();
            if (user.isEmpty()) {
                return Result.fail(Messages.get("access-control-proxy.please-sign-in-first"));
            }
            if (!policy.allows(user.get().role(), requirement.value())) {
                return Result.fail(Messages.get("access-control-proxy.access-denied-the-role-is", user.get().role().label()));
            }
        }
        if (lacksRequiredForm(method, args)) {
            return Result.fail(Messages.get("access-control-proxy.form-missing"));
        }
        try {
            return method.invoke(areas.get(method.getDeclaringClass()), args);
        } catch (InvocationTargetException e) {
            throw e.getCause();
        }
    }

    /** A form (or the settings map) is always required; the other arguments may be null to mean "all" or "default". */
    private static boolean lacksRequiredForm(Method method, Object[] args) {
        Class<?>[] types = method.getParameterTypes();
        for (int i = 0; args != null && i < args.length; i++) {
            boolean form = types[i].getPackageName().equals("com.careflow.dto") || types[i] == Map.class;
            if (form && args[i] == null) {
                return true;
            }
        }
        return false;
    }
}
