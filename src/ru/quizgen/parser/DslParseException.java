package ru.quizgen.parser;

/**
 * Thrown when the quiz DSL text does not follow the expected syntax.
 * The message always contains the 1-based line number and a human-readable description.
 */
public class DslParseException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public DslParseException(String message) {
        super(message);
    }
}
