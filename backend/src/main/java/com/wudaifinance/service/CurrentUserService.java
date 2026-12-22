package com.wudaifinance.service;

import com.wudaifinance.entity.AppUser;
import com.wudaifinance.repository.AppUserRepository;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Resolves the owner of a request from the authenticated principal (JWT subject = user id).
 * Ownership must never come from client-supplied identifiers.
 */
@Service
public class CurrentUserService {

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
        return userRepository.findWithRolesById(currentUserId())
                .orElseThrow(() -> new BadCredentialsException("User no longer exists"));
    }

    public long currentUserId() {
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
