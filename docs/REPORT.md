# QUIZ ARENA — Project Report

**Java OOP Microproject — Quiz Management System (Web + Console Upgrade)**

- **Project folder:** `QuizManagementSystem/`
- **Core language:** Java 8+ (tested with JDK 21 and `--release 8`)
- **UI:** Vanilla HTML5, CSS3, JavaScript (no frameworks or libraries)
- **Server:** JDK built-in `com.sun.net.httpserver.HttpServer`
- **Persistence:** In-memory Java `DataStore<T>` + browser `localStorage`
- **Automated tests:** 19 Java tests, all passing

---

## 1. Abstract

QUIZ ARENA is a gaming-inspired quiz application built on a Core Java
Object-Oriented Programming project. Users choose a Java topic and difficulty
in an AI-style **Quiz Forge**, play a timed 5-question multiple-choice round,
receive an instant score, percentage, grade and full answer review, and track
their progress and quiz history over a 10-round season.

The project upgrades an existing console-only Quiz Management System instead of
discarding it. The original domain classes (`Person`, `Student`, `Admin`,
`Question`, `AnswerReview`, `QuizResult`, `Grade`, `Evaluator`,
`ScoreEvaluator`, `DataStore<T>`, `InvalidQuizException`) are preserved and
extended. New Java classes add topics, difficulty levels, a generated quiz
session and a 45-question offline question bank. A lightweight HTTP server
written using only the JDK exposes the Java logic to a dark neon web interface,
while the original menu-driven `QuizApp` remains available as a fallback CLI.

No database, framework, login/registration system, multiplayer service or paid
AI API is used.

---

## 2. Objectives

1. Upgrade the existing Java OOP console project into a complete, working,
   presentation-ready **Quiz Arena** demo.
2. Deliver all required screens: Home Dashboard, Quiz Gameplay, Results,
   Quiz Creator (Forge) and Progress/History.
3. Satisfy every college OOP requirement: at least six Java classes,
   inheritance, abstract class, interface, user-defined exception, static
   variable/method, enum, generics, menu-driven flow, validation, tests, report
   and UML class diagram.
4. Keep the setup simple: compile with `javac`, run with `java`, open the
   browser, and use no external runtime libraries.
5. Validate the result with automated Java tests, API checks and a full browser
   end-to-end run.

---

## 3. Existing System and Upgrade Summary

The original project was a menu-driven Java console application in which an
Admin could add, view and delete questions and a Student could take a quiz and
view results.

| Area | Earlier console project | Upgraded QUIZ ARENA |
|---|---|---|
| Entry point | `QuizApp` console menus | `QuizArenaServer` (web UI) + `QuizApp` still available |
| Questions | Entered manually by Admin | 45-question built-in bank plus manual console mode |
| Quiz generation | None | `QuestionBank` + `QuizManager` generate shuffled 5-question rounds |
| Difficulty and time | None | `Difficulty` enum with 35/30/25 seconds per question and live countdown |
| Unanswered answers | Rejected as invalid | `0` accepted as unanswered (timeout auto-submit) and scored wrong |
| Result display | Console text | Neon Results screen with score ring, cards and colour-coded answer review |
| Progress | Results table in console | Dashboard stats, season goal bar, performance stats and local history |
| Storage | In-memory only | Server `DataStore<Quiz>` / `DataStore<QuizResult>` + browser `localStorage` |
| Tests | 15 Java tests | 19 Java tests, all passing |

---

## 4. System Architecture

QUIZ ARENA uses three simple layers:

1. **Presentation layer (`web/`)** — `index.html`, `styles.css` and `app.js`
   render the single-page interface, countdown timer, answer review, progress
   charts and local history.
2. **Server layer (`QuizArenaServer.java`)** — serves static files and exposes
   JSON endpoints `/api/generate`, `/api/submit` and `/api/health`; converts
   `InvalidQuizException` into friendly HTTP `400` JSON errors.
3. **Core OOP layer (`src/*.java`)** — `QuizManager` coordinates
   `QuestionBank`, `Quiz`, `Evaluator`/`ScoreEvaluator`, `QuizResult`,
   `AnswerReview`, enums and generic `DataStore<T>` objects.

```text
+---------------------------- Browser (web/) ----------------------------+
|  index.html + styles.css + app.js                                      |
|  Dashboard | Quiz Forge | Gameplay | Results | Progress                |
|  localStorage["quizArena.history.v1"]  <- completed rounds/history     |
+---------------------------+---------------------------+----------------+
                            | POST /api/generate        | POST /api/submit
                            v                           v
+----------------------- QuizArenaServer (JDK HttpServer) --------------+
|  Serves web/ files + JSON API; catches InvalidQuizException -> 400    |
+---------------------------+---------------------------+----------------+
                            v                           v
             QuizManager.createGeneratedQuiz     QuizManager.submitGeneratedQuiz
                            |                           |
                  QuestionBank (45 Qs)          Evaluator / ScoreEvaluator
                            |                           |
               Quiz -> DataStore<Quiz>      QuizResult -> DataStore<QuizResult>
```

**Important design choice:** the browser receives question text and options,
but **never receives correct answers** before submission. Answers are evaluated
on the server by the Java classes, and the correct answers are returned only in
the final result review.

---

## 5. Class Diagram (UML)

The Mermaid diagram below shows the main classes, interfaces, enums and their
relationships. A more detailed PlantUML version with fields, constructors and
methods is available at [`class-diagram.puml`](class-diagram.puml).

```mermaid
classDiagram
    direction TB

    class Person {
        <<abstract>>
        -String name
        +getName() String
        +getRole() String
    }
    class Student {
        +getRole() String
    }
    class Admin {
        +getRole() String
    }
    Person <|-- Student
    Person <|-- Admin

    class Question {
        +int OPTION_COUNT
        -String questionText
        -String[] options
        -int correctOption
        +getOptions() String[]
        +getOption(int) String
        +getCorrectOption() int
        +getCorrectAnswer() String
        +isCorrect(int) boolean
    }

    class Topic {
        <<enumeration>>
        CORE_JAVA
        OOP
        COLLECTIONS
        +fromKey(String) Topic
    }
    class Difficulty {
        <<enumeration>>
        EASY
        MEDIUM
        HARD
        +getSecondsPerQuestion() int
        +fromKey(String) Difficulty
    }
    class Grade {
        <<enumeration>>
        A
        B
        C
        D
        F
        +getDescription() String
        +fromPercentage(double) Grade
    }

    class Quiz {
        -String quizId
        -Topic topic
        -Difficulty difficulty
        -List~Question~ questions
        -int timeLimitSeconds
        +getQuizId() String
        +getQuestionCount() int
        +getTimeLimitSeconds() int
    }

    class QuestionBank {
        -Map pools
        +generateQuestions(Topic, Difficulty, int, Random) List~Question~
        +poolSize(Topic, Difficulty) int
        +totalQuestions() int
    }

    class AnswerReview {
        +int UNANSWERED
        -Question question
        -int selectedOption
        -boolean correct
        +getSelectedOption() int
        +getSelectedAnswer() String
        +getCorrectAnswer() String
        +isCorrect() boolean
    }

    class QuizResult {
        -int resultId
        -String studentName
        -List~AnswerReview~ reviews
        -int correctAnswers
        -double percentage
        -Grade grade
        +getPercentage() double
        +getGrade() Grade
        +getTotalResultsCreated() int
    }

    class Evaluator {
        <<interface>>
        +evaluate(Student, List~Question~, List~Integer~) QuizResult
    }
    class ScoreEvaluator {
        +evaluate(Student, List~Question~, List~Integer~) QuizResult
    }
    Evaluator <|.. ScoreEvaluator

    class DataStore~T~ {
        -List~T~ items
        +add(T) void
        +get(int) T
        +remove(int) T
        +getAll() List~T~
        +size() int
        +isEmpty() boolean
    }

    class QuizManager {
        -DataStore~Question~ questionStore
        -DataStore~QuizResult~ resultStore
        -DataStore~Quiz~ quizStore
        -Evaluator evaluator
        -QuestionBank questionBank
        +addQuestion(Question) void
        +deleteQuestion(int) Question
        +submitQuiz(Student, List~Integer~) QuizResult
        +createGeneratedQuiz(Topic, Difficulty) Quiz
        +submitGeneratedQuiz(String, String, List~Integer~) QuizResult
        +getQuiz(String) Quiz
        +getResults() List~QuizResult~
    }

    class InvalidQuizException {
        <<exception>>
    }

    class QuizArenaServer {
        -QuizManager quizManager
        +main(String[]) void
    }
    class QuizApp {
        -QuizManager quizManager
        +main(String[]) void
    }

    QuizManager o-- QuestionBank : uses
    QuizManager o-- Evaluator : evaluates through
    QuizManager o-- DataStore~T~ : uses for Questions, Quizzes, Results
    QuizManager ..> Quiz : creates / finds
    QuizManager ..> QuizResult : stores
    QuizManager ..> Topic
    QuizManager ..> Difficulty

    QuestionBank ..> Question : selects and shuffles
    QuestionBank ..> Topic
    QuestionBank ..> Difficulty

    Quiz *-- "5" Question : contains
    Quiz --> Topic
    Quiz --> Difficulty

    ScoreEvaluator ..> AnswerReview : creates
    ScoreEvaluator ..> QuizResult : creates
    AnswerReview --> Question
    QuizResult "1" *-- "1..*" AnswerReview : contains
    QuizResult --> Grade

    QuizArenaServer --> QuizManager
    QuizApp --> QuizManager
    QuizApp --> Admin
    InvalidQuizException ..> Person : thrown by validation
```

**Diagram notes**

- `Person` is abstract and declares abstract `getRole()`; `Student` and `Admin`
  override it with `"Student"` and `"Admin"`.
- `Evaluator` is an interface; `ScoreEvaluator` implements it and is referenced
  by `QuizManager` through the interface type.
- `DataStore<T>` is a generic container instantiated as
  `DataStore<Question>`, `DataStore<QuizResult>` and `DataStore<Quiz>`.
- Static members (omitted from the boxes above for readability):
  `Quiz.nextQuizNumber`, `QuizResult.nextResultId`,
  `QuizResult.getTotalResultsCreated()`,
  `Question.OPTION_COUNT`, `QuizManager.GENERATED_QUESTION_COUNT`,
  `Grade.fromPercentage()`, `Topic.fromKey()` and `Difficulty.fromKey()`.

---

## 6. College Requirement Mapping

| # | College Requirement | How QUIZ ARENA Satisfies It | Key File(s) |
|---|---|---|---|
| 1 | **At least 6 Java classes** | The project has **19 Java source files** in `src/`: 15 classes, 1 interface, 3 enums, plus the test class. | `src/*.java`, `test/QuizSystemTest.java` |
| 2 | **Inheritance** | `Student` and `Admin` extend `Person`, reuse its validated `name` field and `getName()`, and override `getRole()`. | `Person.java`, `Student.java`, `Admin.java` |
| 3 | **Abstract class** | `Person` is declared `abstract`, has a protected constructor and abstract method `getRole()`, so it cannot be instantiated directly. | `Person.java` |
| 4 | **Interface** | `Evaluator` declares `evaluate(...)`; `ScoreEvaluator` implements it. `QuizManager` stores the evaluator as an `Evaluator` reference, demonstrating abstraction/polymorphism. | `Evaluator.java`, `ScoreEvaluator.java`, `QuizManager.java` |
| 5 | **User-defined exception** | `InvalidQuizException extends Exception` is a checked custom exception thrown by validation in `Person`, `Question`, `AnswerReview`, `QuizResult`, `Quiz`, `QuestionBank`, `Topic`, `Difficulty`, `ScoreEvaluator` and `QuizManager`. The server catches it and returns HTTP `400` JSON errors; the console/UI display friendly messages. | `InvalidQuizException.java` and all validation classes |
| 6 | **Static variable** | `QuizResult.nextResultId` auto-increments result ids; `Quiz.nextQuizNumber` generates unique `ARENA-n` quiz ids; `Question.OPTION_COUNT = 4`; `QuizManager.GENERATED_QUESTION_COUNT = 5`. | `QuizResult.java`, `Quiz.java`, `Question.java`, `QuizManager.java` |
| 7 | **Static method** | `Grade.fromPercentage(double)`, `QuizResult.getTotalResultsCreated()`, `Topic.fromKey(String)`, `Difficulty.fromKey(String)` and `main()` methods. | `Grade.java`, `QuizResult.java`, `Topic.java`, `Difficulty.java` |
| 8 | **Enum** | Three enums with fields, constructors and methods: `Grade` (A/B/C/D/F + descriptions + threshold lookup), `Topic` (3 topics with key/label/tagline), `Difficulty` (3 levels with seconds per question). | `Grade.java`, `Topic.java`, `Difficulty.java` |
| 9 | **Generics** | `DataStore<T>` stores any type safely and returns unmodifiable snapshots. Used as `DataStore<Question>`, `DataStore<QuizResult>` and `DataStore<Quiz>` in `QuizManager`; tested with `String` and `Question`. | `DataStore.java`, `QuizManager.java`, test 11 |
| 10 | **Menu-driven application** | The original `QuizApp` console loop provides Main / Admin / Student / Results menus with numbered choices and validation. The web UI provides sidebar navigation between Dashboard, Quiz Forge and Progress, plus Gameplay and Results screens. | `QuizApp.java`, `web/index.html`, `web/app.js` |
| 11 | **Validation and exception handling** | Question text/options/correct option are validated (non-empty, exactly 4 unique options, correct option 1–4); names must be non-empty; answers must match question count and be in `0..4`; empty quizzes and unknown quiz ids are rejected; server input parsing returns 400 errors; UI blocks incomplete submissions, jumps to the first unanswered question, and handles timeout/network failure gracefully. | All model classes, `QuizArenaServer.java`, `web/app.js` |
| 12 | **At least 5 test cases** | **19 automated Java tests** (no JUnit needed) cover scoring, grading, invalid answers, empty quizzes, result storage/retrieval, generics, enums, question bank completeness, generated quiz flow and console end-to-end flow. All pass. | `test/QuizSystemTest.java` |
| 13 | **Report and UML class diagram** | This report, PlantUML diagram, README with setup/run/API/test steps and screenshots. | `docs/REPORT.md`, `docs/class-diagram.puml`, `README.md` |
| 14 | **Additional OOP principles** | Encapsulation (private fields, getters, defensive copies/unmodifiable lists), abstraction (`Person`, `Evaluator`), polymorphism (`getRole()`, `Evaluator` reference), composition (`Quiz` owns questions, `QuizResult` owns reviews). | All model classes |

**Required test-case coverage map**

| Required test area | Covered by |
|---|---|
| Correct score calculation | Java tests 7, 8, 12, 19; browser result 4/5 = 80% |
| Grade calculation | Java tests 6, 8, 12, 19 (boundaries and A/F results) |
| Invalid answer / input validation | Java tests 3, 4, 9, 13, 16, 17, 18, 19; API 400 checks |
| Empty quiz handling | Java tests 9, 13, 19 (`new Quiz` with empty list rejected) |
| Result storage and retrieval | Java tests 10, 12, 19 (`getResults()`, unmodifiable list, static counter); progress history Review reopens saved result |
| Result storage/retrieval in UI | Progress page history table + Review button; localStorage key `quizArena.history.v1` |

---

## 7. Module Description

| Module | Files | Responsibility |
|---|---|---|
| People | `Person`, `Student`, `Admin` | Inheritance and role identity |
| Question model | `Question`, `QuestionBank` | Validate MCQs; offline bank of 45 questions; shuffle selection and options |
| Quiz session | `Quiz`, `Topic`, `Difficulty` | Generated round id, topic, difficulty, 5 questions and total timer |
| Evaluation | `Evaluator`, `ScoreEvaluator`, `AnswerReview`, `QuizResult`, `Grade` | Validate answers, compute correctness, score, percentage, grade and review; static result ids |
| Storage and logic | `DataStore<T>`, `QuizManager`, `InvalidQuizException` | Generic in-memory stores; manual question CRUD; generated quiz sessions; submission and result storage; custom checked exception |
| Web server | `QuizArenaServer` | Static file serving, request parsing, JSON generation, API errors |
| Web frontend | `web/index.html`, `web/styles.css`, `web/app.js`, `web/favicon.svg` | Single-page UI, timer, result rendering, forge animation, localStorage history, responsive layout |
| Console fallback | `QuizApp`, `InputHelper` | Menu-driven Admin/Student/Results console program |
| Tests and docs | `test/QuizSystemTest.java`, `README.md`, `docs/*` | Automated verification and documentation |

---

## 8. Working of Key Features

### 8.1 Local AI-style Quiz Generation

1. The user chooses a topic (`core-java`, `oop`, `collections`) and difficulty
   (`easy`, `medium`, `hard`) in the Quiz Forge.
2. The frontend shows a short terminal-style generation animation, then sends
   `POST /api/generate` with `topic` and `difficulty`.
3. `QuizArenaServer` converts the keys with `Topic.fromKey()` and
   `Difficulty.fromKey()` and calls `QuizManager.createGeneratedQuiz(...)`.
4. `QuestionBank` contains 9 pools (3 topics × 3 difficulties), each with
   exactly 5 validated `Question` objects (45 total). It shuffles the pool,
   selects 5 questions and creates a shuffled copy of each question's four
   options while keeping the correct option index correct.
5. `Quiz` assigns a unique id (`ARENA-1`, `ARENA-2`, ...), computes
   `timeLimitSeconds = 5 × secondsPerQuestion`, and stores an unmodifiable
   question list.
6. `QuizManager` stores the quiz in `DataStore<Quiz>`. The JSON response sent to
   the browser intentionally omits `correctOption`, so answers cannot be read
   from the page source.
7. This is an offline curated generator, not a paid AI service; the AI-style
   design is only the presentation of the Quiz Forge panel.

### 8.2 Attempt, Timer and Evaluation

- The browser keeps the selected option for each question (0 = unanswered) and
  uses a deadline-based timer with a progress bar.
- Timer states: normal (cyan), warning at ≤ 30 s (amber) and danger at ≤ 15 s
  (red). At `00:00` the app auto-submits with unanswered questions set to 0.
- Clicking **Submit Quiz** first validates that every question is answered. If
  any are missing, it shows an alert, jumps to the first unanswered question and
  does not submit.
- On valid submit, `POST /api/submit` sends `quizId`, `student` and a
  comma-separated `answers` list (1–4, or 0 for unanswered).
- `QuizManager.submitGeneratedQuiz(...)` looks up the stored `Quiz`, creates a
  `Student` (which validates the name), and delegates to the `Evaluator`
  (`ScoreEvaluator`).
- `ScoreEvaluator` validates student, question list, answer count and each
  answer in `0..4`, builds an `AnswerReview` per question and returns an
  immutable `QuizResult`. An answer of 0 is always wrong and displayed as
  "Not answered".
- `QuizResult` computes correct count, wrong count, percentage and `Grade`
  (`A ≥ 90`, `B ≥ 75`, `C ≥ 60`, `D ≥ 40`, otherwise `F`). The result is stored
  in `DataStore<QuizResult>` and returned with the full answer review.
- On the client, the result is saved to localStorage and the Results screen
  displays a score ring, summary cards, colour-coded review and actions:
  **Retry Quiz**, **New Challenge** and **View Progress**.

### 8.3 Progress and History

- Every completed round (automatically submitted or manual) is saved to
  `localStorage["quizArena.history.v1"]` with result id, student, topic,
  difficulty, score, percentage, grade, full reviews and timestamp.
- The newest 50 rounds are persisted by `saveHistory()`; invalid stored data is
  ignored safely when loading.
- Dashboard computes total played, highest score, average score, completion
  progress (out of 10 rounds for Season 01), rank, streak and best round.
- Progress page computes completed/pending quizzes, accuracy, strongest topic,
  current streak, season rank, milestone states and the full history table.
- **Review** reopens any stored round's answer review. **Reset Progress** clears
  history after a confirmation prompt.

---

## 9. API and Persistence Details

| Endpoint | Request (form-urlencoded) | Response |
|---|---|---|
| `GET /api/health` | — | `{"status":"ok"}` |
| `POST /api/generate` | `topic`, `difficulty` | `quizId`, topic/difficulty labels, `timeLimitSeconds`, `questionCount`, `questions[]` with `text` and 4 `options` only (no correct answer) |
| `POST /api/submit` | `quizId`, `student`, `answers` (e.g. `1,2,0,4,1`) | `resultId`, `studentName`, topic/difficulty, `score`, `total`, `wrong`, `percentage`, `grade`, `gradeDescription`, `reviews[]` with correct answers and `isCorrect` |
| `GET /`, `/index.html`, `/styles.css`, `/app.js`, `/favicon.svg` | — | Static frontend files from `web/` |

Errors are returned as JSON with HTTP `400`, for example:

```json
{"error":"Unknown topic 'python'. Valid topics: core-java, oop, collections."}
```

**Storage summary**

- `QuestionBank` holds the fixed 45-question bank in memory.
- `QuizManager` uses `DataStore<Question>`, `DataStore<Quiz>` and
  `DataStore<QuizResult>`; data resets when the server stops.
- Browser localStorage key: `quizArena.history.v1`.
- No database, login or server-side user profile exists.

---

## 10. Test Cases and Expected Results

### 10.1 Automated Java Test Suite

**Run commands (from the project root):**

```bat
javac -d out src\*.java
javac -cp out -d out test\*.java
java -cp out QuizSystemTest
```

**Actual final output summary:**

```text
Tests passed: 19
Tests failed: 0
Total tests : 19
RESULT: ALL TESTS PASSED
```

**Java 8 compatibility check:** compiling with `javac --release 8 -Xlint:all`
succeeded for both `src` and `test`; all 19 tests passed on the Java 8 target.
The only messages were JDK 21's expected notice that source/target 8 is obsolete.

| # | Test case | Expected result | Actual |
|---|---|---|---|
| 1 | Question stores valid data and copies options | Text trimmed; 4 options; `isCorrect` works; option 5 rejected with `IllegalArgumentException`; external array changes do not affect the question | PASS |
| 2 | Blank question text is rejected | `null` and blank question text throw `InvalidQuizException` | PASS |
| 3 | Invalid options are rejected | Null array, 3 or 5 options, blank/null/duplicate options (case-insensitive) throw `InvalidQuizException` | PASS |
| 4 | Invalid correct option is rejected | Correct option `0`, `5` and `-2` throw `InvalidQuizException` | PASS |
| 5 | Inheritance, roles and name validation | `Student` and `Admin` are instances of `Person`; names trimmed; roles `Student`/`Admin`; blank/null names rejected | PASS |
| 6 | Grade enum and static method | 100/90 → A, 89.99/75 → B, 74.99/60 → C, 59.99/40 → D, 39.99/0 → F; descriptions correct; -1, 100.01, NaN rejected | PASS |
| 7 | All-correct quiz evaluation | 3/3 correct → 100%, grade A, 0 wrong, 3 reviews all correct with expected selected/correct texts | PASS |
| 8 | Partial score and answer review | Answers `1,1,3` against keys `1,2,3` → 2/3 ≈ 66.67%, grade C; wrong review shows selected `Option A`, correct `Option B` | PASS |
| 9 | Invalid evaluation inputs are rejected | Null student/questions/answers, empty question list, wrong answer count, negative answer, answer 5 and null answer all throw `InvalidQuizException` | PASS |
| 10 | QuizResult validation and static counter | Blank name, null/empty/null-containing reviews rejected; counter does not increase on failure; valid results get consecutive ids; counter matches; reviews list unmodifiable | PASS |
| 11 | Generic DataStore works with different types | `DataStore<String>` and `DataStore<Question>` store/get/remove correctly; `getAll()` is unmodifiable; null add and invalid indices fail | PASS |
| 12 | QuizManager stores questions and results | Two questions added; Vamsi scores 2/2 = 100% A; Anu scores 1/2 = 50% D; static result counter rises by 2; both results stored in order; results list unmodifiable | PASS |
| 13 | QuizManager rejects invalid requests | Null question, delete from empty, submit with no questions, null student, delete numbers 0/3, answer-count mismatch rejected; no failed result stored; valid delete returns removed question | PASS |
| 14 | Full console flow (admin, student, results) | Scripted console input adds 2 questions, displays them, rejects non-numeric and out-of-range answers, scores Vamsi 1/2 = 50% grade D, shows review/results summary, saves result and exits with goodbye | PASS |
| 15 | End of input exits cleanly | Empty input and EOF inside Admin menu print the end message and goodbye without looping forever | PASS |
| 16 | Unanswered answers (0) are accepted and scored wrong | `0,2,0` against keys `1,2,3` → 1 correct, 2 wrong, grade F; selected option 0, selected text "Not answered", correct answer still shown, `isCorrect=false`; option 5 and null question rejected | PASS |
| 17 | Topic and Difficulty enums | Keys `core-java`, `oop`, `collections` and `easy`, `medium`, `hard` map correctly (trimmed, case-insensitive); labels/timers 35/30/25; invalid keys rejected | PASS |
| 18 | QuestionBank has 45 questions and generates valid rounds | Total 45; each of 9 pools has 5; every generated round has 5 valid 4-option questions with correct option in 1–4; clearing result does not affect bank; null `Random` works; count 6/0 and null topic/difficulty rejected | PASS |
| 19 | Generated Arena quiz flow, storage and validation | Quiz id starts `ARENA-`; 5 questions; OOP Medium = 150 s; all-correct = 100% A, all-wrong = 0% F, all-zero = 0% with "Not answered"; 3 results stored; unique second quiz id and Hard = 125 s; unknown/blank quiz id, blank student, too few answers, answer 5 rejected without storing; direct `Quiz` constructor rejects null topic/difficulty, null/empty list and null question | PASS |

### 10.2 API and Browser Verification

These checks were run with the server running at `http://localhost:8080`.
API checks used HTTP requests; browser checks used headless Microsoft Edge
driven by a temporary Playwright script (Node.js/Playwright are **not** project
dependencies and are not required by users).

| Check | Steps / input | Expected result | Actual result |
|---|---|---|---|
| API health | `GET /api/health` | HTTP 200, status `ok` | Passed: `{"status":"ok"}` |
| Static files | `GET /`, `/styles.css`, `/app.js` | HTTP 200 with correct content types and non-empty bodies | Passed: HTML 20,590 bytes; CSS 48,017 bytes; JS 46,583 bytes |
| Generate quiz | `POST /api/generate` with `topic=oop&difficulty=medium` | `ARENA-n`, 5 questions, 150 s, no correct answers leaked | Passed: `ARENA-1`, OOP Concepts / Medium, 5 questions, 150 s, no `correct` field |
| Submit with unanswered | `POST /api/submit` for generated quiz with `answers=1,2,0,4,1` | Scored result, unanswered counted wrong, review present | Passed: 4/5, 80%, grade B, 5 reviews; index 2 had `selected=0`, `selectedText="Not answered"` |
| Generate second quiz | `POST /api/generate` with `topic=collections&difficulty=hard` | Unique id, 125 s | Passed: `ARENA-2`, Collections & Generics / Hard, 125 s |
| Invalid topic | `POST /api/generate` with `topic=python&difficulty=easy` | HTTP 400 with clear JSON error | Passed: `HTTP 400`, `{"error":"Unknown topic 'python'. Valid topics: core-java, oop, collections."}` |
| Unknown quiz id | `POST /api/submit` with `quizId=ARENA-999` | HTTP 400, friendly error | Passed: HTTP 400 |
| Wrong answer count | `POST /api/submit` with 3 answers for a 5-question quiz | HTTP 400, no result stored | Passed: HTTP 400 |
| Dashboard UI | Load fresh page with cleared localStorage | Title "QUIZ ARENA", Start Quiz button, zero stats, desktop hides hamburger | Passed |
| Quiz Forge UI | Choose OOP + Medium, inspect summary, click Generate Quiz | Summary shows OOP Concepts / Medium / 02:30; starts a live 5-question Medium OOP round near 02:30 | Passed |
| Submit validation | Click Submit with all questions unanswered | Alert says 5 questions are unanswered; remains on quiz screen | Passed; alert shown with "5 questions are... showing question 1" |
| Gameplay controls | Keyboard `2` selects B; click options, Previous/Next, palette jump, revisit questions | Selection persists; palette marks answered/current; 5 answered before submit | Passed |
| Result screen (4 correct + 1 wrong) | Answer 4 correctly and 1 wrongly, submit | 4/5, 80%, grade B, 4 correct / 1 incorrect cards, 5 review cards, title "Strong run, contender.", Retry button | Passed |
| Retry Quiz | Click Retry Quiz, then try to leave via sidebar | Generates another OOP/Medium round; leaving asks confirmation; abandoned retry saves no history | Passed |
| Progress page | Open Progress after one completed round | 1 completed, 9 pending, 1/10 goal bar, Kickoff milestone reached, 80% accuracy, history row; Review reopens 5 review cards | Passed |
| Dashboard after round | Open Dashboard | 1 quiz played, 80% highest/average, 10% completion, 1/10 sidebar | Passed |
| Timeout auto-submit | Intercept generate response and shorten `timeLimitSeconds` to 3 s (test-only), leave quiz unanswered, wait | Timer reaches 0, auto-submit, Results 0/5 = 0% grade F, 5 "Unanswered" review cards, saved to history | Passed |
| Reset progress | Confirm Reset Progress on Progress page | History cleared, empty state shown, sidebar 0/10 | Passed |
| Dashboard Start Quiz | Click Start Quiz | Starts Core Java / Easy round near 02:55; leaving asks confirmation and saves nothing | Passed |
| Mobile layout (390×844) | Reload, open/close drawer, navigate, check overflow | Drawer opens and closes, navigation works, no horizontal overflow, breadcrumb fits | Passed; overflow = 0 px |
| Console errors | Whole browser session | No uncaught page errors or console errors | Passed; 0 errors |

**Known note:** the timeout test shortens only the client-side timer returned in
the test response; the server still validates the real quiz id and questions,
so the generated result and answer review are genuine.

---

## 11. Screenshots

All screenshots are stored in [`docs/screenshots/`](screenshots/).

| Quiz Forge — OOP / Medium selected | Live gameplay — timer, options, palette |
|---|---|
| ![Quiz Forge](screenshots/02-quiz-forge.png) | ![Gameplay](screenshots/03-quiz-gameplay.png) |
| **Results — 4/5, 80%, grade B, answer review** | **Progress — season goal, stats, history** |
| ![Results](screenshots/04-results.png) | ![Progress](screenshots/05-progress.png) |
| **Dashboard after one completed round** | **Mobile dashboard (390 px wide)** |
| ![Dashboard](screenshots/06-dashboard-filled.png) | ![Mobile dashboard](screenshots/09-mobile-dashboard.png) |

Additional screenshots: `01-dashboard-empty.png` (fresh start),
`07-results-timeout.png` (auto-submitted timeout round with unanswered review)
and `08-mobile-menu.png` (mobile navigation drawer).

---

## 12. Limitations and Future Scope

**Limitations (by design for this microproject):**

- No database, login/registration, multiplayer or external frameworks.
- “AI” generation is an offline curated bank and shuffle algorithm, not a
  language model.
- Web progress is per-browser localStorage; clearing browser storage or using a
  different browser starts a fresh season.
- Server sessions and results are in memory and reset when the server restarts.
- Web mode uses one local player, "Player One"; the console mode still accepts
  a student name.

**Possible future improvements:** JDBC/MySQL persistence, user accounts with
hashed passwords, an admin question editor in the web UI, more topics/questions,
a real AI question generator behind a configurable interface, leaderboards and
timed multiplayer rooms.

---

## 13. Conclusion

QUIZ ARENA successfully upgrades the original Java OOP console project into a
complete, interactive and visually polished quiz game while preserving and
strengthening its core OOP design. It demonstrates abstraction, inheritance,
interfaces, enums, generics, custom exceptions, static members, validation and
menu-driven control flow in a working application. The Java logic is verified
by 19 passing automated tests, API checks and a full browser end-to-end run,
and all required documentation (README, report, UML class diagram and test
cases) is included.

---

## 14. How to Run (Quick Reference)

```bat
cd QuizManagementSystem
javac -d out src\*.java
java -cp out QuizArenaServer
```

Open `http://localhost:8080` in a browser. To run tests:

```bat
javac -cp out -d out test\*.java
java -cp out QuizSystemTest
```

For full setup, features, API and test details, see [`../README.md`](../README.md).
