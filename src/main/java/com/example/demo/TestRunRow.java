package com.example.demo;

import java.util.List;

public record TestRunRow(TestRun testRun, List<TestCase> testCases) {}
