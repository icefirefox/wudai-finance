package com.wudaifinance.account.security;

import com.wudaifinance.account.entity.AppUser;
import com.wudaifinance.account.entity.Permission;
import com.wudaifinance.account.entity.Role;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.ArrayList;
import java.util.List;

/** Derives role and permission codes from a user's roles. Requires roles and permissions to be loaded. */
public final class UserAuthorities {

    private UserAuthorities() {
    }

    public static List<String> roleCodes(AppUser user) {
        return user.getRoles().stream().map(Role::getCode).sorted().toList();
    }

    public static List<String> permissionCodes(AppUser user) {
        return user.getRoles().stream()
                .flatMap(role -> role.getPermissions().stream())
                .map(Permission::getCode)
                .distinct()
                .sorted()
                .toList();
    }

    /** Permission codes as-is (e.g. "card:write") plus "ROLE_" + role code (e.g. "ROLE_ADMIN"). */
    public static List<GrantedAuthority> grantedAuthorities(AppUser user) {
        List<GrantedAuthority> authorities = new ArrayList<>();
        permissionCodes(user).forEach(code -> authorities.add(new SimpleGrantedAuthority(code)));
        roleCodes(user).forEach(code -> authorities.add(new SimpleGrantedAuthority("ROLE_" + code)));
        return authorities;
    }
}
