package com.example.demo;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Entity
@Table(name = "test_run")
public class TestRun {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by_id", nullable = false)
    private Account createdBy;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tester_id", nullable = false)
    private Account tester;

    @Column(nullable = false, length = 255)
    private String name;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected TestRun() {}

    public TestRun(Account createdBy, Account tester, String name, LocalDateTime createdAt) {
        this.createdBy = createdBy;
        this.tester = tester;
        this.name = name;
        this.createdAt = createdAt;
    }

    public void update(Account tester, String name) {
        this.tester = tester;
        this.name = name;
    }

    public Long getId() { return id; }
    public Account getCreatedBy() { return createdBy; }
    public Account getTester() { return tester; }
    public String getName() { return name; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public String getCreatedAtDisplay() { return createdAt.format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")); }
}
