package com.example.demo;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.junit.jupiter.api.BeforeEach;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:login-tests",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.security.user.password=test-password"
})
class RequirementsTests {
    @Autowired
    private WebApplicationContext context;

    private MockMvc mvc;
    @Autowired private AccountRepository accounts;
    @Autowired private org.springframework.security.crypto.password.PasswordEncoder encoder;

    @BeforeEach
    void setUp() {
        accounts.deleteAll();
        accounts.saveAndFlush(new Account("login-test-user", encoder.encode("test-password"), "Login Test User", Role.TESTER));
        mvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(SecurityMockMvcConfigurers.springSecurity()).build();
    }

    @Test
    void loginPageIsPublic() throws Exception {
        mvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("login"))
                .andExpect(unauthenticated());
    }

    @Test
    void anonymousVisitorIsRedirectedToLogin() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void validCredentialsAuthenticate() throws Exception {
        mvc.perform(formLogin().user("login-test-user").password("test-password"))
                .andExpect(authenticated().withUsername("login-test-user"))
                .andExpect(redirectedUrl("/"));
    }

    @Test
    void invalidCredentialsAreRejected() throws Exception {
        mvc.perform(formLogin().user("login-test-user").password("wrong-password"))
                .andExpect(unauthenticated())
                .andExpect(redirectedUrl("/login?error"));
    }

    @Test
    void authenticatedVisitorSeesTheirName() throws Exception {
        mvc.perform(get("/").with(user("rita")))
                .andExpect(status().isOk())
                .andExpect(view().name("home"))
                .andExpect(model().attribute("username", "rita"));
    }

    @Test
    void logoutSignsUserOut() throws Exception {
        mvc.perform(post("/logout").with(user("rita")).with(csrf()))
                .andExpect(unauthenticated())
                .andExpect(redirectedUrl("/login?logout"));
    }

    @Test
    void loginRequiresCsrfToken() throws Exception {
        mvc.perform(post("/login").param("username", "login-test-user").param("fullName", "Existing User").param("role", "TESTER")
                        .param("password", "test-password"))
                .andExpect(status().isForbidden())
                .andExpect(unauthenticated());
    }

    @Test
    void logoutRequiresCsrfToken() throws Exception {
        mvc.perform(post("/logout").with(user("rita")))
                .andExpect(status().isForbidden());
    }
    @Test
    void signupCreatesAccountThatCanLogin() throws Exception {
        mvc.perform(get("/signup")).andExpect(status().isOk());
        mvc.perform(post("/signup").with(csrf()).param("username", "newuser").param("fullName", "New User").param("role", "TESTER")
                .param("password", "long-test-password").param("confirmPassword", "long-test-password"))
                .andExpect(redirectedUrl("/login?registered"));
        org.junit.jupiter.api.Assertions.assertNotEquals("long-test-password",
                accounts.findByUsername("newuser").orElseThrow().getPasswordHash());
        mvc.perform(formLogin().user("newuser").password("long-test-password"))
                .andExpect(authenticated().withUsername("newuser"));
    }

    @Test
    void duplicateUsernameDoesNotReplacePassword() throws Exception {
        mvc.perform(post("/signup").with(csrf()).param("username", "login-test-user").param("fullName", "Existing User").param("role", "TESTER")
                .param("password", "replacement-password").param("confirmPassword", "replacement-password"))
                .andExpect(view().name("signup")).andExpect(model().attributeExists("error"));
        mvc.perform(formLogin().user("login-test-user").password("test-password"))
                .andExpect(authenticated());
    }

    @Test
    void invalidSignupDoesNotCreateAccount() throws Exception {
        mvc.perform(post("/signup").with(csrf()).param("username", "newuser").param("fullName", "New User").param("role", "TESTER")
                .param("password", "short").param("confirmPassword", "different"))
                .andExpect(view().name("signup")).andExpect(model().attributeExists("error"));
        org.junit.jupiter.api.Assertions.assertFalse(accounts.existsByUsername("newuser"));
    }

    @Test
    void signupRequiresCsrf() throws Exception {
        mvc.perform(post("/signup").param("username", "newuser").param("fullName", "New User").param("role", "TESTER")
                .param("password", "long-test-password").param("confirmPassword", "long-test-password"))
                .andExpect(status().isForbidden());
        org.junit.jupiter.api.Assertions.assertFalse(accounts.existsByUsername("newuser"));
    }

    @Test
    void roleNavigationAndPageAccessMatchEachPublicRole() throws Exception {
        assertRoleNavigation("REQUIREMENTS_ENGINEER",
                new String[] {"Anforderungen"},
                new String[] {"Testf\u00e4lle", "Testl\u00e4ufe", "Testdurchf\u00fchrung"},
                new String[] {"/requirements"},
                new String[] {"/test-cases", "/test-runs", "/execution"});

        assertRoleNavigation("TEST_DESIGNER",
                new String[] {"Anforderungen", "Testf\u00e4lle"},
                new String[] {"Testl\u00e4ufe", "Testdurchf\u00fchrung"},
                new String[] {"/requirements", "/test-cases"},
                new String[] {"/test-runs", "/execution"});

        assertRoleNavigation("TEST_MANAGER",
                new String[] {"Testf\u00e4lle", "Testl\u00e4ufe"},
                new String[] {"Anforderungen", "Testdurchf\u00fchrung"},
                new String[] {"/test-cases", "/test-runs"},
                new String[] {"/requirements", "/execution"});

        assertRoleNavigation("TESTER",
                new String[] {"Testdurchf\u00fchrung"},
                new String[] {"Anforderungen", "Testf\u00e4lle", "Testl\u00e4ufe"},
                new String[] {"/execution"},
                new String[] {"/requirements", "/test-cases", "/test-runs"});

        assertRoleNavigation("ADMIN",
                new String[] {"Anforderungen", "Testf\u00e4lle", "Testl\u00e4ufe", "Testdurchf\u00fchrung"},
                new String[] {},
                new String[] {"/requirements", "/test-cases", "/test-runs", "/execution"},
                new String[] {});
    }

    private void assertRoleNavigation(String role, String[] visibleLabels, String[] hiddenLabels,
                                      String[] allowedPages, String[] forbiddenPages) throws Exception {
        var principal = user("role-test-user").roles(role);

        var homeResult = mvc.perform(get("/").with(principal))
                .andExpect(status().isOk())
                .andReturn();
        String html = homeResult.getResponse().getContentAsString();
        for (String label : visibleLabels) {
            org.junit.jupiter.api.Assertions.assertTrue(html.contains(">" + label + "</a>"),
                    role + " should see the " + label + " tab");
        }
        for (String label : hiddenLabels) {
            org.junit.jupiter.api.Assertions.assertFalse(html.contains(">" + label + "</a>"),
                    role + " should not see the " + label + " tab");
        }
        for (String page : allowedPages) {
            mvc.perform(get(page).with(principal)).andExpect(status().isOk());
        }
        for (String page : forbiddenPages) {
            mvc.perform(get(page).with(principal)).andExpect(status().isForbidden());
        }
    }
}

