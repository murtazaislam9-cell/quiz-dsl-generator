package ru.quizgen.render;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import ru.quizgen.model.Quiz;

import java.util.Map;

/**
 * Generates a self-contained interactive HTML page from a parsed {@link Quiz}.
 *
 * <p>The quiz model is serialised to JSON with Gson and embedded into the page;
 * the JavaScript part of the page renders the form from that JSON and checks
 * the answers when the user submits. Three built-in styles are available via
 * the {@code Style} directive: {@code default}, {@code dark} and {@code colorful}.
 * Any other value is treated as custom CSS and appended to the page styles.
 */
public final class HtmlGenerator {

    private static final String TOKEN_TITLE = "%%TITLE%%";
    private static final String TOKEN_H1 = "%%H1%%";
    private static final String TOKEN_THEME_CLASS = "%%THEME_CLASS%%";
    private static final String TOKEN_CUSTOM_CSS = "%%CUSTOM_CSS%%";
    private static final String TOKEN_QUIZ_JSON = "%%QUIZ_JSON%%";

    private static final Map<String, String> THEMES = Map.of(
            "default", "",
            "dark", "theme-dark",
            "colorful", "theme-colorful"
    );

    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    /** Renders the quiz as a complete HTML document. */
    public String generate(Quiz quiz) {
        String style = quiz.meta().style() == null ? "default" : quiz.meta().style().trim();
        String themeClass = THEMES.getOrDefault(style, "");
        String customCss = THEMES.containsKey(style) ? "" : style;

        String quizJson = gson.toJson(quiz);
        // "</" inside the embedded JSON would close the <script> element prematurely
        quizJson = quizJson.replace("</", "<\\/");

        return TEMPLATE
                .replace(TOKEN_TITLE, escapeHtml(quiz.meta().title()))
                .replace(TOKEN_H1, escapeHtml(quiz.meta().h1()))
                .replace(TOKEN_THEME_CLASS, themeClass)
                .replace(TOKEN_CUSTOM_CSS, customCss)
                .replace(TOKEN_QUIZ_JSON, quizJson);
    }

    private static String escapeHtml(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static final String TEMPLATE = """
            <!DOCTYPE html>
            <html lang="ru">
            <head>
                <meta charset="UTF-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <title>%%TITLE%%</title>
                <style>
                    :root {
                        --primary: #4f46e5;
                        --primary-hover: #4338ca;
                        --bg: #f3f4f6;
                        --card-bg: #ffffff;
                        --text: #1f2937;
                        --text-light: #6b7280;
                        --success: #10b981;
                        --success-bg: #ecfdf5;
                        --error: #ef4444;
                        --error-bg: #fef2f2;
                        --border: #e5e7eb;
                        --radius: 12px;
                        --shadow: 0 4px 6px -1px rgba(0, 0, 0, 0.1), 0 2px 4px -1px rgba(0, 0, 0, 0.06);
                    }

                    body.theme-dark {
                        --primary: #818cf8;
                        --primary-hover: #a5b4fc;
                        --bg: #111827;
                        --card-bg: #1f2937;
                        --text: #f9fafb;
                        --text-light: #9ca3af;
                        --border: #374151;
                        --shadow: 0 4px 6px -1px rgba(0, 0, 0, 0.5);
                    }

                    body.theme-colorful {
                        --primary: #db2777;
                        --primary-hover: #be185d;
                        --bg: #fdf2f8;
                        --card-bg: #ffffff;
                    }

                    * { box-sizing: border-box; margin: 0; padding: 0; }

                    body {
                        font-family: 'Segoe UI', system-ui, -apple-system, sans-serif;
                        background-color: var(--bg);
                        color: var(--text);
                        line-height: 1.6;
                        padding: 20px;
                        display: flex;
                        justify-content: center;
                        min-height: 100vh;
                        transition: background-color 0.3s, color 0.3s;
                    }

                    .container { width: 100%; max-width: 800px; margin: 0 auto; }

                    .quiz-header { text-align: center; margin-bottom: 30px; }
                    .quiz-header h1 { font-size: 2.2rem; margin-bottom: 10px; font-weight: 700; }

                    .progress-container {
                        width: 100%;
                        background-color: var(--border);
                        border-radius: 999px;
                        height: 8px;
                        margin-top: 15px;
                        overflow: hidden;
                    }

                    .progress-bar {
                        height: 100%;
                        background-color: var(--primary);
                        width: 0%;
                        border-radius: 999px;
                        transition: width 0.3s ease;
                    }

                    .question-card {
                        background: var(--card-bg);
                        border-radius: var(--radius);
                        padding: 25px;
                        margin-bottom: 20px;
                        box-shadow: var(--shadow);
                        border: 1px solid var(--border);
                    }

                    .question-title {
                        font-size: 1.1rem;
                        font-weight: 600;
                        margin-bottom: 20px;
                        display: flex;
                        gap: 10px;
                    }

                    .question-number { color: var(--primary); font-weight: 700; min-width: 25px; }

                    .options-list { display: flex; flex-direction: column; gap: 12px; }

                    .option-label {
                        display: flex;
                        align-items: center;
                        padding: 14px 18px;
                        border: 2px solid var(--border);
                        border-radius: 8px;
                        cursor: pointer;
                        transition: all 0.2s ease;
                        font-size: 1rem;
                    }

                    .option-label:hover { border-color: var(--primary); }

                    .option-label input { display: none; }

                    .custom-radio, .custom-checkbox {
                        width: 20px;
                        height: 20px;
                        border: 2px solid var(--border);
                        border-radius: 50%;
                        margin-right: 15px;
                        display: flex;
                        align-items: center;
                        justify-content: center;
                        flex-shrink: 0;
                        transition: all 0.2s;
                    }

                    .custom-checkbox { border-radius: 4px; }

                    .option-label input:checked + .custom-radio,
                    .option-label input:checked + .custom-checkbox {
                        border-color: var(--primary);
                        background-color: var(--primary);
                    }

                    .option-label input:checked + .custom-radio::after {
                        content: '';
                        width: 8px;
                        height: 8px;
                        background: white;
                        border-radius: 50%;
                    }

                    .option-label input:checked + .custom-checkbox::after {
                        content: '\\2714';
                        color: white;
                        font-size: 12px;
                        font-weight: bold;
                    }

                    .text-input {
                        width: 100%;
                        padding: 12px 16px;
                        border: 2px solid var(--border);
                        border-radius: 8px;
                        font-size: 1rem;
                        font-family: inherit;
                        background: var(--card-bg);
                        color: var(--text);
                    }

                    .text-input:focus { outline: none; border-color: var(--primary); }

                    .btn-submit {
                        display: block;
                        width: 100%;
                        padding: 16px;
                        background-color: var(--primary);
                        color: white;
                        border: none;
                        border-radius: 8px;
                        font-size: 1.1rem;
                        font-weight: 600;
                        cursor: pointer;
                        transition: background-color 0.2s;
                        margin-top: 10px;
                    }

                    .btn-submit:hover { background-color: var(--primary-hover); }

                    .result-box {
                        margin-top: 20px;
                        padding: 20px;
                        border-radius: var(--radius);
                        text-align: center;
                        font-weight: bold;
                        font-size: 1.2rem;
                        display: none;
                    }

                    .result-box.show { display: block; }
                    .result-box.correct { background-color: var(--success-bg); color: var(--success); border: 1px solid var(--success); }
                    .result-box.incorrect { background-color: var(--error-bg); color: var(--error); border: 1px solid var(--error); }

                    .option-label.is-correct { border-color: var(--success); background-color: var(--success-bg); }
                    .option-label.is-wrong { border-color: var(--error); background-color: var(--error-bg); }

                    .text-input.is-correct { border-color: var(--success); background-color: var(--success-bg); }
                    .text-input.is-wrong { border-color: var(--error); background-color: var(--error-bg); }

                    @media (max-width: 600px) {
                        body { padding: 10px; }
                        .quiz-header h1 { font-size: 1.8rem; }
                        .question-card { padding: 20px 15px; }
                    }

                    %%CUSTOM_CSS%%
                </style>
            </head>
            <body class="%%THEME_CLASS%%">
                <div class="container">
                    <div class="quiz-header">
                        <h1>%%H1%%</h1>
                        <div class="progress-container">
                            <div class="progress-bar" id="progress-bar"></div>
                        </div>
                    </div>
                    <div id="quiz-container"></div>
                    <div id="result-container"></div>
                </div>

                <script>
                    // Quiz data generated by the Java module (serialised with Gson)
                    const QUIZ = %%QUIZ_JSON%%;

                    const TYPE_SINGLE = 'SINGLE';
                    const TYPE_MULTIPLE = 'MULTIPLE';
                    const TYPE_TEXT = 'TEXT';

                    function escapeHtml(text) {
                        const div = document.createElement('div');
                        div.textContent = text;
                        return div.innerHTML;
                    }

                    function renderQuiz() {
                        document.title = QUIZ.meta.title;
                        document.querySelector('.quiz-header h1').textContent = QUIZ.meta.h1;

                        const container = document.getElementById('quiz-container');
                        let html = '<form id="quiz-form">';

                        QUIZ.questions.forEach((question, qIndex) => {
                            html += '<div class="question-card" data-qindex="' + qIndex + '">';
                            html += '<div class="question-title"><span class="question-number">'
                                  + (qIndex + 1) + '.</span><span>' + escapeHtml(question.text) + '</span></div>';

                            if (question.type === TYPE_SINGLE || question.type === TYPE_MULTIPLE) {
                                const inputType = question.type === TYPE_SINGLE ? 'radio' : 'checkbox';
                                const indicatorClass = question.type === TYPE_SINGLE ? 'custom-radio' : 'custom-checkbox';
                                html += '<div class="options-list">';
                                question.options.forEach((option, oIndex) => {
                                    html += '<label class="option-label">'
                                          + '<input type="' + inputType + '" name="q' + qIndex + '" value="' + oIndex + '">'
                                          + '<span class="' + indicatorClass + '"></span>'
                                          + '<span class="option-text">' + escapeHtml(option.text) + '</span>'
                                          + '</label>';
                                });
                                html += '</div>';
                            } else if (question.type === TYPE_TEXT) {
                                html += '<input type="text" name="q' + qIndex
                                      + '" class="text-input" placeholder="Enter your answer...">';
                            }

                            html += '</div>';
                        });

                        html += '<button type="button" class="btn-submit" onclick="checkQuiz()">Check answers</button>';
                        html += '</form>';
                        container.innerHTML = html;

                        document.getElementById('quiz-form').addEventListener('change', updateProgress);
                        document.getElementById('quiz-form').addEventListener('input', updateProgress);
                        updateProgress();
                    }

                    function updateProgress() {
                        const form = document.getElementById('quiz-form');
                        let answered = 0;
                        QUIZ.questions.forEach((question, qIndex) => {
                            if (question.type === TYPE_TEXT) {
                                const input = form.querySelector('input[name="q' + qIndex + '"]');
                                if (input && input.value.trim() !== '') answered++;
                            } else if (form.querySelector('input[name="q' + qIndex + '"]:checked')) {
                                answered++;
                            }
                        });
                        const percent = QUIZ.questions.length === 0 ? 0 : (answered / QUIZ.questions.length) * 100;
                        document.getElementById('progress-bar').style.width = percent + '%';
                    }

                    function checkQuiz() {
                        const form = document.getElementById('quiz-form');
                        let score = 0;
                        const total = QUIZ.questions.length;
                        const resultContainer = document.getElementById('result-container');

                        document.querySelectorAll('.option-label').forEach(el => el.classList.remove('is-correct', 'is-wrong'));
                        document.querySelectorAll('.text-input').forEach(el => el.classList.remove('is-correct', 'is-wrong'));

                        QUIZ.questions.forEach((question, qIndex) => {
                            const card = document.querySelector('.question-card[data-qindex="' + qIndex + '"]');
                            let isCorrect = false;

                            if (question.type === TYPE_SINGLE) {
                                const selected = form.querySelector('input[name="q' + qIndex + '"]:checked');
                                if (selected && question.options[Number(selected.value)].correct) {
                                    isCorrect = true;
                                }
                                highlightOptions(card, question);
                            } else if (question.type === TYPE_MULTIPLE) {
                                const checked = Array.from(form.querySelectorAll('input[name="q' + qIndex + '"]:checked'))
                                    .map(cb => Number(cb.value))
                                    .sort((a, b) => a - b);
                                const correct = question.options
                                    .map((option, index) => option.correct ? index : -1)
                                    .filter(index => index >= 0)
                                    .sort((a, b) => a - b);
                                if (JSON.stringify(checked) === JSON.stringify(correct)) {
                                    isCorrect = true;
                                }
                                highlightOptions(card, question);
                            } else if (question.type === TYPE_TEXT) {
                                const input = form.querySelector('input[name="q' + qIndex + '"]');
                                if (input.value.trim().toLowerCase() === question.textAnswer.trim().toLowerCase()) {
                                    isCorrect = true;
                                    input.classList.add('is-correct');
                                } else {
                                    input.classList.add('is-wrong');
                                }
                            }

                            if (isCorrect) score++;
                        });

                        const allCorrect = score === total;
                        resultContainer.innerHTML = '<div class="result-box show '
                            + (allCorrect ? 'correct' : 'incorrect') + '">'
                            + (allCorrect
                                ? 'Excellent! All answers are correct.'
                                : 'You answered ' + score + ' out of ' + total + ' questions correctly.')
                            + '</div>';
                        resultContainer.scrollIntoView({ behavior: 'smooth', block: 'center' });
                    }

                    function highlightOptions(card, question) {
                        const labels = card.querySelectorAll('.option-label');
                        labels.forEach((label, index) => {
                            const input = label.querySelector('input');
                            if (question.options[index].correct) {
                                label.classList.add('is-correct');
                            } else if (input.checked) {
                                label.classList.add('is-wrong');
                            }
                        });
                    }

                    renderQuiz();
                </script>
            </body>
            </html>
            """;
}
