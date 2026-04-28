package com.pigeongate.security;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Convenience accessor for the authenticated admin user. Throws if no JWT
 * principal is present, which guards us against accidentally calling admin
 * services from a public endpoint.
 */
public final class CurrentUser {

    private CurrentUser() {
    }

    public static JwtAuthenticationFilter.AuthenticatedUser require() {
        Object principal = SecurityContextHolder.getContext().getAuthentication() == null
                ? null
                : SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (principal instanceof JwtAuthenticationFilter.AuthenticatedUser user) {
            return user;
        }
        throw new AccessDeniedException("Authentication required");
    }
}
