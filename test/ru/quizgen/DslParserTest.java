package ru.quizgen;

import ru.quizgen.model.Option;
import ru.quizgen.model.Question;
import ru.quizgen.model.QuestionType;
import ru.quizgen.model.Quiz;
import ru.quizgen.parser.DslParser;

/**
 * Tests for the DSL parser. Covers the syntax variants shown in the task
 * description, including the tricky ones: '+' attached to the option ('-4+'),
 * several options on one line, 'e' attached to the last option ('-6e'),
 * directives sharing a single line and CRLF line endings.
 */
public final class DslParserTest {

    public static void main(String[] args) {
        System.out.println("== DslParserTest ==");

        testFullExampleFromTaskDescription();
        testAttachedPlusMarksCorrectOption();
        testMultipleOptionsOnOneLine();
        testEndMarkerAttachedToLastOption();
        testEndMarkerOnItsOwnLine();
        testBlockMayEndBeforeNextQuestionWithoutE();
        testOptionsWithSpacesAndUnicode();
        testMinusInsideQuestionTextIsNotAnOption();
        testTextQuestion();
        testDirectivesOnOneLine();
        testDefaultsWhenDirectivesOmitted();
        testCrLfLineEndings();
        testErrors();

        TestRunner.summary();
    }

    /** The exact example from the task description (PDF, listing). */
    private static void testFullExampleFromTaskDescription() {
        System.out.println("-- full example from the task description");
        String dsl = """
                Title My title H1 Super Test
                ?2+2=r
                -4+-5
                -6e
                ?Second question c
                -A -B +-C +e
                ?Text question t
                _My answer
                """;
        Quiz quiz = new DslParser(dsl).parse();

        TestRunner.checkEquals("meta.title", "My title", quiz.meta().title());
        TestRunner.checkEquals("meta.h1", "Super Test", quiz.meta().h1());
        TestRunner.checkEquals("question count", 3, quiz.questions().size());

        Question q1 = quiz.questions().get(0);
        TestRunner.checkEquals("q1.text", "2+2=", q1.text());
        TestRunner.checkEquals("q1.type", QuestionType.SINGLE, q1.type());
        TestRunner.checkEquals("q1 options", 3, q1.options().size());
        TestRunner.check("q1 opt0 correct", q1.options().get(0).equals(new Option("4", true)));
        TestRunner.check("q1 opt1", q1.options().get(1).equals(new Option("5", false)));
        TestRunner.check("q1 opt2", q1.options().get(2).equals(new Option("6", false)));

        Question q2 = quiz.questions().get(1);
        TestRunner.checkEquals("q2.text", "Second question", q2.text());
        TestRunner.checkEquals("q2.type", QuestionType.MULTIPLE, q2.type());
        TestRunner.checkEquals("q2 options", 3, q2.options().size());
        TestRunner.check("q2 opt A", q2.options().get(0).equals(new Option("A", false)));
        TestRunner.check("q2 opt B correct", q2.options().get(1).equals(new Option("B", true)));
        TestRunner.check("q2 opt C correct", q2.options().get(2).equals(new Option("C", true)));

        Question q3 = quiz.questions().get(2);
        TestRunner.checkEquals("q3.text", "Text question", q3.text());
        TestRunner.checkEquals("q3.type", QuestionType.TEXT, q3.type());
        TestRunner.checkEquals("q3.textAnswer", "My answer", q3.textAnswer());
    }

    private static void testAttachedPlusMarksCorrectOption() {
        System.out.println("-- '+' attached without a space");
        Quiz quiz = new DslParser("?Q r\n-Yes+\n-No e").parse();
        TestRunner.check("option parsed as correct",
                quiz.questions().get(0).options().get(0).equals(new Option("Yes", true)));
        TestRunner.check("option parsed as incorrect",
                quiz.questions().get(0).options().get(1).equals(new Option("No", false)));
    }

    private static void testMultipleOptionsOnOneLine() {
        System.out.println("-- several options on one line");
        Quiz quiz = new DslParser("?Q c\n-1 -2+ -3 -4+ e").parse();
        Question q = quiz.questions().get(0);
        TestRunner.checkEquals("option count", 4, q.options().size());
        TestRunner.check("opt 1", q.options().get(0).equals(new Option("1", false)));
        TestRunner.check("opt 2 correct", q.options().get(1).equals(new Option("2", true)));
        TestRunner.check("opt 3", q.options().get(2).equals(new Option("3", false)));
        TestRunner.check("opt 4 correct", q.options().get(3).equals(new Option("4", true)));
    }

    private static void testEndMarkerAttachedToLastOption() {
        System.out.println("-- 'e' attached to the last option");
        Quiz quiz = new DslParser("?Q r\n-4+ -5 -6e").parse();
        Question q = quiz.questions().get(0);
        TestRunner.checkEquals("option count", 3, q.options().size());
        TestRunner.check("last option text has no 'e'",
                q.options().get(2).equals(new Option("6", false)));
    }

    private static void testEndMarkerOnItsOwnLine() {
        System.out.println("-- 'e' on its own line");
        Quiz quiz = new DslParser("?Q r\n-4 +\n-5\ne\n?Q2 r\n-1+ e").parse();
        TestRunner.checkEquals("question count", 2, quiz.questions().size());
        TestRunner.checkEquals("q1 options", 2, quiz.questions().get(0).options().size());
        TestRunner.checkEquals("q2 options", 1, quiz.questions().get(1).options().size());
    }

    private static void testBlockMayEndBeforeNextQuestionWithoutE() {
        System.out.println("-- block ending without 'e' before the next question");
        Quiz quiz = new DslParser("?Q1 r\n-1+\n?Q2 r\n-2+ e").parse();
        TestRunner.checkEquals("question count", 2, quiz.questions().size());
        TestRunner.checkEquals("q1 options", 1, quiz.questions().get(0).options().size());
    }

    private static void testOptionsWithSpacesAndUnicode() {
        System.out.println("-- multi-word options in Cyrillic");
        Quiz quiz = new DslParser("?Лучший язык? r\n- Первый вариант +\n- Второй вариант e").parse();
        Question q = quiz.questions().get(0);
        TestRunner.checkEquals("q.text", "Лучший язык?", q.text());
        TestRunner.check("opt 1 correct",
                q.options().get(0).equals(new Option("Первый вариант", true)));
        TestRunner.check("opt 2",
                q.options().get(1).equals(new Option("Второй вариант", false)));
    }

    private static void testMinusInsideQuestionTextIsNotAnOption() {
        System.out.println("-- '-' inside question text is not an option marker");
        Quiz quiz = new DslParser("?Сколько будет 2-3 r\n-1 -2+ e").parse();
        Question q = quiz.questions().get(0);
        TestRunner.checkEquals("q.text", "Сколько будет 2-3", q.text());
        TestRunner.checkEquals("option count", 2, q.options().size());
    }

    private static void testTextQuestion() {
        System.out.println("-- text question with '_' answer");
        Quiz quiz = new DslParser("Title T\nH1 H\n?Столица Франции t\n_Париж").parse();
        Question q = quiz.questions().get(0);
        TestRunner.checkEquals("type", QuestionType.TEXT, q.type());
        TestRunner.checkEquals("textAnswer", "Париж", q.textAnswer());
        TestRunner.checkEquals("no options", 0, q.options().size());
    }

    private static void testDirectivesOnOneLine() {
        System.out.println("-- directives sharing one line");
        Quiz quiz = new DslParser("Title My title H1 Super Test Style dark\n?Q r\n-1+ e").parse();
        TestRunner.checkEquals("title", "My title", quiz.meta().title());
        TestRunner.checkEquals("h1", "Super Test", quiz.meta().h1());
        TestRunner.checkEquals("style", "dark", quiz.meta().style());
    }

    private static void testDefaultsWhenDirectivesOmitted() {
        System.out.println("-- default metadata");
        Quiz quiz = new DslParser("?Q r\n-1+ e").parse();
        TestRunner.checkEquals("default title", "Quiz", quiz.meta().title());
        TestRunner.checkEquals("default h1", "Quiz", quiz.meta().h1());
        TestRunner.checkEquals("default style", "default", quiz.meta().style());
    }

    private static void testCrLfLineEndings() {
        System.out.println("-- CRLF line endings");
        String dsl = "Title T\r\nH1 H\r\n?Q r\r\n-1+\r\n-2 e\r\n";
        Quiz quiz = new DslParser(dsl).parse();
        TestRunner.checkEquals("question count", 1, quiz.questions().size());
        TestRunner.checkEquals("options", 2, quiz.questions().get(0).options().size());
        TestRunner.check("opt 1 correct", quiz.questions().get(0).options().get(0).correct());
    }

    private static void testErrors() {
        System.out.println("-- error handling");
        TestRunner.checkParseError("empty document", "");
        TestRunner.checkParseError("question without options", "?Q r\ne");
        TestRunner.checkParseError("question without correct option", "?Q r\n-1 -2 e");
        TestRunner.checkParseError("missing question type", "?Just text\n-1+ e");
        TestRunner.checkParseError("unknown garbage", "hello world");
        TestRunner.checkParseError("garbage between options", "?Q r\n-1+ \nxyz");
        TestRunner.checkParseError("empty option", "?Q r\n- e");
        TestRunner.checkParseError("text question without answer", "?Q t");
        TestRunner.checkParseError("empty directive value", "Title\n?Q r\n-1+ e");
    }
}
