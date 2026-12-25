import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.Scanner;

/**
 * Simple test runner for the Quiz Management System.
 * It uses only Core Java (no JUnit or other libraries).
 *
 * Run it after compiling the project:
 *   java -cp out QuizSystemTest
 */
public class QuizSystemTest {

    private static int passed = 0;
    private static int failed = 0;

    // A test method can throw any exception; runTest catches it and marks the test as failed.
    private interface TestCase {
        void run() throws Exception;
    }

    public static void main(String[] args) {
        System.out.println("Running Quiz Management System tests...\n");

        runTest("1. Question stores valid data and copies options", QuizSystemTest::testValidQuestion);
        runTest("2. Blank question text is rejected", QuizSystemTest::testBlankQuestionTextRejected);
        runTest("3. Invalid options are rejected", QuizSystemTest::testInvalidOptionsRejected);
        runTest("4. Invalid correct option is rejected", QuizSystemTest::testInvalidCorrectOptionRejected);
        runTest("5. Inheritance, roles and name validation", QuizSystemTest::testPersonInheritanceAndRoles);
        runTest("6. Grade enum and static method", QuizSystemTest::testGradeEnumAndStaticMethod);
        runTest("7. All-correct quiz evaluation", QuizSystemTest::testAllCorrectEvaluation);
        runTest("8. Partial score and answer review", QuizSystemTest::testPartialScoreAndAnswerReview);
        runTest("9. Invalid evaluation inputs are rejected", QuizSystemTest::testInvalidEvaluationInputs);
        runTest("10. QuizResult validation and static counter", QuizSystemTest::testQuizResultValidation);
        runTest("11. Generic DataStore works with different types", QuizSystemTest::testDataStoreGenerics);
        runTest("12. QuizManager stores questions and results", QuizSystemTest::testQuizManagerStoresQuestionsAndResults);
        runTest("13. QuizManager rejects invalid requests", QuizSystemTest::testQuizManagerRejectsInvalidRequests);
        runTest("14. Full console flow (admin, student, results)", QuizSystemTest::testEndToEndConsoleFlow);
        runTest("15. End of input exits cleanly", QuizSystemTest::testEndOfInputExitsCleanly);
        runTest("16. Unanswered answers (0) are accepted and scored wrong", QuizSystemTest::testUnansweredAnswers);
        runTest("17. Topic and Difficulty enums", QuizSystemTest::testTopicAndDifficultyEnums);
        runTest("18. QuestionBank has 45 questions and generates valid rounds", QuizSystemTest::testQuestionBank);
        runTest("19. Generated Arena quiz flow, storage and validation", QuizSystemTest::testGeneratedQuizFlow);

        System.out.println("\n----------------------------------------");
        System.out.println("Tests passed: " + passed);
        System.out.println("Tests failed: " + failed);
        System.out.println("Total tests : " + (passed + failed));

        if (failed > 0) {
            System.out.println("RESULT: SOME TESTS FAILED");
            System.exit(1);
        }
        System.out.println("RESULT: ALL TESTS PASSED");
    }

    // ------------------------------------------------------------------
    // Test runner and assertion helpers
    // ------------------------------------------------------------------

    private static void runTest(String name, TestCase test) {
        try {
            test.run();
            passed++;
            System.out.println("[PASS] " + name);
        } catch (Throwable error) {
            failed++;
            System.out.println("[FAIL] " + name + " -> " + error.getMessage());
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void checkEquals(Object expected, Object actual, String message) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError(message + " Expected <" + expected + "> but was <" + actual + ">");
        }
    }

    private static Question makeQuestion(String text, int correctOption) throws InvalidQuizException {
        return new Question(text, new String[] {"Option A", "Option B", "Option C", "Option D"}, correctOption);
    }

    private static void expectInvalidQuestion(String text, String[] options, int correctOption, String scenario) {
        try {
            new Question(text, options, correctOption);
            throw new AssertionError("Expected InvalidQuizException for: " + scenario);
        } catch (InvalidQuizException expected) {
            // Correct: the invalid question was rejected.
        }
    }

    private static void expectInvalidEvaluation(Student student, List<Question> questions,
            List<Integer> answers, String scenario) {
        try {
            new ScoreEvaluator().evaluate(student, questions, answers);
            throw new AssertionError("Expected InvalidQuizException for: " + scenario);
        } catch (InvalidQuizException expected) {
            // Correct: the invalid evaluation input was rejected.
        }
    }

    private static void expectInvalidResult(String studentName, List<AnswerReview> reviews, String scenario) {
        try {
            new QuizResult(studentName, reviews);
            throw new AssertionError("Expected InvalidQuizException for: " + scenario);
        } catch (InvalidQuizException expected) {
            // Correct: the invalid result was rejected.
        }
    }

    private static String runAppWithInput(String inputText) throws Exception {
        PrintStream originalOut = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try {
            System.setOut(new PrintStream(buffer, true, "UTF-8"));
            QuizApp app = new QuizApp(new Scanner(inputText));
            app.run();
        } finally {
            System.setOut(originalOut);
        }
        return buffer.toString("UTF-8");
    }

    // ------------------------------------------------------------------
    // Test cases
    // ------------------------------------------------------------------

    private static void testValidQuestion() throws Exception {
        String[] options = {"class", "interface", "enum", "package"};
        Question question = new Question("  Which keyword is used to define a class in Java?  ", options, 1);

        checkEquals("Which keyword is used to define a class in Java?", question.getQuestionText(),
                "Question text should be trimmed.");
        checkEquals(4, question.getOptions().length, "A question must have four options.");
        checkEquals("class", question.getOption(1), "Option 1 should be class.");
        checkEquals("package", question.getOption(4), "Option 4 should be package.");
        checkEquals(1, question.getCorrectOption(), "Correct option should be 1.");
        checkEquals("class", question.getCorrectAnswer(), "Correct answer text should be class.");
        check(question.isCorrect(1), "Option 1 should be marked correct.");
        check(!question.isCorrect(2), "Option 2 should not be marked correct.");

        // The question must keep its own copy of the options.
        options[0] = "changed outside";
        checkEquals("class", question.getOption(1), "Changing the original array must not change the question.");

        String[] copy = question.getOptions();
        copy[0] = "changed copy";
        checkEquals("class", question.getOption(1), "Changing the returned array must not change the question.");

        try {
            question.getOption(5);
            throw new AssertionError("Option number 5 should be rejected.");
        } catch (IllegalArgumentException expected) {
            // Correct: option numbers must be 1 to 4.
        }
    }

    private static void testBlankQuestionTextRejected() {
        String[] options = {"A", "B", "C", "D"};
        expectInvalidQuestion(null, options, 1, "null question text");
        expectInvalidQuestion("   ", options, 1, "blank question text");
    }

    private static void testInvalidOptionsRejected() {
        expectInvalidQuestion("Q?", null, 1, "null options array");
        expectInvalidQuestion("Q?", new String[] {"A", "B", "C"}, 1, "only three options");
        expectInvalidQuestion("Q?", new String[] {"A", "B", "C", "D", "E"}, 1, "five options");
        expectInvalidQuestion("Q?", new String[] {"A", " ", "C", "D"}, 1, "blank option");
        expectInvalidQuestion("Q?", new String[] {"A", null, "C", "D"}, 2, "null option");
        expectInvalidQuestion("Q?", new String[] {"A", "B", "a", "D"}, 1, "duplicate options (different case)");
    }

    private static void testInvalidCorrectOptionRejected() {
        String[] options = {"A", "B", "C", "D"};
        expectInvalidQuestion("Q?", options, 0, "correct option 0");
        expectInvalidQuestion("Q?", options, 5, "correct option 5");
        expectInvalidQuestion("Q?", options, -2, "negative correct option");
    }

    private static void testPersonInheritanceAndRoles() throws Exception {
        Student student = new Student("  Vamsi  ");
        Admin admin = new Admin("Quiz Admin");

        check(student instanceof Person, "Student must inherit from Person.");
        check(admin instanceof Person, "Admin must inherit from Person.");
        checkEquals("Vamsi", student.getName(), "Student name should be trimmed.");
        checkEquals("Student", student.getRole(), "Student role should be Student.");
        checkEquals("Quiz Admin", admin.getName(), "Admin name should match.");
        checkEquals("Admin", admin.getRole(), "Admin role should be Admin.");

        try {
            new Student("   ");
            throw new AssertionError("Blank student name should be rejected.");
        } catch (InvalidQuizException expected) {
            // Correct.
        }

        try {
            new Admin(null);
            throw new AssertionError("Null admin name should be rejected.");
        } catch (InvalidQuizException expected) {
            // Correct.
        }
    }

    private static void testGradeEnumAndStaticMethod() {
        checkEquals(Grade.A, Grade.fromPercentage(100.0), "100% should be grade A.");
        checkEquals(Grade.A, Grade.fromPercentage(90.0), "90% should be grade A.");
        checkEquals(Grade.B, Grade.fromPercentage(89.99), "89.99% should be grade B.");
        checkEquals(Grade.B, Grade.fromPercentage(75.0), "75% should be grade B.");
        checkEquals(Grade.C, Grade.fromPercentage(74.99), "74.99% should be grade C.");
        checkEquals(Grade.C, Grade.fromPercentage(60.0), "60% should be grade C.");
        checkEquals(Grade.D, Grade.fromPercentage(59.99), "59.99% should be grade D.");
        checkEquals(Grade.D, Grade.fromPercentage(40.0), "40% should be grade D.");
        checkEquals(Grade.F, Grade.fromPercentage(39.99), "39.99% should be grade F.");
        checkEquals(Grade.F, Grade.fromPercentage(0.0), "0% should be grade F.");

        checkEquals("Excellent", Grade.A.getDescription(), "Grade A description should be Excellent.");
        checkEquals("Good", Grade.B.getDescription(), "Grade B description should be Good.");
        checkEquals("Average", Grade.C.getDescription(), "Grade C description should be Average.");
        checkEquals("Needs Improvement", Grade.D.getDescription(), "Grade D description should be Needs Improvement.");
        checkEquals("Fail", Grade.F.getDescription(), "Grade F description should be Fail.");

        double[] badPercentages = {-1.0, 100.01, Double.NaN};
        for (double bad : badPercentages) {
            try {
                Grade.fromPercentage(bad);
                throw new AssertionError("Percentage " + bad + " should be rejected.");
            } catch (IllegalArgumentException expected) {
                // Correct.
            }
        }
    }

    private static void testAllCorrectEvaluation() throws Exception {
        List<Question> questions = Arrays.asList(
                makeQuestion("Q1", 1),
                makeQuestion("Q2", 2),
                makeQuestion("Q3", 3));
        Student student = new Student("Vamsi");

        // Store the evaluator in an Evaluator variable to show the interface is used.
        Evaluator evaluator = new ScoreEvaluator();
        QuizResult result = evaluator.evaluate(student, questions, Arrays.asList(1, 2, 3));

        checkEquals("Vamsi", result.getStudentName(), "Result should store the student name.");
        checkEquals(3, result.getTotalQuestions(), "Total questions should be 3.");
        checkEquals(3, result.getCorrectAnswers(), "All answers should be correct.");
        checkEquals(0, result.getWrongAnswers(), "There should be no wrong answers.");
        checkEquals(100.0, result.getPercentage(), "Percentage should be 100.");
        checkEquals(Grade.A, result.getGrade(), "Grade should be A.");
        checkEquals(3, result.getReviews().size(), "There should be 3 answer reviews.");

        for (AnswerReview review : result.getReviews()) {
            check(review.isCorrect(), "Every review should be marked correct.");
        }

        AnswerReview second = result.getReviews().get(1);
        checkEquals(2, second.getSelectedOption(), "Selected option for Q2 should be 2.");
        checkEquals("Option B", second.getSelectedAnswer(), "Selected answer text for Q2 should be Option B.");
        checkEquals(2, second.getCorrectOption(), "Correct option for Q2 should be 2.");
        checkEquals("Option B", second.getCorrectAnswer(), "Correct answer text for Q2 should be Option B.");
    }

    private static void testPartialScoreAndAnswerReview() throws Exception {
        List<Question> questions = Arrays.asList(
                makeQuestion("Q1", 1),
                makeQuestion("Q2", 2),
                makeQuestion("Q3", 3));
        Student student = new Student("Anu");

        // Q1 is correct (1), Q2 is wrong (1 instead of 2), Q3 is correct (3).
        QuizResult result = new ScoreEvaluator().evaluate(student, questions, Arrays.asList(1, 1, 3));

        checkEquals(3, result.getTotalQuestions(), "Total questions should be 3.");
        checkEquals(2, result.getCorrectAnswers(), "Two answers should be correct.");
        checkEquals(1, result.getWrongAnswers(), "One answer should be wrong.");
        check(Math.abs(result.getPercentage() - (200.0 / 3.0)) < 0.000001,
                "Percentage should be about 66.67.");
        checkEquals(Grade.C, result.getGrade(), "66.67% should be grade C.");

        List<AnswerReview> reviews = result.getReviews();
        check(reviews.get(0).isCorrect(), "Question 1 should be marked correct.");
        check(!reviews.get(1).isCorrect(), "Question 2 should be marked wrong.");
        check(reviews.get(2).isCorrect(), "Question 3 should be marked correct.");

        AnswerReview wrongReview = reviews.get(1);
        checkEquals("Q2", wrongReview.getQuestion().getQuestionText(), "Wrong review should be for Q2.");
        checkEquals(1, wrongReview.getSelectedOption(), "Student selected option 1.");
        checkEquals("Option A", wrongReview.getSelectedAnswer(), "Selected answer text should be Option A.");
        checkEquals(2, wrongReview.getCorrectOption(), "Correct option should be 2.");
        checkEquals("Option B", wrongReview.getCorrectAnswer(), "Correct answer text should be Option B.");
    }

    private static void testInvalidEvaluationInputs() throws Exception {
        Student student = new Student("Vamsi");
        Question question = makeQuestion("Q1", 1);
        List<Question> questions = Arrays.asList(question, makeQuestion("Q2", 2));

        expectInvalidEvaluation(null, questions, Arrays.asList(1, 2), "null student");
        expectInvalidEvaluation(student, new ArrayList<Question>(), Arrays.asList(1, 2), "empty question list");
        expectInvalidEvaluation(student, null, Arrays.asList(1, 2), "null question list");
        expectInvalidEvaluation(student, questions, null, "null answers");
        expectInvalidEvaluation(student, questions, Arrays.asList(1), "too few answers");
        expectInvalidEvaluation(student, questions, Arrays.asList(1, 2, 3), "too many answers");
        expectInvalidEvaluation(student, questions, Arrays.asList(-1, 2), "negative answer");
        expectInvalidEvaluation(student, questions, Arrays.asList(1, 5), "answer above 4");
        expectInvalidEvaluation(student, questions, Arrays.asList(1, null), "null answer");
        expectInvalidEvaluation(student, Arrays.asList(question, null), Arrays.asList(1, 2),
                "null question in list");
    }

    private static void testQuizResultValidation() throws Exception {
        Question question = makeQuestion("Q1", 1);
        AnswerReview review = new AnswerReview(question, 1);
        List<AnswerReview> reviews = Arrays.asList(review);

        int before = QuizResult.getTotalResultsCreated();

        expectInvalidResult("   ", reviews, "blank student name");
        expectInvalidResult("Vamsi", null, "null reviews");
        expectInvalidResult("Vamsi", new ArrayList<AnswerReview>(), "empty reviews");
        expectInvalidResult("Vamsi", Arrays.asList(review, null), "null review in list");

        checkEquals(before, QuizResult.getTotalResultsCreated(),
                "Failed results must not increase the static counter.");

        QuizResult first = new QuizResult("Vamsi", reviews);
        QuizResult second = new QuizResult("Anu", reviews);

        checkEquals(before + 1, first.getResultId(), "First new result id should be before + 1.");
        checkEquals(before + 2, second.getResultId(), "Second new result id should be before + 2.");
        checkEquals(before + 2, QuizResult.getTotalResultsCreated(),
                "Static counter should match the number of created results.");
        checkEquals("Vamsi", first.getStudentName(), "Student name should be stored.");
        checkEquals(100.0, first.getPercentage(), "One correct answer out of one should be 100%.");

        try {
            first.getReviews().add(review);
            throw new AssertionError("Stored reviews list should not be modifiable.");
        } catch (UnsupportedOperationException expected) {
            // Correct.
        }
    }

    private static void testDataStoreGenerics() throws Exception {
        DataStore<String> names = new DataStore<>();
        check(names.isEmpty(), "A new data store should be empty.");
        checkEquals(0, names.size(), "A new data store should have size 0.");

        names.add("Vamsi");
        names.add("Anu");
        checkEquals(2, names.size(), "Data store should contain two strings.");
        checkEquals("Vamsi", names.get(0), "First stored string should be Vamsi.");

        Question question = makeQuestion("Q1", 1);
        DataStore<Question> questionStore = new DataStore<>();
        questionStore.add(question);
        checkEquals(question, questionStore.get(0), "Generic store should keep the exact Question object.");

        checkEquals("Anu", names.remove(1), "remove should return the removed item.");
        checkEquals(1, names.size(), "Size should decrease after remove.");

        List<String> snapshot = names.getAll();
        try {
            snapshot.add("New Name");
            throw new AssertionError("getAll() should return an unmodifiable list.");
        } catch (UnsupportedOperationException expected) {
            // Correct.
        }

        try {
            names.add(null);
            throw new AssertionError("Adding null should fail.");
        } catch (IllegalArgumentException expected) {
            // Correct.
        }

        try {
            names.get(5);
            throw new AssertionError("Invalid index should fail.");
        } catch (IndexOutOfBoundsException expected) {
            // Correct.
        }

        try {
            names.remove(-1);
            throw new AssertionError("Invalid remove index should fail.");
        } catch (IndexOutOfBoundsException expected) {
            // Correct.
        }
    }

    private static void testQuizManagerStoresQuestionsAndResults() throws Exception {
        QuizManager service = new QuizManager();
        check(!service.hasQuestions(), "A new service should have no questions.");
        checkEquals(0, service.getQuestionCount(), "A new service should have zero questions.");

        Question q1 = makeQuestion("Q1", 1);
        Question q2 = makeQuestion("Q2", 2);
        service.addQuestion(q1);
        service.addQuestion(q2);

        check(service.hasQuestions(), "Service should have questions after adding.");
        checkEquals(2, service.getQuestionCount(), "Service should have two questions.");
        checkEquals(2, service.getQuestions().size(), "getQuestions should return two questions.");

        int before = QuizResult.getTotalResultsCreated();
        Student vamsi = new Student("Vamsi");
        Student anu = new Student("Anu");

        QuizResult first = service.submitQuiz(vamsi, Arrays.asList(1, 2));
        QuizResult second = service.submitQuiz(anu, Arrays.asList(1, 1));

        checkEquals(100.0, first.getPercentage(), "Vamsi should score 100%.");
        checkEquals(50.0, second.getPercentage(), "Anu should score 50%.");
        checkEquals(Grade.A, first.getGrade(), "Vamsi should get grade A.");
        checkEquals(Grade.D, second.getGrade(), "Anu should get grade D.");
        checkEquals(before + 2, QuizResult.getTotalResultsCreated(), "Static counter should increase by 2.");

        List<QuizResult> results = service.getResults();
        checkEquals(2, results.size(), "Service should store both results.");
        checkEquals("Vamsi", results.get(0).getStudentName(), "First result should belong to Vamsi.");
        checkEquals("Anu", results.get(1).getStudentName(), "Second result should belong to Anu.");
        checkEquals(2, results.get(0).getCorrectAnswers(), "Vamsi should have 2 correct answers.");
        checkEquals(1, results.get(1).getCorrectAnswers(), "Anu should have 1 correct answer.");

        try {
            results.add(first);
            throw new AssertionError("Results list should not be modifiable.");
        } catch (UnsupportedOperationException expected) {
            // Correct.
        }
    }

    private static void testQuizManagerRejectsInvalidRequests() throws Exception {
        QuizManager service = new QuizManager();
        Student student = new Student("Vamsi");

        try {
            service.addQuestion(null);
            throw new AssertionError("Adding a null question should fail.");
        } catch (InvalidQuizException expected) {
            // Correct.
        }

        try {
            service.deleteQuestion(1);
            throw new AssertionError("Deleting from an empty quiz should fail.");
        } catch (InvalidQuizException expected) {
            // Correct.
        }

        try {
            service.submitQuiz(student, Arrays.asList(1));
            throw new AssertionError("Submitting a quiz with no questions should fail.");
        } catch (InvalidQuizException expected) {
            // Correct.
        }

        Question q1 = makeQuestion("Q1", 1);
        Question q2 = makeQuestion("Q2", 2);
        service.addQuestion(q1);
        service.addQuestion(q2);

        try {
            service.submitQuiz(null, Arrays.asList(1, 2));
            throw new AssertionError("Submitting with a null student should fail.");
        } catch (InvalidQuizException expected) {
            // Correct.
        }

        try {
            service.deleteQuestion(0);
            throw new AssertionError("Question number 0 should fail.");
        } catch (InvalidQuizException expected) {
            // Correct.
        }

        try {
            service.deleteQuestion(3);
            throw new AssertionError("A question number above the count should fail.");
        } catch (InvalidQuizException expected) {
            // Correct.
        }

        try {
            service.submitQuiz(student, Arrays.asList(1));
            throw new AssertionError("An answers/questions count mismatch should fail.");
        } catch (InvalidQuizException expected) {
            // Correct.
        }

        checkEquals(2, service.getQuestionCount(), "Failed requests must not remove questions.");
        checkEquals(0, service.getResults().size(), "Failed submissions must not be stored.");

        Question removed = service.deleteQuestion(1);
        checkEquals(q1, removed, "deleteQuestion should return the removed question.");
        checkEquals(1, service.getQuestionCount(), "Count should be 1 after deleting one question.");
        checkEquals(q2, service.getQuestions().get(0), "The remaining question should be Q2.");
    }

    private static void testUnansweredAnswers() throws Exception {
        List<Question> questions = Arrays.asList(
                makeQuestion("Q1", 1),
                makeQuestion("Q2", 2),
                makeQuestion("Q3", 3));
        Student student = new Student("Vamsi");

        // 0 means unanswered (for example when the timer runs out) and counts as wrong.
        QuizResult result = new ScoreEvaluator().evaluate(student, questions, Arrays.asList(0, 2, 0));
        checkEquals(1, result.getCorrectAnswers(), "Only Q2 should be correct.");
        checkEquals(2, result.getWrongAnswers(), "Unanswered questions should count as wrong.");
        checkEquals(Grade.F, result.getGrade(), "33.33% should be grade F.");

        AnswerReview skipped = result.getReviews().get(0);
        checkEquals(AnswerReview.UNANSWERED, skipped.getSelectedOption(), "Selected option should be 0.");
        checkEquals("Not answered", skipped.getSelectedAnswer(), "Unanswered review text should be 'Not answered'.");
        checkEquals("Option A", skipped.getCorrectAnswer(), "Correct answer should still be shown.");
        check(!skipped.isCorrect(), "An unanswered question must not be marked correct.");

        try {
            new AnswerReview(makeQuestion("Q?", 1), 0);
        } catch (InvalidQuizException unexpected) {
            throw new AssertionError("AnswerReview should accept 0 for unanswered.");
        }
        try {
            new AnswerReview(makeQuestion("Q?", 1), 5);
            throw new AssertionError("AnswerReview should reject option 5.");
        } catch (InvalidQuizException expected) {
            // Correct.
        }
        try {
            new AnswerReview(null, 1);
            throw new AssertionError("AnswerReview should reject a null question.");
        } catch (InvalidQuizException expected) {
            // Correct.
        }
    }

    private static void testTopicAndDifficultyEnums() throws Exception {
        checkEquals(Topic.CORE_JAVA, Topic.fromKey("core-java"), "core-java should map to CORE_JAVA.");
        checkEquals(Topic.OOP, Topic.fromKey("  OOP  "), "Key lookup should trim and ignore case.");
        checkEquals(Topic.COLLECTIONS, Topic.fromKey("collections"), "collections should map to COLLECTIONS.");
        checkEquals("Core Java", Topic.CORE_JAVA.getLabel(), "Core Java label should match.");
        checkEquals(3, Topic.values().length, "There should be three topics.");

        String[] badTopics = {null, "", "   ", "python", "core_java"};
        for (String bad : badTopics) {
            try {
                Topic.fromKey(bad);
                throw new AssertionError("Topic key '" + bad + "' should be rejected.");
            } catch (InvalidQuizException expected) {
                // Correct.
            }
        }

        checkEquals(Difficulty.EASY, Difficulty.fromKey("easy"), "easy should map to EASY.");
        checkEquals(Difficulty.MEDIUM, Difficulty.fromKey(" MEDIUM "), "Key lookup should trim and ignore case.");
        checkEquals(Difficulty.HARD, Difficulty.fromKey("hard"), "hard should map to HARD.");
        checkEquals(35, Difficulty.EASY.getSecondsPerQuestion(), "Easy should give 35 seconds per question.");
        checkEquals(30, Difficulty.MEDIUM.getSecondsPerQuestion(), "Medium should give 30 seconds per question.");
        checkEquals(25, Difficulty.HARD.getSecondsPerQuestion(), "Hard should give 25 seconds per question.");
        checkEquals(3, Difficulty.values().length, "There should be three difficulty levels.");

        String[] badDifficulties = {null, "", "extreme"};
        for (String bad : badDifficulties) {
            try {
                Difficulty.fromKey(bad);
                throw new AssertionError("Difficulty key '" + bad + "' should be rejected.");
            } catch (InvalidQuizException expected) {
                // Correct.
            }
        }
    }

    private static void testQuestionBank() throws Exception {
        QuestionBank bank = new QuestionBank();
        checkEquals(45, bank.totalQuestions(), "The question bank should contain 45 questions.");

        for (Topic topic : Topic.values()) {
            for (Difficulty difficulty : Difficulty.values()) {
                checkEquals(5, bank.poolSize(topic, difficulty),
                        "Each topic/difficulty pool should have 5 questions.");

                List<Question> round = bank.generateQuestions(topic, difficulty, 5, new Random(7));
                checkEquals(5, round.size(), "A generated round should contain 5 questions.");
                for (Question question : round) {
                    check(question != null, "Generated questions must not be null.");
                    checkEquals(4, question.getOptions().length, "Every question needs 4 options.");
                    check(question.getCorrectOption() >= 1 && question.getCorrectOption() <= 4,
                            "Correct option must stay in range 1..4 after shuffling.");
                }

                round.clear();
                checkEquals(5, bank.poolSize(topic, difficulty),
                        "Clearing a generated list must not change the question bank.");
            }
        }

        checkEquals(5, bank.generateQuestions(Topic.OOP, Difficulty.EASY, 5, null).size(),
                "A null Random should fall back to a default one.");

        try {
            bank.generateQuestions(Topic.OOP, Difficulty.EASY, 6, new Random(1));
            throw new AssertionError("Requesting more questions than available should fail.");
        } catch (InvalidQuizException expected) {
            // Correct.
        }
        try {
            bank.generateQuestions(Topic.OOP, Difficulty.EASY, 0, new Random(1));
            throw new AssertionError("Requesting zero questions should fail.");
        } catch (InvalidQuizException expected) {
            // Correct.
        }
        try {
            bank.generateQuestions(null, Difficulty.EASY, 5, new Random(1));
            throw new AssertionError("A null topic should fail.");
        } catch (InvalidQuizException expected) {
            // Correct.
        }
        try {
            bank.generateQuestions(Topic.OOP, null, 5, new Random(1));
            throw new AssertionError("A null difficulty should fail.");
        } catch (InvalidQuizException expected) {
            // Correct.
        }
    }

    private static void testGeneratedQuizFlow() throws Exception {
        QuizManager manager = new QuizManager();
        Topic topic = Topic.OOP;
        Difficulty difficulty = Difficulty.MEDIUM;

        Quiz quiz = manager.createGeneratedQuiz(topic, difficulty);
        check(quiz.getQuizId() != null && quiz.getQuizId().startsWith("ARENA-"),
                "Generated quiz id should start with ARENA-.");
        checkEquals(topic, quiz.getTopic(), "Quiz should store its topic.");
        checkEquals(difficulty, quiz.getDifficulty(), "Quiz should store its difficulty.");
        checkEquals(5, quiz.getQuestionCount(), "Generated quiz should have 5 questions.");
        checkEquals(5, quiz.getQuestions().size(), "getQuestions should return 5 questions.");
        checkEquals(150, quiz.getTimeLimitSeconds(), "5 medium questions x 30s should be 150s.");
        check(manager.getQuiz(quiz.getQuizId()) == quiz, "getQuiz should find the stored quiz.");

        try {
            quiz.getQuestions().clear();
            throw new AssertionError("Quiz questions list should be unmodifiable.");
        } catch (UnsupportedOperationException expected) {
            // Correct.
        }

        int beforeResultsCreated = QuizResult.getTotalResultsCreated();
        int beforeStored = manager.getResults().size();

        List<Integer> correctAnswers = new ArrayList<>();
        List<Integer> wrongAnswers = new ArrayList<>();
        for (Question question : quiz.getQuestions()) {
            correctAnswers.add(question.getCorrectOption());
            wrongAnswers.add((question.getCorrectOption() % Question.OPTION_COUNT) + 1);
        }

        QuizResult best = manager.submitGeneratedQuiz(quiz.getQuizId(), "Vamsi", correctAnswers);
        checkEquals(5, best.getCorrectAnswers(), "All 5 answers should be correct.");
        checkEquals(100.0, best.getPercentage(), "All correct should be 100%.");
        checkEquals(Grade.A, best.getGrade(), "100% should be grade A.");

        QuizResult worst = manager.submitGeneratedQuiz(quiz.getQuizId(), "Anu", wrongAnswers);
        checkEquals(0, worst.getCorrectAnswers(), "No answers should be correct.");
        checkEquals(5, worst.getWrongAnswers(), "All 5 answers should be wrong.");
        checkEquals(0.0, worst.getPercentage(), "All wrong should be 0%.");
        checkEquals(Grade.F, worst.getGrade(), "0% should be grade F.");

        QuizResult skipped = manager.submitGeneratedQuiz(quiz.getQuizId(), "Skipped",
                Arrays.asList(0, 0, 0, 0, 0));
        checkEquals(0, skipped.getCorrectAnswers(), "Unanswered questions should score 0.");
        for (AnswerReview review : skipped.getReviews()) {
            checkEquals(AnswerReview.UNANSWERED, review.getSelectedOption(), "Unanswered review should store 0.");
            checkEquals("Not answered", review.getSelectedAnswer(), "Unanswered text should match.");
        }

        checkEquals(beforeResultsCreated + 3, QuizResult.getTotalResultsCreated(),
                "Three generated submissions should create three results.");
        checkEquals(beforeStored + 3, manager.getResults().size(),
                "Generated quiz results should be stored.");
        checkEquals("Vamsi", manager.getResults().get(beforeStored).getStudentName(),
                "First stored generated result should belong to Vamsi.");
        checkEquals("Skipped", manager.getResults().get(beforeStored + 2).getStudentName(),
                "Third stored generated result should belong to Skipped.");

        Quiz secondQuiz = manager.createGeneratedQuiz(Topic.CORE_JAVA, Difficulty.HARD);
        check(!secondQuiz.getQuizId().equals(quiz.getQuizId()), "Every generated quiz should get a unique id.");
        checkEquals(125, secondQuiz.getTimeLimitSeconds(), "5 hard questions x 25s should be 125s.");
        checkEquals(5, secondQuiz.getQuestionCount(), "Second generated quiz should have 5 questions.");

        int storedBeforeInvalid = manager.getResults().size();
        int createdBeforeInvalid = QuizResult.getTotalResultsCreated();

        try {
            manager.submitGeneratedQuiz("ARENA-MISSING", "Vamsi", correctAnswers);
            throw new AssertionError("An unknown quiz id should fail.");
        } catch (InvalidQuizException expected) {
            // Correct.
        }
        try {
            manager.submitGeneratedQuiz("   ", "Vamsi", correctAnswers);
            throw new AssertionError("A blank quiz id should fail.");
        } catch (InvalidQuizException expected) {
            // Correct.
        }
        try {
            manager.submitGeneratedQuiz(quiz.getQuizId(), "   ", correctAnswers);
            throw new AssertionError("A blank student name should fail.");
        } catch (InvalidQuizException expected) {
            // Correct.
        }
        try {
            manager.submitGeneratedQuiz(quiz.getQuizId(), "Vamsi", Arrays.asList(1, 2, 3, 4));
            throw new AssertionError("Too few answers should fail.");
        } catch (InvalidQuizException expected) {
            // Correct.
        }
        try {
            manager.submitGeneratedQuiz(quiz.getQuizId(), "Vamsi", Arrays.asList(1, 2, 3, 4, 5));
            throw new AssertionError("An answer above 4 should fail.");
        } catch (InvalidQuizException expected) {
            // Correct.
        }
        try {
            manager.getQuiz(null);
            throw new AssertionError("A null quiz id should fail.");
        } catch (InvalidQuizException expected) {
            // Correct.
        }
        try {
            manager.getQuiz("NOPE");
            throw new AssertionError("An unknown quiz id should fail.");
        } catch (InvalidQuizException expected) {
            // Correct.
        }
        try {
            manager.createGeneratedQuiz(null, Difficulty.EASY);
            throw new AssertionError("Generating with a null topic should fail.");
        } catch (InvalidQuizException expected) {
            // Correct.
        }
        try {
            manager.createGeneratedQuiz(Topic.OOP, null);
            throw new AssertionError("Generating with a null difficulty should fail.");
        } catch (InvalidQuizException expected) {
            // Correct.
        }

        checkEquals(storedBeforeInvalid, manager.getResults().size(),
                "Failed submissions must not be stored.");
        checkEquals(createdBeforeInvalid, QuizResult.getTotalResultsCreated(),
                "Failed submissions must not create results.");

        // Direct Quiz constructor validation.
        List<Question> oneQuestion = Arrays.asList(makeQuestion("Q1", 1));
        try {
            new Quiz(null, Difficulty.EASY, oneQuestion);
            throw new AssertionError("A null topic should fail.");
        } catch (InvalidQuizException expected) {
            // Correct.
        }
        try {
            new Quiz(Topic.OOP, null, oneQuestion);
            throw new AssertionError("A null difficulty should fail.");
        } catch (InvalidQuizException expected) {
            // Correct.
        }
        try {
            new Quiz(Topic.OOP, Difficulty.EASY, new ArrayList<Question>());
            throw new AssertionError("An empty question list should fail.");
        } catch (InvalidQuizException expected) {
            // Correct.
        }
        try {
            new Quiz(Topic.OOP, Difficulty.EASY, null);
            throw new AssertionError("A null question list should fail.");
        } catch (InvalidQuizException expected) {
            // Correct.
        }
        List<Question> withNull = new ArrayList<>();
        withNull.add(makeQuestion("Q1", 1));
        withNull.add(null);
        try {
            new Quiz(Topic.OOP, Difficulty.EASY, withNull);
            throw new AssertionError("A null question inside the list should fail.");
        } catch (InvalidQuizException expected) {
            // Correct.
        }
    }

    private static void testEndToEndConsoleFlow() throws Exception {
        String script =
                "1\n" + // Main menu -> Admin Menu
                "1\n" + // Admin -> Add a Question
                "Which keyword is used to define a class in Java?\n" +
                "class\n" +
                "interface\n" +
                "enum\n" +
                "package\n" +
                "1\n" + // Correct option for question 1
                "1\n" + // Admin -> Add a Question
                "Which method is the entry point of a Java program?\n" +
                "start()\n" +
                "main()\n" +
                "run()\n" +
                "init()\n" +
                "2\n" + // Correct option for question 2
                "2\n" + // Admin -> View All Questions
                "0\n" + // Admin -> Back to Main Menu
                "2\n" + // Main menu -> Student: Take Quiz
                "Vamsi\n" + // Student name
                "abc\n" + // Invalid answer (not a number)
                "1\n" + // Question 1 -> correct
                "9\n" + // Invalid answer (out of range)
                "3\n" + // Question 2 -> wrong (correct answer is 2)
                "3\n" + // Main menu -> View Quiz Results
                "0\n";  // Main menu -> Exit

        String output = runAppWithInput(script);

        // Admin: adding questions and viewing them
        check(output.contains("Question added successfully! Total questions in quiz: 1"),
                "First question should be added.");
        check(output.contains("Question added successfully! Total questions in quiz: 2"),
                "Second question should be added.");
        check(output.contains("Correct answer: 1) class"),
                "Question list should show the first correct answer.");
        check(output.contains("Correct answer: 2) main()"),
                "Question list should show the second correct answer.");

        // Input validation while answering
        check(output.contains("Invalid input. Please enter a whole number."),
                "A non-numeric answer should be rejected with a message.");
        check(output.contains("Invalid choice. Please enter a number between 1 and 4."),
                "An out-of-range answer should be rejected with a message.");

        // Student result and answer review
        check(output.contains("Student    : Vamsi"), "Result should show the student name.");
        check(output.contains("Score      : 1 / 2"), "Result should show the score 1 / 2.");
        check(output.contains("Percentage : 50.00%"), "Result should show 50.00%.");
        check(output.contains("Grade      : D (Needs Improvement)"), "50% should give grade D.");
        check(output.contains("Correct    : 1"), "Result should show one correct answer.");
        check(output.contains("Wrong      : 1"), "Result should show one wrong answer.");
        check(output.contains("[CORRECT] Which keyword is used to define a class in Java?"),
                "Answer review should mark question 1 as correct.");
        check(output.contains("[WRONG] Which method is the entry point of a Java program?"),
                "Answer review should mark question 2 as wrong.");
        check(output.contains("Your answer    : 3) run()"),
                "Answer review should show the student's wrong answer.");
        check(output.contains("Correct answer : 2) main()"),
                "Answer review should show the correct answer.");
        check(output.contains("Result saved successfully."), "Result should be saved.");

        // Results screen
        check(output.contains("QUIZ RESULTS"), "Results screen should be displayed.");
        check(output.contains("Total attempts : 1"), "Results summary should show total attempts.");
        check(output.contains("Average score  : 50.00%"), "Results summary should show the average score.");
        check(output.contains("Highest score  : 50.00% (Vamsi)"),
                "Results summary should show the highest score.");
        check(output.contains("Thank you for using the Quiz Management System. Goodbye!"),
                "Program should say goodbye on exit.");
    }

    private static void testEndOfInputExitsCleanly() throws Exception {
        String output = runAppWithInput("");
        check(output.contains("Input ended. Exiting the program."),
                "Empty input should end the program gracefully.");
        check(output.contains("Thank you for using the Quiz Management System. Goodbye!"),
                "Program should print goodbye after the end of input.");

        String adminOutput = runAppWithInput("1\n");
        check(adminOutput.contains("ADMIN MENU"), "Admin menu should open for choice 1.");
        check(adminOutput.contains("Input ended. Exiting the program."),
                "End of input inside the admin menu should end the program gracefully.");
    }
}
