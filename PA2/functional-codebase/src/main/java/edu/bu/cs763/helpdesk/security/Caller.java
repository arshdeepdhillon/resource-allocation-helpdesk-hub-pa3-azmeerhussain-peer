/*
 * ==============================================================================
 * Tool: GitHub Copilot CLI / Auto
 * Prompt Summary: Derive caller identity and roles only from verified JWT.
 * AI Contribution: 100% AI / 0% human
 * Human Modifications: None
 * Verification: Row-level authorization integration tests
 * Confidence: High
 * ==============================================================================
 */
package edu.bu.cs763.helpdesk.security;

import java.util.Collection;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

public final class Caller {
    private Caller() {}

    public static String sub(Authentication authentication) {
        if (authentication == null) {
            throw new ForbiddenException("Authentication required");
        }
        if (authentication.getPrincipal() instanceof Jwt jwt) {
            String sub = jwt.getSubject();
            if (sub == null || sub.isBlank()) {
                throw new ForbiddenException("JWT subject is required");
            }
            return sub;
        }
        throw new ForbiddenException("Verified JWT required");
    }

    public static boolean hasRole(Authentication authentication, String role) {
        if (authentication == null) {
            return false;
        }
        return authentication.getAuthorities().stream()
            .map(GrantedAuthority::getAuthority)
            .anyMatch(authority -> authority.equals("ROLE_" + role));
    }

    public static boolean isAdmin(Authentication authentication) {
        return hasRole(authentication, "admin");
    }

    public static boolean isFaculty(Authentication authentication) {
        return hasRole(authentication, "faculty_instructor");
    }
}
