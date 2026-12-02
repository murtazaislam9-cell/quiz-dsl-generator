package ru.quizgen.model;

import java.util.List;

/**
 * Root model of a parsed quiz document.
 *
 * @param meta      document-level metadata (Title / H1 / Style directives)
 * @param questions ordered list of questions
 */
public record Quiz(QuizMeta meta, List<Question> questions) {

    public Quiz {
        questions = List.copyOf(questions);
    }
}
