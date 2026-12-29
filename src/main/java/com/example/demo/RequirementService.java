package com.example.demo;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RequirementService {
    private final RequirementRepository requirements;
    private final AccountRepository accounts;

    public RequirementService(RequirementRepository requirements, AccountRepository accounts) {
        this.requirements = requirements;
        this.accounts = accounts;
    }

    @Transactional(readOnly = true)
    public List<Requirement> search(String query, String assignmentFilter) {
        Specification<Requirement> specification = (root, criteriaQuery, builder) -> builder.conjunction();
        if (query != null && !query.isBlank()) {
            String pattern = "%" + query.trim().toLowerCase() + "%";
            specification = specification.and((root, criteriaQuery, builder) -> builder.or(
                    builder.like(builder.lower(root.get("title")), pattern),
                    builder.like(builder.lower(root.get("description")), pattern)));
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
        return requirements.findAll(specification,
                org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "createdAt"));
    }

    @Transactional
    public Requirement create(String username, String title, String description, Long assignedToId) {
        Account creator = accounts.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("Logged-in account was not found."));
        Account assignee = null;
        if (assignedToId != null) {
            assignee = accounts.findById(assignedToId)
                    .filter(account -> account.getRole() == Role.REQUIREMENTS_ENGINEER)
                    .orElseThrow(() -> new IllegalArgumentException("Assignee must be a Requirements Engineer."));
        }
        return requirements.save(new Requirement(creator, assignee, title.trim(),
                description == null || description.isBlank() ? null : description.trim(), LocalDateTime.now()));
    }

    @Transactional(readOnly = true)
    public Requirement findById(Long id) {
        return requirements.findById(id).orElseThrow(() -> new IllegalArgumentException("Requirement was not found."));
    }

    @Transactional
    public Requirement update(Long id, String title, String description, Long assignedToId) {
        Requirement requirement = requirements.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Requirement was not found."));
        Account assignee = null;
        if (assignedToId != null) {
            assignee = accounts.findById(assignedToId)
                    .filter(account -> account.getRole() == Role.REQUIREMENTS_ENGINEER)
                    .orElseThrow(() -> new IllegalArgumentException("Assignee must be a Requirements Engineer."));
        }
        requirement.update(assignee, title.trim(),
                description == null || description.isBlank() ? null : description.trim());
        return requirement;
    }
}
