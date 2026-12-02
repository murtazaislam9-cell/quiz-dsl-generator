package ru.quizgen.model;

import java.util.List;

/**
 * A parsed quiz question.
 *
 * @param text       question text (without the leading {@code ?} and the type letter)
 * @param type       question type (single / multiple / text)
 * @param options    answer options (empty for text questions)
 * @param textAnswer correct answer for a text question ({@code null} for choice questions)
 */
public record Question(String text, QuestionType type, List<Option> options, String textAnswer) {

    public static Question choice(String text, QuestionType type, List<Option> options) {
        if (type == QuestionType.TEXT) {
            throw new IllegalArgumentException("Use Question.text() for text questions");
        }
        return new Question(text, type, List.copyOf(options), null);
    }

    public static Question text(String text, String correctAnswer) {
        return new Question(text, QuestionType.TEXT, List.of(), correctAnswer);
    }
}
