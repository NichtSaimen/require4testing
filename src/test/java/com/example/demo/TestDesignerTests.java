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
        "spring.datasource.url=jdbc:h2:mem:test-designer-tests",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class TestDesignerTests {
    @Autowired private WebApplicationContext context;
    @Autowired private AccountRepository accounts;
    @Autowired private RequirementRepository requirements;
    @Autowired private TestCaseRepository testCases;
    private MockMvc mvc;
    private Account creator;
    private Account assignee;
    private Account requirementEngineer;
    private Requirement requirement;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(SecurityMockMvcConfigurers.springSecurity()).build();
        testCases.deleteAll();
        requirements.deleteAll();
        accounts.deleteAll();
        creator = accounts.saveAndFlush(new Account("test-designer", "hash", "Taylor Designer", Role.TEST_DESIGNER));
        assignee = accounts.saveAndFlush(new Account("designer-assignee", "hash", "Dana Designer", Role.TEST_DESIGNER));
        requirementEngineer = accounts.saveAndFlush(
                new Account("requirement-engineer", "hash", "Rita Engineer", Role.REQUIREMENTS_ENGINEER));
        requirement = requirements.saveAndFlush(new Requirement(requirementEngineer, null,
                "Login", "Users can sign in", java.time.LocalDateTime.now()));
    }

    @Test
    void listsTestCasesAndFiltersByTextRequirementAndAssignment() throws Exception {
        testCases.saveAndFlush(new TestCase(requirement, creator, assignee,
                "Valid login", "Enter correct credentials", "Dashboard is shown"));
        testCases.saveAndFlush(new TestCase(requirement, creator, null,
                "Invalid login", "Enter wrong password", "Error is shown"));

        mvc.perform(get("/test-cases").with(user(creator.getUsername()).roles("TEST_DESIGNER"))
                        .param("q", "dashboard"))
                .andExpect(status().isOk())
                .andExpect(view().name("test-cases"))
                .andExpect(model().attribute("testCases", hasSize(1)));

        mvc.perform(get("/test-cases").with(user(creator.getUsername()).roles("TEST_DESIGNER"))
                        .param("requirementId", requirement.getId().toString())
                        .param("assignmentFilter", "unassigned"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("testCases", hasSize(1)));

        mvc.perform(get("/test-cases").with(user(creator.getUsername()).roles("TEST_DESIGNER")))
                .andExpect(status().isOk())
                .andExpect(model().attribute("testCases", hasSize(2)));
    }

    @Test
    void createsTestCaseWithCurrentUserAndSelectedRequirement() throws Exception {
        mvc.perform(post("/test-cases").with(user(creator.getUsername()).roles("TEST_DESIGNER")).with(csrf())
                        .param("requirementId", requirement.getId().toString())
                        .param("assignedTo", assignee.getId().toString())
                        .param("title", "Successful login")
                        .param("steps", "Open login page and submit valid credentials")
                        .param("expectedResult", "The dashboard is displayed"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/test-cases"));

        TestCase saved = testCases.findAll().getFirst();
        assertEquals(requirement.getId(), saved.getRequirement().getId());
        assertEquals(creator.getId(), saved.getCreatedBy().getId());
        assertEquals(assignee.getId(), saved.getAssignedTo().getId());
        assertEquals("Successful login", saved.getTitle());
        assertEquals("Open login page and submit valid credentials", saved.getSteps());
        assertEquals("The dashboard is displayed", saved.getExpectedResult());
    }

    @Test
    void rejectsAssignmentToUserWhoIsNotTestDesigner() throws Exception {
        mvc.perform(post("/test-cases").with(user(creator.getUsername()).roles("TEST_DESIGNER")).with(csrf())
                        .param("requirementId", requirement.getId().toString())
                        .param("assignedTo", requirementEngineer.getId().toString())
                        .param("title", "Invalid assignment"))
                .andExpect(status().is3xxRedirection());

        assertTrue(testCases.findAll().isEmpty());
    }

    @Test
    void editsSelectedTestCaseAndKeepsOriginalCreator() throws Exception {
        TestCase original = testCases.saveAndFlush(new TestCase(requirement, creator, null,
                "Old test", "Old steps", "Old result"));

        mvc.perform(get("/test-cases").with(user(creator.getUsername()).roles("TEST_DESIGNER"))
                        .param("edit", original.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("editingTestCase"));

        mvc.perform(post("/test-cases/" + original.getId())
                        .with(user(creator.getUsername()).roles("TEST_DESIGNER")).with(csrf())
                        .param("requirementId", requirement.getId().toString())
                        .param("assignedTo", assignee.getId().toString())
                        .param("title", "Updated test")
                        .param("steps", "Updated steps")
                        .param("expectedResult", "Updated result"))
                .andExpect(status().is3xxRedirection());

        TestCase updated = testCases.findById(original.getId()).orElseThrow();
        assertEquals("Updated test", updated.getTitle());
        assertEquals("Updated steps", updated.getSteps());
        assertEquals("Updated result", updated.getExpectedResult());
        assertEquals(creator.getId(), updated.getCreatedBy().getId());
        assertEquals(assignee.getId(), updated.getAssignedTo().getId());
    }

    @Test
    void onlyTestDesignerOrAdminCanCreateTestCases() throws Exception {
        mvc.perform(post("/test-cases").with(user("tester").roles("TESTER")).with(csrf())
                        .param("requirementId", requirement.getId().toString())
                        .param("title", "Forbidden"))
                .andExpect(status().isForbidden());

        assertTrue(testCases.findAll().isEmpty());
    }
}

