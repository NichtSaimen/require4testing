package com.example.demo;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@Configuration
public class SecurityConfig {
    @Bean
    PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }

    @Bean
    UserDetailsService userDetailsService(AccountRepository accounts) {
        return username -> accounts.findByUsername(username)
                .map(account -> User.withUsername(account.getUsername())
                        .password(account.getPasswordHash())
                        .roles(account.getRole().name()).build())
                .orElseThrow(() -> new UsernameNotFoundException("Unknown user"));
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/login", "/signup", "/error", "/css/**", "/js/**", "/images/**", "/favicon.ico").permitAll()
                        .requestMatchers(HttpMethod.POST, "/requirements", "/requirements/**").hasAnyRole("REQUIREMENTS_ENGINEER", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/test-cases/*/assignment").hasAnyRole("TEST_MANAGER", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/test-cases", "/test-cases/**").hasAnyRole("TEST_DESIGNER", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/test-runs", "/test-runs/**").hasAnyRole("TEST_MANAGER", "ADMIN")
                        .requestMatchers("/requirements").hasAnyRole("REQUIREMENTS_ENGINEER", "TEST_DESIGNER", "ADMIN")
                        .requestMatchers("/test-cases").hasAnyRole("TEST_DESIGNER", "TEST_MANAGER", "ADMIN")
                        .requestMatchers("/test-runs").hasAnyRole("TEST_MANAGER", "ADMIN")
                        .requestMatchers("/execution").hasAnyRole("TESTER", "ADMIN")
                        .anyRequest().authenticated())
                .formLogin(form -> form.loginPage("/login").defaultSuccessUrl("/", false).permitAll())
                .logout(logout -> logout.logoutSuccessUrl("/login?logout").permitAll())
                .build();
    }
}




