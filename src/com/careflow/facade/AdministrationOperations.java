package com.careflow.facade;

import com.careflow.dto.UserForm;
import com.careflow.model.User;
import com.careflow.security.Permission;
import com.careflow.security.Requires;
import com.careflow.util.Result;
import java.util.List;
import java.util.Map;

/** User accounts and system settings. */
public interface AdministrationOperations {

    @Requires(Permission.USERS_MANAGE)
    Result<List<User>> users();

    @Requires(Permission.USERS_MANAGE)
    Result<User> createUser(UserForm form);

    @Requires(Permission.USERS_MANAGE)
    Result<User> updateUser(String userId, UserForm form);

    @Requires(Permission.USERS_MANAGE)
    Result<User> setUserActive(String userId, boolean active);

    @Requires(Permission.SETTINGS_MANAGE)
    Result<Map<String, String>> settings();

    @Requires(Permission.SETTINGS_MANAGE)
    Result<Map<String, String>> updateSettings(Map<String, String> changes);
}
