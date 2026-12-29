package com.example.demo;

import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class NavigationModelAdvice {
    @ModelAttribute("menuItems")
    List<NavigationItem> menuItems(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) return List.of();
        String role = authentication.getAuthorities().stream()
                .map(authority -> authority.getAuthority())
                .filter(authority -> authority.startsWith("ROLE_"))
                .map(authority -> authority.substring(5))
                .findFirst().orElse("");
        return switch (role) {
            case "REQUIREMENTS_ENGINEER" -> List.of(new NavigationItem("Anforderungen", "/requirements"));
            case "TEST_DESIGNER" -> List.of(new NavigationItem("Anforderungen", "/requirements"),
                    new NavigationItem("Testfälle", "/test-cases"));
            case "TEST_MANAGER" -> List.of(new NavigationItem("Testfälle", "/test-cases"),
                    new NavigationItem("Testläufe", "/test-runs"));
            case "TESTER" -> List.of(new NavigationItem("Testdurchführung", "/execution"));
            case "ADMIN" -> List.of(new NavigationItem("Anforderungen", "/requirements"),
                    new NavigationItem("Testfälle", "/test-cases"), new NavigationItem("Testläufe", "/test-runs"),
                    new NavigationItem("Testdurchführung", "/execution"));
            default -> List.of();
        };
    }
}
