package ru.quizgen;

/** Minimal test harness: counts passed/failed checks and sets the exit code. */
public final class TestRunner {

    private static int passed;
    private static int failed;

    public static void check(String name, boolean condition) {
        if (condition) {
            passed++;
            System.out.println("  PASS  " + name);
        } else {
            failed++;
            System.out.println("  FAIL  " + name);
        }
    }

    public static void checkEquals(String name, Object expected, Object actual) {
        check(name + " (expected: " + expected + ", actual: " + actual + ")",
                expected == null ? actual == null : expected.equals(actual));
    }

    /** Asserts that parsing the given DSL text fails with DslParseException. */
    public static void checkParseError(String name, String dsl) {
        try {
            new ru.quizgen.parser.DslParser(dsl).parse();
            check(name + " (expected DslParseException)", false);
        } catch (ru.quizgen.parser.DslParseException ex) {
            check(name + " [\"" + ex.getMessage() + "\"]", true);
        }
    }

    public static void summary() {
        System.out.println();
        System.out.println("Passed: " + passed + ", failed: " + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }
}
