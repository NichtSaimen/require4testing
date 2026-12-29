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
        "spring.datasource.url=jdbc:h2:mem:requirements-engineer-tests",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class RequirementsEngineerTests {
    @Autowired private WebApplicationContext context;
    @Autowired private AccountRepository accounts;
    @Autowired private RequirementRepository requirements;
    private MockMvc mvc;
    private Account creator;
    private Account assignee;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(SecurityMockMvcConfigurers.springSecurity()).build();
        requirements.deleteAll();
        accounts.deleteAll();
        creator = accounts.saveAndFlush(new Account("req-engineer", "hash", "Rita Engineer", Role.REQUIREMENTS_ENGINEER));
        assignee = accounts.saveAndFlush(new Account("req-assignee", "hash", "Alex Engineer", Role.REQUIREMENTS_ENGINEER));
        accounts.saveAndFlush(new Account("not-engineer", "hash", "Tina Tester", Role.TESTER));
    }

    @Test
    void listsRequirementsAndFiltersByTextAndAssignment() throws Exception {
        requirements.saveAndFlush(new Requirement(creator, assignee, "Login flow", "Sign in works", java.time.LocalDateTime.now()));
        requirements.saveAndFlush(new Requirement(creator, null, "Export report", "CSV export", java.time.LocalDateTime.now()));

        mvc.perform(get("/requirements").with(user(creator.getUsername()).roles("REQUIREMENTS_ENGINEER"))
                        .param("q", "login"))
                .andExpect(status().isOk())
                .andExpect(view().name("requirements"))
                .andExpect(model().attribute("requirements", hasSize(1)));

        mvc.perform(get("/requirements").with(user(creator.getUsername()).roles("REQUIREMENTS_ENGINEER"))
                        .param("assignmentFilter", "unassigned"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("requirements", hasSize(1)));

        mvc.perform(get("/requirements").with(user(creator.getUsername()).roles("REQUIREMENTS_ENGINEER")))
                .andExpect(status().isOk())
                .andExpect(model().attribute("requirements", hasSize(2)));
    }

    @Test
    void createsRequirementWithCurrentUserAndServerTimestamp() throws Exception {
        mvc.perform(post("/requirements").with(user(creator.getUsername()).roles("REQUIREMENTS_ENGINEER")).with(csrf())
                        .param("title", "New login requirement")
                        .param("description", "User can sign in")
                        .param("assignedTo", assignee.getId().toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/requirements"));

        Requirement saved = requirements.findAll().getFirst();
        assertEquals(creator.getId(), saved.getCreatedBy().getId());
        assertEquals(assignee.getId(), saved.getAssignedTo().getId());
        assertEquals("New login requirement", saved.getTitle());
        assertEquals("User can sign in", saved.getDescription());
        assertNotNull(saved.getCreatedAt());
    }

    @Test
    void rejectsAssignmentToUserWithDifferentRole() throws Exception {
        Account tester = accounts.findByUsername("not-engineer").orElseThrow();

        mvc.perform(post("/requirements").with(user(creator.getUsername()).roles("REQUIREMENTS_ENGINEER")).with(csrf())
                        .param("title", "Invalid assignment")
                        .param("assignedTo", tester.getId().toString()))
                .andExpect(status().is3xxRedirection());

        assertTrue(requirements.findAll().isEmpty());
    }

    @Test
    void editsSelectedRequirementAndKeepsOriginalCreatorAndCreatedAt() throws Exception {
        Requirement original = requirements.saveAndFlush(
                new Requirement(creator, assignee, "Old title", "Old description", java.time.LocalDateTime.now()));

        mvc.perform(get("/requirements").with(user(creator.getUsername()).roles("REQUIREMENTS_ENGINEER"))
                        .param("edit", original.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("editingRequirement"));

        mvc.perform(post("/requirements/" + original.getId())
                        .with(user(creator.getUsername()).roles("REQUIREMENTS_ENGINEER")).with(csrf())
                        .param("title", "Updated title")
                        .param("description", "Updated description"))
                .andExpect(status().is3xxRedirection());

        Requirement updated = requirements.findById(original.getId()).orElseThrow();
        assertEquals("Updated title", updated.getTitle());
        assertEquals("Updated description", updated.getDescription());
        assertNull(updated.getAssignedTo());
        assertEquals(creator.getId(), updated.getCreatedBy().getId());
        assertTrue(java.time.Duration.between(original.getCreatedAt(), updated.getCreatedAt()).abs().toNanos() <= 1_000);
    }

    @Test
    void onlyRequirementEngineerOrAdminCanCreateRequirements() throws Exception {
        mvc.perform(post("/requirements").with(user("test-user").roles("TESTER")).with(csrf())
                        .param("title", "Forbidden"))
                .andExpect(status().isForbidden());
        assertTrue(requirements.findAll().isEmpty());
    }
}

