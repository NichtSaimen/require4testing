package com.example.demo;

import java.security.Principal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class LoginController {
    @GetMapping("/login")
    String login() { return "login"; }

    @GetMapping("/")
    String home(Principal principal, Model model) {
        model.addAttribute("username", principal.getName());
        return "home";
    }

    @GetMapping("/requirements")
    String requirements() { return "requirements"; }

    @GetMapping("/test-cases")
    String testCases() { return "test-cases"; }

    @GetMapping("/test-runs")
    String testRuns() { return "test-runs"; }

    @GetMapping("/execution")
    String execution() { return "execution"; }
}
