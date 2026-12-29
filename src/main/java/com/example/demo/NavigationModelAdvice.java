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
                    new NavigationItem("Testf?lle", "/test-cases"));
            case "TEST_MANAGER" -> List.of(new NavigationItem("Testf?lle", "/test-cases"),
                    new NavigationItem("Testl?ufe", "/test-runs"));
            case "TESTER" -> List.of(new NavigationItem("Testdurchf?hrung", "/execution"));
            case "ADMIN" -> List.of(new NavigationItem("Anforderungen", "/requirements"),
                    new NavigationItem("Testf?lle", "/test-cases"), new NavigationItem("Testl?ufe", "/test-runs"),
                    new NavigationItem("Testdurchf?hrung", "/execution"));
            default -> List.of();
        };
    }
}
