package com.example.demo;

import java.util.List;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TestCaseService {
    private final TestCaseRepository testCases;
    private final RequirementRepository requirements;
    private final AccountRepository accounts;

    public TestCaseService(TestCaseRepository testCases, RequirementRepository requirements, AccountRepository accounts) {
        this.testCases = testCases;
        this.requirements = requirements;
        this.accounts = accounts;
    }

    @Transactional(readOnly = true)
    public List<TestCase> search(String query, Long requirementId, String assignmentFilter) {
        Specification<TestCase> specification = (root, criteriaQuery, builder) -> builder.conjunction();
        if (query != null && !query.isBlank()) {
            String pattern = "%" + query.trim().toLowerCase() + "%";
            specification = specification.and((root, criteriaQuery, builder) -> builder.or(
                    builder.like(builder.lower(root.get("title")), pattern),
                    builder.like(builder.lower(root.get("steps")), pattern),
                    builder.like(builder.lower(root.get("expectedResult")), pattern)));
        }
        if (requirementId != null) {
            specification = specification.and((root, criteriaQuery, builder) ->
                    builder.equal(root.get("requirement").get("id"), requirementId));
        }
        if ("unassigned".equals(assignmentFilter)) {
            specification = specification.and((root, criteriaQuery, builder) -> builder.isNull(root.get("assignedTo")));
        } else if (assignmentFilter != null && !assignmentFilter.isBlank()) {
            try {
                long assignedToId = Long.parseLong(assignmentFilter);
                specification = specification.and((root, criteriaQuery, builder) ->
                        builder.equal(root.get("assignedTo").get("id"), assignedToId));
            } catch (NumberFormatException ignored) {
                return List.of();
            }
        }
        return testCases.findAll(specification, Sort.by(Sort.Direction.DESC, "id"));
    }

    @Transactional(readOnly = true)
    public TestCase findById(Long id) {
        return testCases.findById(id).orElseThrow(() -> new IllegalArgumentException("Test case was not found."));
    }

    @Transactional
    public TestCase create(String username, Long requirementId, Long assignedToId,
                           String title, String steps, String expectedResult) {
        Account creator = accounts.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("Logged-in account was not found."));
        Requirement requirement = findRequirement(requirementId);
        Account assignee = findAssignee(assignedToId);
        return testCases.save(new TestCase(requirement, creator, assignee, title.trim(),
                normalize(steps), normalize(expectedResult)));
    }

    @Transactional
    public TestCase update(Long id, Long requirementId, Long assignedToId,
                           String title, String steps, String expectedResult) {
        TestCase testCase = testCases.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Test case was not found."));
        testCase.update(findRequirement(requirementId), findAssignee(assignedToId), title.trim(),
                normalize(steps), normalize(expectedResult));
        return testCase;
    }

    private Requirement findRequirement(Long id) {
        return requirements.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Select an existing requirement."));
    }

    private Account findAssignee(Long id) {
        if (id == null) return null;
        return accounts.findById(id)
                .filter(account -> account.getRole() == Role.TEST_DESIGNER)
                .orElseThrow(() -> new IllegalArgumentException("Assignee must be a Test Designer."));
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    @Transactional
    public TestCase assignTester(Long testCaseId, Long testerId) {
        TestCase testCase = testCases.findById(testCaseId)
                .orElseThrow(() -> new IllegalArgumentException("Test case was not found."));
        Account tester = null;
        if (testerId != null) {
            tester = accounts.findById(testerId)
                    .filter(account -> account.getRole() == Role.TESTER)
                    .orElseThrow(() -> new IllegalArgumentException("Assignee must be a Tester."));
        }
        testCase.assignTo(tester);
        return testCase;
    }
}
