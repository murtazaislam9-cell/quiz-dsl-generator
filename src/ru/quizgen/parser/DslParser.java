package ru.quizgen.parser;

import ru.quizgen.model.Option;
import ru.quizgen.model.Question;
import ru.quizgen.model.QuestionType;
import ru.quizgen.model.Quiz;
import ru.quizgen.model.QuizMeta;

import java.util.ArrayList;
import java.util.List;

/**
 * Recursive-descent parser for the quiz DSL.
 *
 * <p>DSL specification (see task description):
 * <pre>
 * Title My title        — browser tab title        (optional)
 * H1 Super Test         — page heading             (optional)
 * Style default         — visual style             (optional)
 * ? Question text r     — question; type: r | c | t
 * - Option text +       — answer option; '+' marks a correct one
 * e                     — end of the options block
 * ? Question text t     — text question
 * _ Correct answer      — correct answer of a text question
 * </pre>
 *
 * <p>The parser is tolerant to the layout: spaces after markers are optional
 * ({@code -4+}), several options may share one line ({@code -A -B + -C +}),
 * the block-end marker may be attached to the last option ({@code -6e}),
 * and directives may share a single line ({@code Title X H1 Y}).
 */
public final class DslParser {

    private static final String[] DIRECTIVES = {"Title", "H1", "Style"};

    private final String src;
    private int pos;
    private boolean endMarkerSeen;

    public DslParser(String src) {
        this.src = src == null ? "" : src;
    }

    /** Parses the whole DSL document into a {@link Quiz} model. */
    public Quiz parse() {
        String title = "Quiz";
        String h1 = "Quiz";
        String style = "default";
        List<Question> questions = new ArrayList<>();

        while (true) {
            skipWhitespace();
            if (eof()) {
                break;
            }
            if (peek() == '?') {
                questions.add(parseQuestion());
                continue;
            }
            String keyword = directiveAt(pos);
            if (keyword != null) {
                pos += keyword.length();
                String value = readDirectiveValue();
                switch (keyword) {
                    case "Title" -> title = value;
                    case "H1" -> h1 = value;
                    case "Style" -> style = value;
                    default -> throw error("Unknown directive '" + keyword + "'");
                }
                continue;
            }
            throw error("Expected '?' or a directive (Title / H1 / Style)");
        }

        if (questions.isEmpty()) {
            throw new DslParseException("Document contains no questions");
        }
        return new Quiz(new QuizMeta(title, h1, style), questions);
    }

    // ---------------------------------------------------------------- directives

    /** Reads the value of a directive: up to end of line or the next directive. */
    private String readDirectiveValue() {
        skipInlineSpaces();
        StringBuilder sb = new StringBuilder();
        while (!eof()) {
            char c = peek();
            if (c == '\n') {
                pos++;
                break;
            }
            if (c == '\r') {
                pos++;
                continue;
            }
            if (c == '?' && sb.length() > 0 && lastIsSpace(sb)) {
                break; // next question starts on the same line
            }
            if (sb.length() > 0 && directiveAt(pos) != null) {
                break; // next directive on the same line, e.g. "Title X H1 Y"
            }
            sb.append(c);
            pos++;
        }
        String value = sb.toString().trim();
        if (value.isEmpty()) {
            throw error("Directive value is empty");
        }
        return value;
    }

    /**
     * Returns the directive keyword starting exactly at {@code index}
     * (with a whitespace boundary before and after it), or {@code null}.
     */
    private String directiveAt(int index) {
        for (String keyword : DIRECTIVES) {
            if (!src.startsWith(keyword, index)) {
                continue;
            }
            boolean boundaryBefore = index == 0 || Character.isWhitespace(src.charAt(index - 1));
            int after = index + keyword.length();
            boolean boundaryAfter = after >= src.length() || isSpace(src.charAt(after));
            if (boundaryBefore && boundaryAfter) {
                return keyword;
            }
        }
        return null;
    }

    // ---------------------------------------------------------------- questions

    private Question parseQuestion() {
        pos++; // consume '?'
        String header = readQuestionHeader().trim();
        if (header.isEmpty()) {
            throw error("Question text is empty");
        }

        char typeCode = header.charAt(header.length() - 1);
        QuestionType type;
        try {
            type = QuestionType.fromCode(typeCode);
        } catch (IllegalArgumentException ex) {
            throw error(ex.getMessage());
        }
        String text = header.substring(0, header.length() - 1).trim();
        if (text.isEmpty()) {
            throw error("Question text is empty");
        }

        if (type == QuestionType.TEXT) {
            return Question.text(text, readTextAnswer());
        }

        List<Option> options = readOptions();
        if (options.isEmpty()) {
            throw error("Question '" + text + "' has no answer options");
        }
        long correctCount = options.stream().filter(Option::correct).count();
        if (correctCount == 0) {
            throw error("Question '" + text + "' has no correct option marked with '+'");
        }
        return Question.choice(text, type, options);
    }

    /**
     * Reads the question header — everything between {@code ?} and the options
     * block. The header ends at a newline, at the next {@code ?} or {@code -}
     * token (if separated from the text by a space, which allows a whole
     * question on one line), or at {@code _} of a text answer.
     */
    private String readQuestionHeader() {
        StringBuilder sb = new StringBuilder();
        while (!eof()) {
            char c = peek();
            if (c == '\n') {
                pos++;
                break;
            }
            if (c == '\r') {
                pos++;
                continue;
            }
            boolean atTokenStart = sb.length() == 0 || lastIsSpace(sb);
            if (atTokenStart && (c == '-' || c == '?' || c == '_')) {
                break; // options / next question / text answer on the same line
            }
            sb.append(c);
            pos++;
        }
        return sb.toString();
    }

    /** Reads the {@code _ correct answer} part of a text question. */
    private String readTextAnswer() {
        skipWhitespace();
        if (eof() || peek() != '_') {
            throw error("Text question must be followed by '_' and the correct answer");
        }
        pos++; // consume '_'
        StringBuilder sb = new StringBuilder();
        while (!eof()) {
            char c = peek();
            if (c == '\n') {
                pos++;
                break;
            }
            if (c == '\r') {
                pos++;
                continue;
            }
            if (c == '?' && sb.length() > 0 && lastIsSpace(sb)) {
                break;
            }
            sb.append(c);
            pos++;
        }
        String answer = sb.toString().trim();
        if (answer.isEmpty()) {
            throw error("Correct answer of a text question is empty");
        }
        return answer;
    }

    // ---------------------------------------------------------------- options

    /**
     * Reads the option list of a choice question up to the {@code e} marker,
     * the next question or the end of input.
     */
    private List<Option> readOptions() {
        List<Option> options = new ArrayList<>();
        endMarkerSeen = false;
        while (!eof()) {
            skipWhitespace();
            if (eof() || peek() == '?') {
                break; // block may legally end without 'e' at EOF / before next question
            }
            if (peek() == 'e') {
                pos++;
                endMarkerSeen = true;
                break;
            }
            if (peek() == '+') {
                pos++; // stray '+' before a token, e.g. '-B +-C' — tolerated as an artifact
                continue;
            }
            if (peek() == '-') {
                pos++;
                Option option = readOption();
                options.add(option);
                if (endMarkerSeen) { // '-6e': 'e' was attached to the last option
                    break;
                }
                continue;
            }
            throw error("Expected an option '-', the end marker 'e' or the next question '?'");
        }
        return options;
    }

    /**
     * Reads one option body: from after {@code -} to the end of line or to the
     * next token ({@code -}, {@code e}, {@code ?}, {@code _} preceded by a space).
     * A trailing or leading {@code +} marks the option as correct.
     */
    private Option readOption() {
        StringBuilder sb = new StringBuilder();
        while (!eof()) {
            char c = peek();
            if (c == '\n') {
                pos++;
                break;
            }
            if (c == '\r') {
                pos++;
                continue;
            }
            boolean atTokenStart = sb.length() == 0 || lastIsSpace(sb)
                    || sb.charAt(sb.length() - 1) == '+'; // '-4+-5': '-' right after '+' starts a new option
            if (atTokenStart && (c == '-' || c == '?' || c == '_')) {
                break; // next token on the same line
            }
            if (c == 'e' && restOfLineIsEmpty(pos + 1)) {
                pos++; // attached end marker: '-6e'
                endMarkerSeen = true;
                break;
            }
            sb.append(c);
            pos++;
        }

        String body = sb.toString().trim();
        boolean correct = false;
        while (body.endsWith("+")) {
            correct = true;
            body = body.substring(0, body.length() - 1).trim();
        }
        while (body.startsWith("+")) {
            correct = true;
            body = body.substring(1).trim();
        }
        if (body.isEmpty()) {
            throw error("Option text is empty");
        }
        return new Option(body, correct);
    }

    // ---------------------------------------------------------------- helpers

    private boolean restOfLineIsEmpty(int from) {
        int i = from;
        while (i < src.length() && (src.charAt(i) == ' ' || src.charAt(i) == '\t')) {
            i++;
        }
        return i >= src.length() || src.charAt(i) == '\n' || src.charAt(i) == '\r';
    }

    private void skipWhitespace() {
        while (!eof() && Character.isWhitespace(src.charAt(pos))) {
            pos++;
        }
    }

    private void skipInlineSpaces() {
        while (!eof() && (src.charAt(pos) == ' ' || src.charAt(pos) == '\t')) {
            pos++;
        }
    }

    private boolean eof() {
        return pos >= src.length();
    }

    private char peek() {
        return src.charAt(pos);
    }

    private static boolean isSpace(char c) {
        return c == ' ' || c == '\t';
    }

    private static boolean lastIsSpace(StringBuilder sb) {
        return sb.length() > 0 && isSpace(sb.charAt(sb.length() - 1));
    }

    private DslParseException error(String message) {
        return new DslParseException("Line " + lineOf(pos) + ": " + message);
    }

    private int lineOf(int index) {
        int line = 1;
        for (int i = 0; i < index && i < src.length(); i++) {
            if (src.charAt(i) == '\n') {
                line++;
            }
        }
        return line;
    }
}
