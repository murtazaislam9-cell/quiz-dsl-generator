package ru.quizgen.model;

/**
 * Document-level metadata taken from the DSL directives.
 *
 * @param title text of the {@code Title} directive (browser tab title)
 * @param h1    text of the {@code H1} directive (page heading)
 * @param style value of the {@code Style} directive, {@code "default"} when omitted
 */
public record QuizMeta(String title, String h1, String style) {
}
