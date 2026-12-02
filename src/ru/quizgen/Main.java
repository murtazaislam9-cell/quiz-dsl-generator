package ru.quizgen;

import ru.quizgen.model.Quiz;
import ru.quizgen.parser.DslParseException;
import ru.quizgen.parser.DslParser;
import ru.quizgen.render.HtmlGenerator;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Command-line entry point of the quiz generator module.
 *
 * <p>Usage: {@code java -jar quiz-generator.jar <input.dsl> [output.html]}
 * <p>If the output file is omitted, the result is written to {@code quiz.html}
 * in the current directory.
 */
public final class Main {

    public static void main(String[] args) {
        if (args.length < 1 || args.length > 2) {
            System.err.println("Usage: java -jar quiz-generator.jar <input.dsl> [output.html]");
            System.exit(2);
        }

        Path inputPath = Path.of(args[0]);
        Path outputPath = Path.of(args.length == 2 ? args[1] : "quiz.html");

        try {
            String dslText = Files.readString(inputPath, StandardCharsets.UTF_8);

            Quiz quiz = new DslParser(dslText).parse();
            String html = new HtmlGenerator().generate(quiz);

            Files.writeString(outputPath, html, StandardCharsets.UTF_8);

            System.out.println("Quiz generated successfully: " + outputPath.toAbsolutePath());
            System.out.println("  title:    " + quiz.meta().title());
            System.out.println("  heading:  " + quiz.meta().h1());
            System.out.println("  style:    " + quiz.meta().style());
            System.out.println("  questions: " + quiz.questions().size());
        } catch (DslParseException ex) {
            System.err.println("DSL parse error: " + ex.getMessage());
            System.exit(1);
        } catch (IOException ex) {
            System.err.println("I/O error: " + ex.getMessage());
            System.exit(1);
        }
    }
}
