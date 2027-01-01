package com.example.demo;

import jakarta.persistence.*;

@Entity
@Table(name = "test_case")
public class TestCase {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requirement_id", nullable = false)
    private Requirement requirement;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by_id", nullable = false)
    private Account createdBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_to_id")
    private Account assignedTo;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(columnDefinition = "text")
    private String steps;

    @Column(name = "expected_result", columnDefinition = "text")
    private String expectedResult;

    protected TestCase() {}

    public TestCase(Requirement requirement, Account createdBy, Account assignedTo,
                    String title, String steps, String expectedResult) {
        this.requirement = requirement;
        this.createdBy = createdBy;
        this.assignedTo = assignedTo;
        this.title = title;
        this.steps = steps;
        this.expectedResult = expectedResult;
    }

    public void update(Requirement requirement, Account assignedTo, String title, String steps, String expectedResult) {
        this.requirement = requirement;
        this.assignedTo = assignedTo;
        this.title = title;
        this.steps = steps;
        this.expectedResult = expectedResult;
    }

    public void assignTo(Account tester) { this.assignedTo = tester; }

    public Long getId() { return id; }
    public Requirement getRequirement() { return requirement; }
    public Account getCreatedBy() { return createdBy; }
    public Account getAssignedTo() { return assignedTo; }
    public String getTitle() { return title; }
    public String getSteps() { return steps; }
    public String getExpectedResult() { return expectedResult; }
}

