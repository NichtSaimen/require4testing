package com.example.demo;

import java.security.Principal;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class TestRunController {
    private final TestRunService service;
    private final TestCaseRepository testCases;
    private final AccountRepository accounts;

    public TestRunController(TestRunService service, TestCaseRepository testCases, AccountRepository accounts) {
        this.service = service;
        this.testCases = testCases;
        this.accounts = accounts;
    }

    @GetMapping("/test-runs")
    String list(@RequestParam(required = false) String q,
                @RequestParam(required = false) Long edit,
                Model model) {
        model.addAttribute("testRunRows", service.search(q));
        model.addAttribute("existingTestCases", testCases.findAll(Sort.by(Sort.Direction.ASC, "title")));
        model.addAttribute("testers", accounts.findAllByRoleOrderByFullNameAsc(Role.TESTER));
        model.addAttribute("q", q);
        model.addAttribute("editingTestRun", edit == null ? null : service.findById(edit));
        model.addAttribute("editingCaseIds", edit == null ? List.of() : service.caseIds(edit));
        return "test-runs";
    }

    @PostMapping("/test-runs")
    String create(@RequestParam String name, @RequestParam(required = false) Long testerId,
                  @RequestParam(required = false) List<Long> testCaseIds, Principal principal,
                  RedirectAttributes redirectAttributes) {
        try {
            validateName(name);
            service.create(principal.getName(), name, testerId, testCaseIds);
            redirectAttributes.addFlashAttribute("success", "Testlauf wurde angelegt.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/test-runs";
    }

    @PostMapping("/test-runs/{id}")
    String update(@PathVariable Long id, @RequestParam String name,
                  @RequestParam(required = false) Long testerId,
                  @RequestParam(required = false) List<Long> testCaseIds,
                  RedirectAttributes redirectAttributes) {
        try {
            validateName(name);
            service.update(id, name, testerId, testCaseIds);
            redirectAttributes.addFlashAttribute("success", "Testlauf wurde aktualisiert.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/test-runs";
    }

    private void validateName(String name) {
        if (name == null || name.isBlank() || name.trim().length() > 255) {
            throw new IllegalArgumentException("Name ist erforderlich und darf maximal 255 Zeichen lang sein.");
        }
    }
}
