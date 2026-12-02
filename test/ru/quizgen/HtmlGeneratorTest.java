package ru.quizgen;

import ru.quizgen.model.Quiz;
import ru.quizgen.parser.DslParser;
import ru.quizgen.render.HtmlGenerator;

/**
 * Smoke tests for the HTML generator: the produced page must contain the
 * metadata, the serialised quiz data and no unreplaced template tokens.
 */
public final class HtmlGeneratorTest {

    public static void main(String[] args) {
        System.out.println("== HtmlGeneratorTest ==");

        String dsl = """
                Title Capitals H1 Geography Quiz Style default
                ?Capital of France r
                -Madrid -Paris+ -Rome e
                ?Select cities of Russia c
                -Moscow+ -London -Saint Petersburg+ e
                ?River in Egypt t
                _Nile
                """;
        Quiz quiz = new DslParser(dsl).parse();
        String html = new HtmlGenerator().generate(quiz);

        TestRunner.check("contains tab title", html.contains("<title>Capitals</title>"));
        TestRunner.check("contains heading", html.contains("<h1>Geography Quiz</h1>"));
        TestRunner.check("contains question texts",
                html.contains("Capital of France") && html.contains("Select cities of Russia"));
        TestRunner.check("contains all options",
                html.contains("Madrid") && html.contains("Paris") && html.contains("Saint Petersburg"));
        TestRunner.check("contains text answer", html.contains("Nile"));
        TestRunner.check("embedded JSON has questions",
                html.contains("\"questions\":") && html.contains("\"textAnswer\""));
        TestRunner.check("no unreplaced template tokens",
                !html.contains("%%") && !html.contains("</script>\n\"text\""));
        TestRunner.check("no unclosed script from JSON",
                !html.replaceFirst("(?s)<script>.*</script>", "").contains("\"text\""));

        Quiz dark = new DslParser(dsl.replace("Style default", "Style dark")).parse();
        TestRunner.check("dark theme class applied",
                new HtmlGenerator().generate(dark).contains("<body class=\"theme-dark\">"));

        Quiz colorful = new DslParser(dsl.replace("Style default", "Style colorful")).parse();
        TestRunner.check("colorful theme class applied",
                new HtmlGenerator().generate(colorful).contains("<body class=\"theme-colorful\">"));

        Quiz custom = new DslParser(dsl.replace("Style default", "Style body { letter-spacing: 1px; }")).parse();
        String customHtml = new HtmlGenerator().generate(custom);
        TestRunner.check("custom css injected", customHtml.contains("letter-spacing: 1px;"));

        System.out.println("-- XSS safety: HTML metacharacters in metadata are escaped");
        Quiz evil = new DslParser("Title <script> H1 <img onerror=x> Style default\n?Q r\n-1+ e").parse();
        String evilHtml = new HtmlGenerator().generate(evil);
        TestRunner.check("title escaped", evilHtml.contains("<title>&lt;script&gt;</title>"));
        TestRunner.check("h1 escaped", !evilHtml.contains("<h1><img"));

        TestRunner.summary();
    }
}
