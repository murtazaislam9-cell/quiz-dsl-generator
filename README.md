# Quiz Generator (DSL → HTML + JavaScript)

A Java module that generates an interactive HTML + JavaScript quiz form from a
plain-text Domain Specific Language (DSL) description.

* **Stack:** Java 17, Gson, Java Collections Framework, Stream API
* **Input:** a `.dsl`/`.txt` file with the quiz description
* **Output:** a self-contained `.html` page with the quiz form (radio buttons,
  checkboxes, text input), answer checking and result highlighting

## Task Description

The module parses a plain text description of a quiz and renders an interactive
web form. The form supports three types of questions:

| Code | Type            | HTML element        |
|------|-----------------|---------------------|
| `r`  | single choice   | radio buttons       |
| `c`  | multiple choice | checkboxes          |
| `t`  | text input      | text field          |

### DSL Syntax

```
Title <text>   — browser tab title           (optional)
H1 <text>      — heading shown on the page   (optional)
Style <style>  — "default" | "dark" | "colorful" | custom CSS   (optional, default: "default")
? <text> <r|c|t>  — starts a question of the given type
- <option>+    — answer option; '+' marks a correct answer
e              — end of the options block
_ <text>       — correct answer of a text question (type t)
```

The layout is free-form: spaces after markers are optional (`-4+`), several
options may share one line (`-A -B + -C +`), the end marker may be attached to
the last option (`-6e`), and directives may share a single line
(`Title X H1 Y`).

### Input Example (`examples/quiz.dsl`)

```
Title Geography Quiz H1 World Geography Test

?Capital of France r
-Madrid
-Paris+
-Rome e

?Which of these cities are in Russia c
-Moscow+ -London -Saint Petersburg+ -Berlin e

?Which river flows through Egypt t
_Nile

?2+2= r
-4+ -5 -6e
```

### Output Example

```bash
$ java -jar quiz-generator.jar examples/quiz.dsl quiz.html
Quiz generated successfully: .../quiz.html
  title:     Geography Quiz
  heading:   World Geography Test
  style:     default
  questions: 4
```

The generated page embeds the quiz data serialised with Gson and renders the
form with JavaScript. Simplified structure of the generated HTML:

```html
<body class="">
    <h1>World Geography Test</h1>
    <form id="quiz-form">
        <div class="question-card" data-qindex="0">
            <div class="question-title"><span class="question-number">1.</span><span>Capital of France</span></div>
            <label class="option-label"><input type="radio" name="q0" value="0"> ... Madrid</label>
            <label class="option-label"><input type="radio" name="q0" value="1"> ... Paris</label>
            <label class="option-label"><input type="radio" name="q0" value="2"> ... Rome</label>
        </div>
        ...
        <button type="button" class="btn-submit" onclick="checkQuiz()">Check answers</button>
    </form>
</body>
```

A ready-made generated file is committed as [`examples/quiz.html`](examples/quiz.html).

## Screenshots

Generated form:

![Generated quiz form](screenshots/quiz-form.png)

Answer checking with highlighting:

![Answer checking](screenshots/quiz-check.png)

## How to Build

Requirements: **JDK 17+**. Gson is bundled in `lib/`, no Maven/Gradle needed.

```bash
# Linux / macOS
bash build.sh          # produces quiz-generator.jar

# Windows
build.bat
```

Manual build:

```bash
javac -encoding UTF-8 -cp lib/gson-2.10.1.jar -d out $(find src -name '*.java')
```

## How to Run

```bash
java -jar quiz-generator.jar <input.dsl> [output.html]
```

If the output file is omitted, the result is written to `quiz.html`.

## How to Test

```bash
bash test.sh
```

The test suite (`test/ru/quizgen/`) covers the parser and the generator,
including the tricky DSL cases: `'+'` attached to an option (`-4+`), several
options on one line, `'e'` attached to the last option (`-6e`), directives on
one line, CRLF line endings and error handling (missing type, no correct
option, empty option, etc.).

## Project Structure

```
src/ru/quizgen/
├── Main.java                 — CLI entry point.
├── model/                    — Quiz, QuizMeta, Question, Option, QuestionType.
├── parser/
│   ├── DslParser.java        — recursive-descent DSL parser.
│   └── DslParseException.java
└── render/
    └── HtmlGenerator.java    — Gson serialisation + HTML/JS template.
test/ru/quizgen/              — tests (mini test harness, no dependencies).
examples/                     — sample input and generated output.
lib/gson-2.10.1.jar           — Gson dependency.
screenshots/                  — screenshots for this README.
build.sh / build.bat          — build script.
test.sh                       — test runner.
```

## Known Limitations

* A text option ending with `+` (e.g. `C++`) cannot be expressed, because a
  trailing `+` marks the correct answer.
* The keywords `Title`, `H1`, `Style` are reserved and cannot start a directive
  value inside another directive on the same line.
