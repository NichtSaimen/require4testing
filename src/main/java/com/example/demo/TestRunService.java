package com.example.demo;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TestRunService {
    private final TestRunRepository testRuns;
    private final TestExecutionRepository executions;
    private final TestCaseRepository testCases;
    private final AccountRepository accounts;

    public TestRunService(TestRunRepository testRuns, TestExecutionRepository executions,
                          TestCaseRepository testCases, AccountRepository accounts) {
        this.testRuns = testRuns;
        this.executions = executions;
        this.testCases = testCases;
        this.accounts = accounts;
    }

    @Transactional(readOnly = true)
    public List<TestRunRow> search(String query) {
        Specification<TestRun> specification = (root, criteriaQuery, builder) -> builder.conjunction();
        if (query != null && !query.isBlank()) {
            String pattern = "%" + query.trim().toLowerCase() + "%";
            specification = specification.and((root, criteriaQuery, builder) ->
                    builder.like(builder.lower(root.get("name")), pattern));
        }
        return testRuns.findAll(specification, Sort.by(Sort.Direction.DESC, "createdAt")).stream()
                .map(run -> new TestRunRow(run, executions.findAllByTestRunId(run.getId()).stream()
                        .map(TestExecution::getTestCase).toList()))
                .toList();
    }

    @Transactional(readOnly = true)
    public TestRun findById(Long id) {
        return testRuns.findById(id).orElseThrow(() -> new IllegalArgumentException("Test run was not found."));
    }

    @Transactional(readOnly = true)
    public List<Long> caseIds(Long runId) {
        return executions.findAllByTestRunId(runId).stream().map(execution -> execution.getTestCase().getId()).toList();
    }

    @Transactional
    public TestRun create(String username, String name, Long testerId, List<Long> caseIds) {
        Account creator = accounts.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("Logged-in account was not found."));
        Account tester = findTester(testerId);
        List<TestCase> selectedCases = findCases(caseIds);
        TestRun run = testRuns.save(new TestRun(creator, tester, name.trim(), LocalDateTime.now()));
        for (TestCase testCase : selectedCases) executions.save(new TestExecution(run, testCase, "OPEN"));
        return run;
    }

    @Transactional
    public TestRun update(Long id, String name, Long testerId, List<Long> caseIds) {
        TestRun run = testRuns.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Test run was not found."));
        Account tester = findTester(testerId);
        List<TestCase> selectedCases = findCases(caseIds);
        run.update(tester, name.trim());

        Set<Long> selectedIds = new HashSet<>(selectedCases.stream().map(TestCase::getId).toList());
        List<TestExecution> existing = executions.findAllByTestRunId(run.getId());
        Set<Long> existingIds = new HashSet<>();
        for (TestExecution execution : existing) {
            Long caseId = execution.getTestCase().getId();
            existingIds.add(caseId);
            if (!selectedIds.contains(caseId)) executions.delete(execution);
        }
        for (TestCase testCase : selectedCases) {
            if (!existingIds.contains(testCase.getId())) executions.save(new TestExecution(run, testCase, "OPEN"));
        }
        return run;
    }

    private Account findTester(Long id) {
        if (id == null) throw new IllegalArgumentException("Select a tester.");
        return accounts.findById(id)
                .filter(account -> account.getRole() == Role.TESTER)
                .orElseThrow(() -> new IllegalArgumentException("Select an existing user with the Tester role."));
    }

    private List<TestCase> findCases(List<Long> ids) {
        if (ids == null || ids.isEmpty()) throw new IllegalArgumentException("Select at least one test case.");
        List<Long> distinctIds = new ArrayList<>(new HashSet<>(ids));
        List<TestCase> selected = testCases.findAllById(distinctIds);
        if (selected.size() != distinctIds.size()) throw new IllegalArgumentException("One or more selected test cases do not exist.");
        return selected;
    }
}
