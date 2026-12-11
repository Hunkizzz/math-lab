package org.example.interviewlab.jdoc.validation;

import java.util.List;

/** Immutable validation outcome. */
public record ValidationResult(List<ValidationIssue> issues) {

    public ValidationResult {
        issues = issues == null ? List.of() : List.copyOf(issues);
    }

    public boolean hasErrors() {
        return issues.stream().anyMatch(issue -> issue.severity() == Severity.ERROR);
    }

    public List<ValidationIssue> errors() {
        return issues.stream().filter(issue -> issue.severity() == Severity.ERROR).toList();
    }

    public ValidationResult plus(String code, String message, String path) {
        return new ValidationResult(issues.stream().toList()).append(
                new ValidationIssue(Severity.ERROR, code, message, path));
    }

    public ValidationResult append(ValidationIssue issue) {
        List<ValidationIssue> copy = new java.util.ArrayList<>(issues);
        copy.add(issue);
        return new ValidationResult(copy);
    }
}
