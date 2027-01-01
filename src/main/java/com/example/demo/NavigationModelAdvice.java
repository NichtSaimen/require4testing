package com.example.demo;

import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class NavigationModelAdvice {
    @ModelAttribute("isLoggedIn")
    boolean isLoggedIn(Authentication authentication) {
        return authentication != null && authentication.isAuthenticated()
                && !"anonymousUser".equals(authentication.getPrincipal());
    }

    @ModelAttribute("canEditTestCases")
    boolean canEditTestCases(Authentication authentication) {
        return hasRole(authentication, "TEST_DESIGNER") || hasRole(authentication, "ADMIN");
    }

    @ModelAttribute("canAssignTestCases")
    boolean canAssignTestCases(Authentication authentication) {
        return hasRole(authentication, "TEST_MANAGER") || hasRole(authentication, "ADMIN");
    }

    @ModelAttribute("menuItems")
    List<NavigationItem> menuItems(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) return List.of();
        String role = authentication.getAuthorities().stream()
                .map(authority -> authority.getAuthority())
                .filter(authority -> authority.startsWith("ROLE_"))
                .map(authority -> authority.substring(5))
                .findFirst().orElse("");
        return switch (role) {
            case "REQUIREMENTS_ENGINEER" -> List.of(new NavigationItem("Anforderungen", "/requirements"));
            case "TEST_DESIGNER" -> List.of(new NavigationItem("Anforderungen", "/requirements"),
                    new NavigationItem("Testf\u00e4lle", "/test-cases"));
            case "TEST_MANAGER" -> List.of(new NavigationItem("Testf\u00e4lle", "/test-cases"),
                    new NavigationItem("Testl\u00e4ufe", "/test-runs"));
            case "TESTER" -> List.of(new NavigationItem("Testdurchf\u00fchrung", "/execution"));
            case "ADMIN" -> List.of(new NavigationItem("Anforderungen", "/requirements"),
                    new NavigationItem("Testf\u00e4lle", "/test-cases"),
                    new NavigationItem("Testl\u00e4ufe", "/test-runs"),
                    new NavigationItem("Testdurchf\u00fchrung", "/execution"));
            default -> List.of();
        };
    }

    private boolean hasRole(Authentication authentication, String role) {
        return authentication != null && authentication.isAuthenticated()
                && authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_" + role));
    }
}
