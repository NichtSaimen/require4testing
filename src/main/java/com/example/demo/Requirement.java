package com.example.demo;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Entity
@Table(name = "requirement")
public class Requirement {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by_id", nullable = false)
    private Account createdBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_to_id")
    private Account assignedTo;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(columnDefinition = "text")
    private String description;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected Requirement() {}

    public Requirement(Account createdBy, Account assignedTo, String title, String description, LocalDateTime createdAt) {
        this.createdBy = createdBy;
        this.assignedTo = assignedTo;
        this.title = title;
        this.description = description;
        this.createdAt = createdAt;
    }

    public void update(Account assignedTo, String title, String description) {
        this.assignedTo = assignedTo;
        this.title = title;
        this.description = description;
    }

    public Long getId() { return id; }
    public Account getCreatedBy() { return createdBy; }
    public Account getAssignedTo() { return assignedTo; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public String getCreatedAtDisplay() { return createdAt.format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")); }
}


