package org.example.interviewlab.content;

import java.util.List;

/**
 * A study topic.
 *
 * <p>Every topic is content, not code: it is loaded from JSON and rendered by generic views.
 * The section headings are conventional but not enforced by the type, which lets a topic add
 * deeper material (for example a "Production story") without a schema change.</p>
 */
public record Topic(
        String id,
        String title,
        String section,
        List<Integer> levels,
        String summary,
        List<String> prerequisites,
        List<String> tags,
        List<Section> sections,
        List<Question> questions,
        List<String> related,
        List<String> practiceProblemIds) {

    public Topic {
        levels = levels == null ? List.of() : List.copyOf(levels);
        prerequisites = prerequisites == null ? List.of() : List.copyOf(prerequisites);
        tags = tags == null ? List.of() : List.copyOf(tags);
        sections = sections == null ? List.of() : List.copyOf(sections);
        questions = questions == null ? List.of() : List.copyOf(questions);
        related = related == null ? List.of() : List.copyOf(related);
        practiceProblemIds = practiceProblemIds == null ? List.of() : List.copyOf(practiceProblemIds);
    }

    public String primaryLevelLabel() {
        return levels.isEmpty() ? "—" : String.valueOf(levels.get(0));
    }

    public record Section(String heading, String body) {
        public Section {
            body = body == null ? "" : body;
        }
    }

    public record Question(String question, String answer, int level) {
        public Question {
            answer = answer == null ? "" : answer;
        }
    }
}
