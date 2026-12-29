package com.example.demo;

import java.security.Principal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class RequirementController {
    private final RequirementService service;
    private final AccountRepository accounts;

    public RequirementController(RequirementService service, AccountRepository accounts) {
        this.service = service;
        this.accounts = accounts;
    }

    @GetMapping("/requirements")
    String list(@RequestParam(required = false) String q,
                @RequestParam(required = false) String assignmentFilter,
                @RequestParam(required = false) Long edit,
                Model model) {
        model.addAttribute("requirements", service.search(q, assignmentFilter));
        model.addAttribute("engineers", accounts.findAllByRoleOrderByFullNameAsc(Role.REQUIREMENTS_ENGINEER));
        model.addAttribute("q", q);
        model.addAttribute("assignmentFilter", assignmentFilter);
        model.addAttribute("editingRequirement", edit == null ? null : service.findById(edit));
        return "requirements";
    }

    @PostMapping("/requirements")
    String create(@RequestParam String title, @RequestParam(required = false) String description,
                  @RequestParam(required = false) Long assignedTo, Principal principal,
                  RedirectAttributes redirectAttributes) {
        try {
            validateTitle(title);
            service.create(principal.getName(), title, description, assignedTo);
            redirectAttributes.addFlashAttribute("success", "Anforderung wurde angelegt.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/requirements";
    }

    @PostMapping("/requirements/{id}")
    String update(@PathVariable Long id, @RequestParam String title,
                  @RequestParam(required = false) String description,
                  @RequestParam(required = false) Long assignedTo,
                  RedirectAttributes redirectAttributes) {
        try {
            validateTitle(title);
            service.update(id, title, description, assignedTo);
            redirectAttributes.addFlashAttribute("success", "Anforderung wurde aktualisiert.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/requirements";
    }

    private void validateTitle(String title) {
        if (title == null || title.isBlank() || title.trim().length() > 200) {
            throw new IllegalArgumentException("Title ist erforderlich und darf maximal 200 Zeichen lang sein.");
        }
    }
}
