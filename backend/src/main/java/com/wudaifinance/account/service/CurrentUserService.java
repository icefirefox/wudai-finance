package com.wudaifinance.account.service;

import com.wudaifinance.account.api.CurrentUser;
import com.wudaifinance.account.entity.AppUser;
import com.wudaifinance.account.repository.AppUserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Resolves the owner of a request from the authenticated principal (JWT subject = user id).
 * Ownership must never come from client-supplied identifiers.
 */
@Service
public class CurrentUserService implements CurrentUser {

    private final AppUserRepository userRepository;

    public CurrentUserService(AppUserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * Returns the authenticated user with roles and permissions loaded. Authentication exceptions
     * propagate to Spring Security, which responds with 401.
     */
    @Transactional
    public AppUser currentUser() {
        return userRepository.findWithRolesById(id())
                .orElseThrow(() -> new BadCredentialsException("User no longer exists"));
    }

    /** 当前用户必须拥有列出的全部操作，否则拒绝。用于防止分配超出自己权限的内容。 */
    public void requireHolds(Collection<String> actionCodes) {
        Set<String> held = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .map(GrantedAuthority::getAuthority).collect(Collectors.toSet());
        if (!held.containsAll(actionCodes)) {
            throw new AccessDeniedException("涉及你自己没有的操作");
        }
    }

    @Override
    public long id() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            throw new AuthenticationCredentialsNotFoundException("No authenticated user");
        }
        try {
            return Long.parseLong(auth.getName());
        } catch (NumberFormatException e) {
            throw new BadCredentialsException("Invalid token subject");
        }
    }
}
