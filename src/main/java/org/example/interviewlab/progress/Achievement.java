package org.example.interviewlab.progress;

import org.example.interviewlab.content.ContentRepository;

import java.util.function.BiPredicate;

/**
 * One unlockable achievement: a predicate over persisted state plus a description.
 */
public record Achievement(
        String code,
        String title,
        String description,
        String icon,
        BiPredicate<ProgressState, ContentRepository> rule) {
}
