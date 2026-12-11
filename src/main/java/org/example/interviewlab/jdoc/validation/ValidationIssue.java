package org.example.interviewlab.jdoc.validation;

/** One validation finding with a stable code for tests and UI display. */
public record ValidationIssue(Severity severity, String code, String message, String path) {

    public ValidationIssue {
        severity = severity == null ? Severity.ERROR : severity;
        code = code == null ? "unknown" : code;
        message = message == null ? "" : message;
        path = path == null ? "" : path;
    }

    @Override
    public String toString() {
        return severity + " " + code + (path.isBlank() ? "" : " @" + path) + ": " + message;
    }
}
