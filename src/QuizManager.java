import java.util.List;
import java.util.Random;

/**
 * Main quiz logic for both the web Arena and the console menu.
 *
 * Manual mode (used by QuizApp console):
 *   addQuestion(), deleteQuestion(), submitQuiz()
 *
 * Generated Arena mode (used by QuizArenaServer and the web UI):
 *   createGeneratedQuiz(), getQuiz(), submitGeneratedQuiz()
 *
 * Questions, generated quiz sessions and results are stored in generic
 * DataStore objects in memory.
 */
public class QuizManager {

    public static final int GENERATED_QUESTION_COUNT = 5;

    private final DataStore<Question> questionStore = new DataStore<>();
    private final DataStore<QuizResult> resultStore = new DataStore<>();
    private final DataStore<Quiz> quizStore = new DataStore<>();
    private final Evaluator evaluator;
    private final QuestionBank questionBank;
    private final Random random;

    public QuizManager() {
        this(new ScoreEvaluator(), new QuestionBank(), new Random());
    }

    public QuizManager(Evaluator evaluator) {
        this(evaluator, new QuestionBank(), new Random());
    }

    public QuizManager(Evaluator evaluator, QuestionBank questionBank, Random random) {
        if (evaluator == null) {
            throw new IllegalArgumentException("Evaluator cannot be null.");
        }
        if (questionBank == null) {
            throw new IllegalArgumentException("Question bank cannot be null.");
        }
        this.evaluator = evaluator;
        this.questionBank = questionBank;
        this.random = (random == null) ? new Random() : random;
    }

    // ------------------------------------------------------------------
    // Manual question management (console menu + tests)
    // ------------------------------------------------------------------

    public void addQuestion(Question question) throws InvalidQuizException {
        if (question == null) {
            throw new InvalidQuizException("Question cannot be null.");
        }
        questionStore.add(question);
    }

    // Deletes a question by its 1-based number and returns the removed question.
    public Question deleteQuestion(int questionNumber) throws InvalidQuizException {
        if (questionStore.isEmpty()) {
            throw new InvalidQuizException("There are no questions to delete.");
        }
        if (questionNumber < 1 || questionNumber > questionStore.size()) {
            throw new InvalidQuizException(
                    "Question number must be between 1 and " + questionStore.size() + ".");
        }
        return questionStore.remove(questionNumber - 1);
    }

    public List<Question> getQuestions() {
        return questionStore.getAll();
    }

    public int getQuestionCount() {
        return questionStore.size();
    }

    public boolean hasQuestions() {
        return !questionStore.isEmpty();
    }

    /**
     * Evaluates a manual quiz using all questions added by the admin.
     * If evaluation succeeds, the result is stored and returned.
     */
    public QuizResult submitQuiz(Student student, List<Integer> answers) throws InvalidQuizException {
        if (student == null) {
            throw new InvalidQuizException("Student cannot be null.");
        }
        return evaluateAndStore(student, questionStore.getAll(), answers);
    }

    // ------------------------------------------------------------------
    // Generated Arena quizzes (web UI)
    // ------------------------------------------------------------------

    /**
     * Generates a fresh 5-question quiz for the chosen topic and difficulty.
     * The generated quiz is stored in memory so answers can be checked on the server.
     */
    public Quiz createGeneratedQuiz(Topic topic, Difficulty difficulty) throws InvalidQuizException {
        List<Question> generated = questionBank.generateQuestions(
                topic, difficulty, GENERATED_QUESTION_COUNT, random);
        Quiz quiz = new Quiz(topic, difficulty, generated);
        quizStore.add(quiz);
        return quiz;
    }

    /**
     * Finds a generated quiz by its id.
     * Throws InvalidQuizException if the id is missing or unknown.
     */
    public Quiz getQuiz(String quizId) throws InvalidQuizException {
        if (quizId == null || quizId.trim().isEmpty()) {
            throw new InvalidQuizException("Quiz id is required.");
        }
        String cleaned = quizId.trim();
        for (Quiz quiz : quizStore.getAll()) {
            if (quiz.getQuizId().equals(cleaned)) {
                return quiz;
            }
        }
        throw new InvalidQuizException(
                "Quiz not found. It may have expired when the server restarted. Please generate a new quiz.");
    }

    /**
     * Evaluates and stores a generated quiz attempt.
     * Answers are 1-based (1 to 4); 0 means the question was left unanswered.
     */
    public QuizResult submitGeneratedQuiz(String quizId, String studentName, List<Integer> answers)
            throws InvalidQuizException {
        Quiz quiz = getQuiz(quizId);
        Student student = new Student(studentName);
        return evaluateAndStore(student, quiz.getQuestions(), answers);
    }

    // Shared evaluation + storage used by both quiz modes.
    private QuizResult evaluateAndStore(Student student, List<Question> questions,
            List<Integer> answers) throws InvalidQuizException {
        QuizResult result = evaluator.evaluate(student, questions, answers);
        resultStore.add(result);
        return result;
    }

    // ------------------------------------------------------------------
    // Stored results
    // ------------------------------------------------------------------

    public List<QuizResult> getResults() {
        return resultStore.getAll();
    }
}
