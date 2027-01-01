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
public class TestCaseController {
    private final TestCaseService service;
    private final RequirementRepository requirements;
    private final AccountRepository accounts;

    public TestCaseController(TestCaseService service, RequirementRepository requirements, AccountRepository accounts) {
        this.service = service;
        this.requirements = requirements;
        this.accounts = accounts;
    }

    @GetMapping("/test-cases")
    String list(@RequestParam(required = false) String q,
                @RequestParam(required = false) Long requirementId,
                @RequestParam(required = false) String assignmentFilter,
                @RequestParam(required = false) Long edit,
                Model model) {
        model.addAttribute("testCases", service.search(q, requirementId, assignmentFilter));
        model.addAttribute("existingTestCases", service.search(null, null, null));
        model.addAttribute("testers", accounts.findAllByRoleOrderByFullNameAsc(Role.TESTER));
        model.addAttribute("requirements", requirements.findAllByOrderByCreatedAtDesc());
        model.addAttribute("designers", accounts.findAllByRoleOrderByFullNameAsc(Role.TEST_DESIGNER));
        model.addAttribute("q", q);
        model.addAttribute("requirementId", requirementId);
        model.addAttribute("assignmentFilter", assignmentFilter);
        model.addAttribute("editingTestCase", edit == null ? null : service.findById(edit));
        return "test-cases";
    }

    @PostMapping("/test-cases")
    String create(@RequestParam(required = false) Long requirementId,
                  @RequestParam(required = false) Long assignedTo,
                  @RequestParam String title,
                  @RequestParam(required = false) String steps,
                  @RequestParam(required = false) String expectedResult,
                  Principal principal, RedirectAttributes redirectAttributes) {
        try {
            validateTitle(title);
            service.create(principal.getName(), requirementId, assignedTo, title, steps, expectedResult);
            redirectAttributes.addFlashAttribute("success", "Testfall wurde angelegt.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/test-cases";
    }

    @PostMapping("/test-cases/{id}")
    String update(@PathVariable Long id,
                  @RequestParam(required = false) Long requirementId,
                  @RequestParam(required = false) Long assignedTo,
                  @RequestParam String title,
                  @RequestParam(required = false) String steps,
                  @RequestParam(required = false) String expectedResult,
                  RedirectAttributes redirectAttributes) {
        try {
            validateTitle(title);
            service.update(id, requirementId, assignedTo, title, steps, expectedResult);
            redirectAttributes.addFlashAttribute("success", "Testfall wurde aktualisiert.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/test-cases";
    }

    private void validateTitle(String title) {
        if (title == null || title.isBlank() || title.trim().length() > 200) {
            throw new IllegalArgumentException("Titel ist erforderlich und darf maximal 200 Zeichen lang sein.");
        }
    }

    @PostMapping("/test-cases/{id}/assignment")
    String assignTester(@PathVariable Long id, @RequestParam(required = false) Long testerId,
                        RedirectAttributes redirectAttributes) {
        try {
            service.assignTester(id, testerId);
            redirectAttributes.addFlashAttribute("success", "Tester-Zuweisung wurde gespeichert.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/test-runs";
    }
}

