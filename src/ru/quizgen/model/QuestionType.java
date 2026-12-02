package ru.quizgen.model;

/**
 * Type of a quiz question defined by the DSL:
 * <ul>
 *   <li>{@code r} — single choice (radio buttons)</li>
 *   <li>{@code c} — multiple choice (checkboxes)</li>
 *   <li>{@code t} — free text input</li>
 * </ul>
 */
public enum QuestionType {
    SINGLE("r"),
    MULTIPLE("c"),
    TEXT("t");

    private final String code;

    QuestionType(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }

    /**
     * Resolves a question type from its one-letter DSL code.
     *
     * @throws IllegalArgumentException if the code is not r/c/t
     */
    public static QuestionType fromCode(char code) {
        for (QuestionType type : values()) {
            if (type.code.charAt(0) == code) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown question type code: '" + code
                + "' (expected 'r', 'c' or 't')");
    }
}
