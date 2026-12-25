# QUIZ ARENA — Java OOP Quiz Management System

A gaming-inspired **Quiz Arena** built on top of a Core Java OOP Quiz Management
System. Java handles the question bank, quiz generation, answer evaluation,
grading and result storage; a lightweight server built into the JDK serves a
neon web UI. Quiz history and progress are saved in the browser with
`localStorage`.

The original menu-driven Java console app is still included as a fallback CLI.

**No frameworks, no database, no paid AI API and no login required.**

| Dashboard | Quiz Forge (local AI-style generator) |
|---|---|
| ![Dashboard](docs/screenshots/06-dashboard-filled.png) | ![Quiz Forge](docs/screenshots/02-quiz-forge.png) |
| **Live gameplay** | **Results and answer review** |
| ![Gameplay](docs/screenshots/03-quiz-gameplay.png) | ![Results](docs/screenshots/04-results.png) |
| **Progress and history** | **Mobile layout** |
| ![Progress](docs/screenshots/05-progress.png) | ![Mobile](docs/screenshots/09-mobile-dashboard.png) |

More screenshots (empty dashboard, timeout result, mobile menu) are in
[`docs/screenshots/`](docs/screenshots/).

---

## What Was Upgraded

The earlier console-only project already had `Person`/`Student`/`Admin`,
`Question`, `AnswerReview`, `QuizResult`, `Grade`, `Evaluator`,
`ScoreEvaluator`, `DataStore<T>` and `InvalidQuizException`. The upgrade keeps
and reuses those classes, then adds:

| New / upgraded file | Purpose |
|---|---|
| `Topic.java`, `Difficulty.java` | Enums for 3 topics and 3 difficulty levels (with timers) |
| `Quiz.java` | One generated 5-question round with a unique `ARENA-n` id and time limit |
| `QuestionBank.java` | Offline "AI-style" generator with **45 curated questions** (3 topics × 3 difficulties × 5); shuffles questions and options |
| `QuizManager.java` | Replaces `QuizService`; adds generated quiz sessions, retrieval, submission and `DataStore<Quiz>` storage while keeping manual console mode |
| `QuizArenaServer.java` | JDK-built-in HTTP server (`com.sun.net.httpserver.HttpServer`) serving `web/` and the quiz API |
| `AnswerReview.java`, `ScoreEvaluator.java` | Accept `0` = unanswered (for timeout auto-submit); unanswered is always scored wrong |
| `web/` | Dark neon single-page frontend: dashboard, Quiz Forge, gameplay, results, progress |
| `test/QuizSystemTest.java` | Expanded from 15 to **19 tests**, all passing |

---

## Features

### Home Dashboard
- **QUIZ ARENA** hero with a **Start Quiz** button and a quick link to Progress.
- Player rank HUD with average score ring, best score, rounds and streak.
- Stats cards: **Total Quizzes Played**, **Highest Score**, **Average Score**
  and **Quiz Completion** progress bar (10-round Season 01 goal).
- Sidebar shows live season progress.

### Quiz Gameplay
- 5 multiple-choice questions, each with **4 options**.
- **Previous / Next** buttons, clickable question palette (1–5), and keyboard
  shortcuts: `1`–`4` or `A`–`D` to answer, `←` / `→` to navigate.
- Question and option order are shuffled on every generated round.
- **Live countdown timer** with warning/danger states; when it reaches `00:00`
  the round auto-submits with unanswered questions scored as wrong.
- **Submit Quiz** validation: if any question is unanswered, the quiz shows a
  clear message and jumps to the first unanswered question instead of submitting.

### Results
- **Total score**, **percentage**, **grade**, **correct answers** and
  **incorrect answers** (including unanswered if the timer ran out).
- Full **answer review** for every question: your answer, the correct answer,
  and colour-coded correct / incorrect / unanswered states.
- **Retry Quiz** (same topic and difficulty), **New Challenge** (open the forge)
  and **View Progress** buttons.

### Quiz Forge (Quiz Creator)
- Select one of 3 **topics** and one of 3 **difficulty** levels.
- Styled like an AI generation console with a short step-by-step animation.
- Generates a real quiz from the **predefined local 45-question bank** via
  `POST /api/generate`; correct answers stay on the server and are never sent to
  the browser.
- No API key, internet connection or paid service is used.

### Progress
- **Completed quizzes**, **pending quizzes** (remaining in the 10-round season),
  average score and highest score.
- Season completion **progress bar** with Kickoff / Halfway / Season Clear milestones.
- Simple performance statistics: **accuracy**, **strongest topic**, **current
  streak** and **season rank**.
- Full **quiz history** table (round, date, topic, difficulty, score, percentage,
  grade) with a **Review** button that reopens the saved answer review.
- **Reset Progress** clears browser history after confirmation.

### Extra Polish
- Dark navy/black base with purple + cyan neon accents, glass panels, glowing
  borders, hover transitions and responsive sidebar (desktop → drawer on mobile).
- Reduced-motion support and keyboard-accessible buttons.
- Toast notifications and friendly error messages when the server is unavailable.

---

## College Requirements Satisfied

Detailed explanations are in [`docs/REPORT.md`](docs/REPORT.md#6-college-requirement-mapping).

| College Requirement | How QUIZ ARENA Satisfies It |
|---|---|
| At least 6 Java classes | **19** Java source files in `src/` plus the test class |
| Inheritance | `Student extends Person`, `Admin extends Person` |
| Abstract class | `Person` is abstract with abstract method `getRole()` |
| Interface | `Evaluator` implemented by `ScoreEvaluator` |
| User-defined exception | Checked `InvalidQuizException`, thrown for invalid questions, names, quiz sessions, answers and results |
| Static variable and methods | `QuizResult.nextResultId` / `getTotalResultsCreated()`, `Quiz.nextQuizNumber`, `Question.OPTION_COUNT`, `Grade.fromPercentage()`, `Topic.fromKey()`, `Difficulty.fromKey()` |
| Enum | `Grade`, `Topic`, `Difficulty` enums with fields, constructors and methods |
| Generics | `DataStore<T>` reused for `Question`, `QuizResult` and `Quiz`; unmodifiable snapshots |
| Menu-driven program | Original `QuizApp` console menus (Admin, Student, Results) retained; web UI adds Dashboard / Quiz Forge / Progress navigation |
| Validation and exception handling | Input validation in every model class, quiz/answer validation, server JSON errors, UI validation and timeout flow |
| At least 5 test cases | **19 Java tests** covering scoring, grading, invalid inputs, empty quizzes, storage/retrieval, generation and console flow |
| Report, UML class diagram, test cases | [`docs/REPORT.md`](docs/REPORT.md), [`docs/class-diagram.puml`](docs/class-diagram.puml) and Mermaid diagram in the report |

---

## Tech Stack

| Layer | Technology |
|---|---|
| Core logic | Java 8+ (tested with JDK 21); no external libraries |
| Web server | JDK built-in `com.sun.net.httpserver.HttpServer` |
| Frontend | Vanilla HTML5, CSS3 and JavaScript (no frameworks, no build step) |
| Browser persistence | `localStorage` key `quizArena.history.v1` |
| Tests | Core Java test runner in `test/QuizSystemTest.java` |

---

## Requirements

- **JDK 8 or newer** (tested with JDK 21)
- A terminal / command prompt and a modern web browser
- Nothing else — **Node.js, npm and external libraries are not needed** to build or run the project

Check Java is available:

```bat
java -version
javac -version
```

If these commands are not recognized, install a JDK (for example Eclipse
Temurin or Oracle JDK) and add its `bin` folder to your `PATH`, or use the full
path to `javac` / `java`.

---

## Quick Start (Web UI — Recommended Demo)

Open a terminal **in the `QuizManagementSystem` project folder** (the folder
containing `src`, `web`, `docs`).

### Windows

```bat
javac -d out src\*.java
java -cp out QuizArenaServer
```

### macOS / Linux

```bash
javac -d out src/*.java
java -cp out QuizArenaServer
```

The server prints:

```text
==================================================
   QUIZ ARENA is running!
   Open in your browser: http://localhost:8080
   Press Ctrl+C to stop the server.
==================================================
```

Open **<http://localhost:8080>** in your browser.

- **Custom port:** `java -cp out QuizArenaServer 8081` (then open `http://localhost:8081`).
- The server must be started from the project root because it reads `web/` from there.
- If the port is already in use, pass a different port number.
- If you open the `web/index.html` file directly without the server, quizzes
  cannot be generated because the Java API is not running.

### Console Mode (Original Fallback CLI)

```bat
java -cp out QuizApp
```

The console app keeps the original menu-driven flow: Admin can add/view/delete
questions, a student can take the manually created quiz, and results are shown
with a table and answer review. It uses the same `QuizManager`, `Evaluator`,
`DataStore<T>` and exception classes as the web server.

---

## How to Play

1. **Dashboard:** click **Start Quiz** to start a round with the last selected
   Forge settings (Core Java / Easy by default), or open **Quiz Forge** to pick a
   topic and difficulty first.
2. **Quiz Forge:** choose a topic and difficulty, then click **Generate Quiz**.
   The local engine selects 5 questions from the 45-question bank and shuffles
   questions and options.
3. **Play:** select one of the four options per question. Use **Previous**,
   **Next** or the numbered palette to move around. The timer keeps running
   across all 5 questions.
4. **Submit:** if every question is answered, answers are sent to
   `POST /api/submit` for evaluation. If any are unanswered, the app alerts you
   and jumps to the first unanswered question. If time runs out, the quiz
   auto-submits and unanswered questions score zero.
5. **Results:** view score, percentage, grade, counts and the full answer review.
   Use **Retry Quiz** to generate another round with the same topic/difficulty.
6. **Progress:** see completed and pending quizzes, the completion bar,
   statistics, and history. Click **Review** on any history row to reopen that
   answer review, or **Reset Progress** to clear local history.

### Topics and Difficulty

| Topic key | Topic | Focus |
|---|---|---|
| `core-java` | Core Java | Syntax, data types, strings, flow, exceptions |
| `oop` | OOP Concepts | Classes, inheritance, polymorphism, abstraction |
| `collections` | Collections & Generics | Lists, maps, sets, generics, iterators |

| Difficulty key | Level | Time per question | Total for 5 questions |
|---|---|---|---|
| `easy` | Easy | 35 s | 2 min 55 s |
| `medium` | Medium | 30 s | 2 min 30 s |
| `hard` | Hard | 25 s | 2 min 05 s |

Each of the 9 topic/difficulty pools has exactly 5 questions, so every generated
round covers all 5 questions in that pool with shuffled order.

### Grading Scale

| Percentage | Grade | Description |
|---|---|---|
| 90 – 100 | `A` | Excellent |
| 75 – 89.99 | `B` | Good |
| 60 – 74.99 | `C` | Average |
| 40 – 59.99 | `D` | Needs Improvement |
| Below 40 | `F` | Fail |

---

## Project Structure

```text
QuizManagementSystem/
├── README.md
├── src/
│   ├── Admin.java
│   ├── AnswerReview.java
│   ├── DataStore.java
│   ├── Difficulty.java
│   ├── Evaluator.java
│   ├── Grade.java
│   ├── InputHelper.java
│   ├── InvalidQuizException.java
│   ├── Person.java
│   ├── Question.java
│   ├── QuestionBank.java
│   ├── Quiz.java
│   ├── QuizApp.java
│   ├── QuizArenaServer.java
│   ├── QuizManager.java
│   ├── QuizResult.java
│   ├── ScoreEvaluator.java
│   ├── Student.java
│   └── Topic.java
├── web/
│   ├── index.html
│   ├── styles.css
│   ├── app.js
│   └── favicon.svg
├── test/
│   └── QuizSystemTest.java
└── docs/
    ├── REPORT.md
    ├── class-diagram.puml
    └── screenshots/
```

### Main Java Classes

| File | Role |
|---|---|
| `Person.java` | Abstract base class storing and validating a name; abstract `getRole()` |
| `Admin.java`, `Student.java` | Concrete subclasses with roles `Admin` and `Student` |
| `Question.java` | Validated MCQ with exactly 4 options and a 1-based correct option; defensive copies |
| `QuestionBank.java` | Offline generator holding the 45-question bank; selects and shuffles questions/options |
| `Quiz.java` | Generated round (`ARENA-n`), topic, difficulty, questions and total time limit |
| `QuizManager.java` | Creates/retrieves generated quizzes, submits answers, stores questions/quizzes/results in `DataStore<T>` |
| `AnswerReview.java` | One question's selected answer (0 = unanswered), correct answer and correctness flag |
| `Evaluator.java`, `ScoreEvaluator.java` | Interface and implementation that validate answers and build a `QuizResult` |
| `QuizResult.java` | Immutable result with score, percentage, grade, reviews, auto-increment id and static counter |
| `Grade.java`, `Topic.java`, `Difficulty.java` | Enums with labels/descriptions/timers and static `from...()` lookups |
| `DataStore.java` | Generic in-memory container `DataStore<T>` returning unmodifiable snapshots |
| `InvalidQuizException.java` | Checked custom exception for all invalid quiz operations |
| `QuizArenaServer.java` | Web server and JSON API endpoints |
| `QuizApp.java`, `InputHelper.java` | Original menu-driven console app and validated input helper |

---

## REST API (Used by the Web UI)

The Java server exposes form-encoded `POST` endpoints and static files:

| Method & path | Input | Output |
|---|---|---|
| `POST /api/generate` | `topic` (`core-java` / `oop` / `collections`), `difficulty` (`easy` / `medium` / `hard`) | `quizId`, topic/difficulty metadata, `timeLimitSeconds`, `questionCount`, and `questions` (text + 4 options only — **no answers**) |
| `POST /api/submit` | `quizId`, `student`, `answers` (comma-separated, 1–4 per question or `0` if unanswered) | `resultId`, student, topic/difficulty, score, total, wrong, percentage, grade, gradeDescription, and `reviews` with correct answers |
| `GET /api/health` | — | `{"status":"ok"}` |
| `GET /`, `/styles.css`, `/app.js`, `/favicon.svg` | — | Files from `web/` |

Invalid topics, difficulties, quiz ids, answer counts/ranges or missing fields
return HTTP `400` with a JSON error such as:

```json
{"error":"Unknown topic 'python'. Valid topics: core-java, oop, collections."}
```

Example API check from a terminal (with the server running):

```bash
curl -X POST http://localhost:8080/api/generate -d "topic=oop&difficulty=medium"
```

---

## Persistence and Data Flow

1. **Question bank:** fixed in `QuestionBank.java` (45 questions).
2. **Generated quiz sessions:** stored in `QuizManager`'s in-memory
   `DataStore<Quiz>`; correct answers never leave the server until submission.
3. **Results:** stored in the server's `DataStore<QuizResult>` for that server run,
   and completed rounds are also saved in the browser under
   `localStorage["quizArena.history.v1"]` (newest 50 rounds persisted).
4. **Progress:** the Dashboard and Progress page calculate all statistics from
   the browser's stored history.
5. **Reset:** **Reset Progress** removes the browser history; it does not delete
   the fixed question bank.

Server memory is cleared when `QuizArenaServer` stops. If the server restarts
while a quiz is in progress, submitting it returns a friendly "Quiz not found"
error; generate a new quiz instead.

---

## Testing

The project includes **19 automated Java tests** in
`test/QuizSystemTest.java` (no JUnit required) and they all pass.

### Run the Tests

**Windows:**

```bat
javac -d out src\*.java
javac -cp out -d out test\*.java
java -cp out QuizSystemTest
```

**macOS / Linux:**

```bash
javac -d out src/*.java
javac -cp out -d out test/*.java
java -cp out QuizSystemTest
```

Expected final output:

```text
Tests passed: 19
Tests failed: 0
Total tests : 19
RESULT: ALL TESTS PASSED
```

### Test Case Summary

| # | Test case | Expected result |
|---|---|---|
| 1 | Question stores valid data and copies options | Valid question accepted, trimmed, options copied; option 5 throws `IllegalArgumentException` |
| 2 | Blank question text is rejected | `null` / blank text throws `InvalidQuizException` |
| 3 | Invalid options are rejected | Wrong count, blank, null or duplicate options throw `InvalidQuizException` |
| 4 | Invalid correct option is rejected | Options `0`, `5`, `-2` throw `InvalidQuizException` |
| 5 | Inheritance, roles and name validation | `Student`/`Admin` are `Person` subclasses with correct roles; blank/null names rejected |
| 6 | Grade enum and static method | Boundary percentages map to A/B/C/D/F; descriptions correct; invalid percentages rejected |
| 7 | All-correct quiz evaluation | 3/3 → 100%, grade A, 0 wrong, all reviews correct |
| 8 | Partial score and answer review | 2/3 → 66.67%, grade C, wrong review shows selected and correct answers |
| 9 | Invalid evaluation inputs are rejected | Null/empty inputs, wrong answer count, negative/above-range/null answers rejected |
| 10 | QuizResult validation and static counter | Invalid result rejected; ids increment; counter unchanged on failure; reviews unmodifiable |
| 11 | Generic DataStore works with different types | `DataStore<String>` and `DataStore<Question>` add/get/remove; snapshot unmodifiable; invalid operations fail |
| 12 | QuizManager stores questions and results | Two questions added, attempts scored 100% and 50%, results stored in order |
| 13 | QuizManager rejects invalid requests | Invalid add/delete/submit requests throw and store nothing |
| 14 | Full console flow (admin, student, results) | Scripted console session adds/views questions, validates input, scores 1/2 = 50% grade D, shows review/results and exits |
| 15 | End of input exits cleanly | Empty input and EOF inside admin menu exit gracefully without looping |
| 16 | Unanswered answers (0) are accepted and scored wrong | `0` accepted as "Not answered", counted wrong, 1/3 = grade F; option 5 and null question rejected |
| 17 | Topic and Difficulty enums | Keys map to enum values (trimmed, case-insensitive); timers 35/30/25 s; unknown keys rejected |
| 18 | QuestionBank has 45 questions and generates valid rounds | 9 pools of 5 = 45; every generated quiz has 5 valid shuffled questions; invalid requests rejected |
| 19 | Generated Arena quiz flow, storage and validation | Generated quiz has unique id, 5 questions and correct time limit; all-correct = 100% A, all-wrong/unanswered = 0% F; results stored; unknown ids/counts/answers rejected without storing |

Detailed test data, API checks and browser end-to-end verification results are
documented in [`docs/REPORT.md`](docs/REPORT.md#10-test-cases-and-expected-results).

---

## Notes and Limitations

- The "AI" Quiz Forge is intentionally an **offline rule/random-selection engine**
  over a fixed 45-question bank — no paid AI API or internet is required.
- The web demo uses a single local player named **Player One** and has no
  login/registration, as required.
- The project uses **in-memory** server storage and **browser localStorage** only;
  there is no database or backend framework.
- Web progress is stored per browser and is not shared across devices.
- The console app does not have an admin password; this keeps the classroom demo
  simple and focused on OOP concepts.
- If `java`/`javac` are not on `PATH`, run them using the full path to the JDK
  `bin` folder (for example `"C:\Program Files\Java\jdk-21\bin\javac.exe"`).

---

## Documentation

- [`docs/REPORT.md`](docs/REPORT.md) — short project report, architecture, UML
  diagram (Mermaid), requirement mapping, test cases and expected/actual results.
- [`docs/class-diagram.puml`](docs/class-diagram.puml) — PlantUML class diagram.
- [`docs/screenshots/`](docs/screenshots/) — screenshots used in this README and report.
