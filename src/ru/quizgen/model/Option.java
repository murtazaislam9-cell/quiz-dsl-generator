package ru.quizgen.model;

/**
 * A single answer option of a choice question.
 *
 * @param text    option text as written in the DSL
 * @param correct whether the option was marked with {@code +}
 */
public record Option(String text, boolean correct) {
}
