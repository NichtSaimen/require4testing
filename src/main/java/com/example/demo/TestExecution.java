package com.example.demo;

import jakarta.persistence.*;

@Entity
@Table(name = "test_execution", uniqueConstraints = {
        @UniqueConstraint(name = "uk_test_execution_run_case", columnNames = {"test_run_id", "test_case_id"})
})
public class TestExecution {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "test_run_id", nullable = false)
    private TestRun testRun;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "test_case_id", nullable = false)
    private TestCase testCase;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "executed_by_id")
    private Account executedBy;

    @Column(length = 30)
    private String result;

    @Column(columnDefinition = "text")
    private String comment;

    @Column(name = "executed_at")
    private java.time.LocalDateTime executedAt;

    protected TestExecution() {}

    public TestExecution(TestRun testRun, TestCase testCase, String result) {
        this.testRun = testRun;
        this.testCase = testCase;
        this.result = result;
    }

    public Long getId() { return id; }
    public TestRun getTestRun() { return testRun; }
    public TestCase getTestCase() { return testCase; }
    public Account getExecutedBy() { return executedBy; }
    public String getResult() { return result; }
    public String getComment() { return comment; }
    public java.time.LocalDateTime getExecutedAt() { return executedAt; }
}
