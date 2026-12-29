package com.example.demo;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class SignupController {
    private final AccountRepository accounts;
    private final PasswordEncoder encoder;

    public SignupController(AccountRepository accounts, PasswordEncoder encoder) {
        this.accounts = accounts;
        this.encoder = encoder;
    }

    @ModelAttribute("roles")
    Role[] roles() { return new Role[] { Role.REQUIREMENTS_ENGINEER, Role.TEST_DESIGNER, Role.TEST_MANAGER, Role.TESTER }; }

    @GetMapping("/signup")
    String signup() { return "signup"; }

    @PostMapping("/signup")
    String register(@RequestParam(defaultValue = "") String username,
                    @RequestParam(defaultValue = "") String fullName,
                    @RequestParam(defaultValue = "") String password,
                    @RequestParam(defaultValue = "") String confirmPassword,
                    @RequestParam(defaultValue = "") String role, Model model) {
        username = username.trim();
        fullName = fullName.trim();
        Role selectedRole = null;
        try { selectedRole = Role.valueOf(role); } catch (IllegalArgumentException ignored) { }
        String error = null;
        if (!username.matches("[a-zA-Z0-9_]{3,50}")) {
            error = "Use 3-50 letters, numbers or underscores for your username.";
        } else if (fullName.isBlank() || fullName.length() > 255) {
            error = "Enter a full name of at most 255 characters.";
        } else if (password.length() < 12 || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            error = "Use at least 12 characters and at most 72 bytes for your password.";
        } else if (!password.equals(confirmPassword)) {
            error = "Passwords do not match.";
        } else if (selectedRole == null || selectedRole == Role.ADMIN || !Arrays.asList(Role.REQUIREMENTS_ENGINEER, Role.TEST_DESIGNER, Role.TEST_MANAGER, Role.TESTER).contains(selectedRole)) {
            error = "Select a valid role.";
        } else if (accounts.existsByUsername(username)) {
            error = "This username is unavailable.";
        } else {
            try {
                accounts.saveAndFlush(new Account(username, encoder.encode(password), fullName, selectedRole));
                return "redirect:/login?registered";
            } catch (DataIntegrityViolationException exception) {
                error = "This username is unavailable.";
            }
        }
        model.addAttribute("error", error);
        model.addAttribute("username", username);
        model.addAttribute("fullName", fullName);
        model.addAttribute("selectedRole", role);
        return "signup";
    }
}

