package com.example.demo;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:test-manager-tests",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class TestManagerTests {
    @Autowired private WebApplicationContext context;
    @Autowired private AccountRepository accounts;
    @Autowired private RequirementRepository requirements;
    @Autowired private TestCaseRepository testCases;
    @Autowired private TestRunRepository testRuns;
    @Autowired private TestExecutionRepository executions;
    private MockMvc mvc;
    private Account manager;
    private Account tester;
    private Account otherTester;
    private Account designer;
    private Requirement requirement;
    private TestCase firstCase;
    private TestCase secondCase;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(SecurityMockMvcConfigurers.springSecurity()).build();
        executions.deleteAll();
        testRuns.deleteAll();
        testCases.deleteAll();
        requirements.deleteAll();
        accounts.deleteAll();

        manager = accounts.saveAndFlush(new Account("manager", "hash", "Morgan Manager", Role.TEST_MANAGER));
        tester = accounts.saveAndFlush(new Account("tester-one", "hash", "Terry Tester", Role.TESTER));
        otherTester = accounts.saveAndFlush(new Account("tester-two", "hash", "Toni Tester", Role.TESTER));
        designer = accounts.saveAndFlush(new Account("designer", "hash", "Drew Designer", Role.TEST_DESIGNER));
        requirement = requirements.saveAndFlush(new Requirement(designer, null,
                "Login", "Users can sign in", java.time.LocalDateTime.now()));
        firstCase = testCases.saveAndFlush(new TestCase(requirement, designer, designer,
                "Valid login", "Submit valid credentials", "Dashboard appears"));
        secondCase = testCases.saveAndFlush(new TestCase(requirement, designer, null,
                "Invalid login", "Submit invalid credentials", "Error appears"));
    }

    @Test
    void managerCanAssignExistingTesterToExistingTestCase() throws Exception {
        mvc.perform(post("/test-cases/" + firstCase.getId() + "/assignment")
                        .with(user(manager.getUsername()).roles("TEST_MANAGER")).with(csrf())
                        .param("testerId", tester.getId().toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/test-runs"));

        assertEquals(tester.getId(), testCases.findById(firstCase.getId()).orElseThrow().getAssignedTo().getId());
    }

    @Test
    void managerCanClearTestCaseAssignment() throws Exception {
        mvc.perform(post("/test-cases/" + firstCase.getId() + "/assignment")
                        .with(user(manager.getUsername()).roles("TEST_MANAGER")).with(csrf())
                        .param("testerId", ""))
                .andExpect(status().is3xxRedirection());

        assertNull(testCases.findById(firstCase.getId()).orElseThrow().getAssignedTo());
    }

    @Test
    void testRunListCanBeFilteredByName() throws Exception {
        testRuns.saveAndFlush(new TestRun(manager, tester, "Regression suite", java.time.LocalDateTime.now()));
        testRuns.saveAndFlush(new TestRun(manager, otherTester, "Smoke suite", java.time.LocalDateTime.now()));

        mvc.perform(get("/test-runs").with(user(manager.getUsername()).roles("TEST_MANAGER")).param("q", "regression"))
                .andExpect(status().isOk())
                .andExpect(view().name("test-runs"))
                .andExpect(model().attribute("testRunRows", hasSize(1)));
    }

    @Test
    void createsRunWithOnlySelectedExistingCasesAndTester() throws Exception {
        mvc.perform(post("/test-runs").with(user(manager.getUsername()).roles("TEST_MANAGER")).with(csrf())
                        .param("name", "Login regression")
                        .param("testerId", tester.getId().toString())
                        .param("testCaseIds", firstCase.getId().toString(), secondCase.getId().toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/test-runs"));

        TestRun run = testRuns.findAll().getFirst();
        assertEquals(manager.getId(), run.getCreatedBy().getId());
        assertEquals(tester.getId(), run.getTester().getId());
        assertNotNull(run.getCreatedAt());
        var linkedCases = executions.findAllByTestRunId(run.getId());
        assertEquals(2, linkedCases.size());
        assertTrue(linkedCases.stream().allMatch(execution -> "OPEN".equals(execution.getResult())));
    }

    @Test
    void editsRunTesterNameAndCaseSelection() throws Exception {
        TestRun run = testRuns.saveAndFlush(new TestRun(manager, tester, "Old run", java.time.LocalDateTime.now()));
        executions.saveAndFlush(new TestExecution(run, firstCase, "OPEN"));

        mvc.perform(get("/test-runs").with(user(manager.getUsername()).roles("TEST_MANAGER"))
                        .param("edit", run.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("editingTestRun"))
                .andExpect(model().attribute("editingCaseIds", hasSize(1)));

        mvc.perform(post("/test-runs/" + run.getId())
                        .with(user(manager.getUsername()).roles("TEST_MANAGER")).with(csrf())
                        .param("name", "Updated run")
                        .param("testerId", otherTester.getId().toString())
                        .param("testCaseIds", secondCase.getId().toString()))
                .andExpect(status().is3xxRedirection());

        TestRun updated = testRuns.findById(run.getId()).orElseThrow();
        assertEquals("Updated run", updated.getName());
        assertEquals(otherTester.getId(), updated.getTester().getId());
        var linked = executions.findAllByTestRunId(run.getId());
        assertEquals(1, linked.size());
        assertEquals(secondCase.getId(), linked.getFirst().getTestCase().getId());
    }

    @Test
    void nonTesterCannotBeSelectedForRun() throws Exception {
        mvc.perform(post("/test-runs").with(user(manager.getUsername()).roles("TEST_MANAGER")).with(csrf())
                        .param("name", "Invalid run")
                        .param("testerId", designer.getId().toString())
                        .param("testCaseIds", firstCase.getId().toString()))
                .andExpect(status().is3xxRedirection());

        assertTrue(testRuns.findAll().isEmpty());
    }

    @Test
    void onlyTestManagerOrAdminCanAssignTestersAndManageRuns() throws Exception {
        mvc.perform(post("/test-cases/" + firstCase.getId() + "/assignment")
                        .with(user(designer.getUsername()).roles("TEST_DESIGNER")).with(csrf())
                        .param("testerId", tester.getId().toString()))
                .andExpect(status().isForbidden());

        mvc.perform(post("/test-runs").with(user(tester.getUsername()).roles("TESTER")).with(csrf())
                        .param("name", "Forbidden run")
                        .param("testerId", tester.getId().toString())
                        .param("testCaseIds", firstCase.getId().toString()))
                .andExpect(status().isForbidden());

        assertTrue(testRuns.findAll().isEmpty());
    }

    @Test
    void testCaseTabShowsTesterAssignmentsButNotDesignerToolsToManager() throws Exception {
        mvc.perform(get("/test-cases").with(user(manager.getUsername()).roles("TEST_MANAGER")))
                .andExpect(status().isOk())
                .andExpect(view().name("test-cases"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "/test-cases/" + firstCase.getId() + "/assignment")))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("Neuer Testfall"))))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("Erwartetes Ergebnis"))));
    }

    @Test
    void testRunsTabDoesNotContainTesterAssignmentList() throws Exception {
        mvc.perform(get("/test-runs").with(user(manager.getUsername()).roles("TEST_MANAGER")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("/test-cases/" + firstCase.getId() + "/assignment"))));
    }

    @Test
    void managerCannotCreateOrEditTestCases() throws Exception {
        mvc.perform(post("/test-cases").with(user(manager.getUsername()).roles("TEST_MANAGER")).with(csrf())
                        .param("requirementId", requirement.getId().toString())
                        .param("title", "Manager-created case"))
                .andExpect(status().isForbidden());

        mvc.perform(post("/test-cases/" + firstCase.getId())
                        .with(user(manager.getUsername()).roles("TEST_MANAGER")).with(csrf())
                        .param("requirementId", requirement.getId().toString())
                        .param("title", "Manager-edited case"))
                .andExpect(status().isForbidden());

        assertEquals("Valid login", testCases.findById(firstCase.getId()).orElseThrow().getTitle());
        assertEquals(2, testCases.count());
    }
}
