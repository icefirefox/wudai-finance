package com.wudaifinance.account.security;

import com.wudaifinance.account.entity.AppUser;
import com.wudaifinance.account.repository.AppUserRepository;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/**
 * Turns a verified JWT into an authentication whose authorities are loaded from the database
 * on every request, so role changes and account disabling take effect immediately instead of
 * waiting for the token to expire. The token itself only carries the user id ("sub").
 *
 * <p>Deliberately not a Spring bean: Spring MVC would otherwise register it as a web Converter.
 * Authentication exceptions thrown here are turned into 401 by the resource server filter.
 */
public class DbAuthorityJwtConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private final AppUserRepository userRepository;

    public DbAuthorityJwtConverter(AppUserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        long userId;
        try {
            userId = Long.parseLong(jwt.getSubject());
        } catch (NumberFormatException e) {
            throw new BadCredentialsException("Invalid token subject");
        }
        AppUser user = userRepository.findWithRolesById(userId)
                .orElseThrow(() -> new BadCredentialsException("User no longer exists"));
        if (!user.isEnabled()) {
            throw new DisabledException("Account is disabled");
        }
        return new JwtAuthenticationToken(jwt, UserAuthorities.grantedAuthorities(user), jwt.getSubject());
    }
}
