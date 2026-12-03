package org.example.interviewlab.content;

import java.util.List;

/**
 * Lists every content resource so new files are added to one manifest instead of to code.
 */
public record ContentManifest(
        List<String> topics,
        List<String> problems,
        String learningPath,
        String systemDesign,
        String incidents,
        String interviewBank) {

    public ContentManifest {
        topics = topics == null ? List.of() : List.copyOf(topics);
        problems = problems == null ? List.of() : List.copyOf(problems);
    }
}
