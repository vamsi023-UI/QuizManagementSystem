import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;

/**
 * Console user interface and entry point of the Quiz Management System.
 *
 * Main menu:
 *   1. Admin Menu
 *   2. Student: Take Quiz
 *   3. View Quiz Results
 *   0. Exit
 */
public class QuizApp {

    private final InputHelper input;
    private final QuizManager quizManager;
    private final Admin admin;

    public QuizApp(Scanner scanner) {
        this.input = new InputHelper(scanner);
        this.quizManager = new QuizManager();
        try {
            this.admin = new Admin("Quiz Admin");
        } catch (InvalidQuizException e) {
            // "Quiz Admin" is always a valid name, so this should never happen.
            throw new IllegalStateException("Could not create the default admin.", e);
        }
    }

    public static void main(String[] args) {
        QuizApp app = new QuizApp(new Scanner(System.in));
        app.run();
    }

    /**
     * Runs the main menu loop until the user chooses Exit or the input ends.
     */
    public void run() {
        printWelcome();

        boolean running = true;
        while (running) {
            printMainMenu();
            int choice = input.readIntInRange("Enter your choice: ", 0, 3);

            switch (choice) {
                case 1:
                    runAdminMenu();
                    break;
                case 2:
                    takeQuiz();
                    break;
                case 3:
                    showResults();
                    break;
                case 0:
                    running = false;
                    break;
                case -1:
                    // InputHelper returns -1 when there are no more input lines.
                    System.out.println("\nInput ended. Exiting the program.");
                    running = false;
                    break;
                default:
                    System.out.println("Invalid choice. Please try again.");
                    break;
            }
        }

        System.out.println("\nThank you for using the Quiz Management System. Goodbye!");
    }

    // ------------------------------------------------------------------
    // Welcome and menus
    // ------------------------------------------------------------------

    private void printWelcome() {
        System.out.println("==================================================");
        System.out.println("            QUIZ MANAGEMENT SYSTEM");
        System.out.println("==================================================");
        System.out.println("A simple console-based quiz application.");
    }

    private void printMainMenu() {
        System.out.println("\n---------------- MAIN MENU ----------------");
        System.out.println("1. Admin Menu");
        System.out.println("2. Student: Take Quiz");
        System.out.println("3. View Quiz Results");
        System.out.println("0. Exit");
        System.out.println("-------------------------------------------");
    }

    // ------------------------------------------------------------------
    // Admin menu
    // ------------------------------------------------------------------

    private void runAdminMenu() {
        boolean inAdminMenu = true;

        while (inAdminMenu) {
            System.out.println("\n------------- ADMIN MENU -------------");
            System.out.println("Logged in as: " + admin.getName() + " (" + admin.getRole() + ")");
            System.out.println("1. Add a Question");
            System.out.println("2. View All Questions");
            System.out.println("3. Delete a Question");
            System.out.println("0. Back to Main Menu");
            System.out.println("--------------------------------------");

            int choice = input.readIntInRange("Enter your choice: ", 0, 3);

            switch (choice) {
                case 1:
                    addQuestion();
                    break;
                case 2:
                    displayQuestions();
                    break;
                case 3:
                    deleteQuestion();
                    break;
                case 0:
                    inAdminMenu = false;
                    break;
                case -1:
                    // The main menu loop will notice the end of input and exit.
                    inAdminMenu = false;
                    break;
                default:
                    System.out.println("Invalid choice. Please try again.");
                    break;
            }
        }
    }

    private void addQuestion() {
        System.out.println("\n--- Add a New Question ---");

        String questionText = input.readNonEmptyLine("Enter the question: ");
        if (questionText == null) {
            System.out.println("Input ended. Question was not added.");
            return;
        }

        String[] options = new String[Question.OPTION_COUNT];
        for (int i = 0; i < options.length; i++) {
            options[i] = input.readNonEmptyLine("Enter option " + (i + 1) + ": ");
            if (options[i] == null) {
                System.out.println("Input ended. Question was not added.");
                return;
            }
        }

        int correctOption = input.readIntInRange(
                "Enter the correct option number (1-" + Question.OPTION_COUNT + "): ",
                1, Question.OPTION_COUNT);
        if (correctOption == -1) {
            System.out.println("Input ended. Question was not added.");
            return;
        }

        try {
            Question question = new Question(questionText, options, correctOption);
            quizManager.addQuestion(question);
            System.out.println("Question added successfully! Total questions in quiz: "
                    + quizManager.getQuestionCount());
        } catch (InvalidQuizException e) {
            System.out.println("Question not added: " + e.getMessage());
        }
    }

    private void displayQuestions() {
        List<Question> questions = quizManager.getQuestions();
        if (questions.isEmpty()) {
            System.out.println("\nNo questions have been added yet.");
            return;
        }

        System.out.println("\n---------------- ALL QUESTIONS (" + questions.size() + ") ----------------");
        for (int i = 0; i < questions.size(); i++) {
            Question question = questions.get(i);
            System.out.println((i + 1) + ". " + question.getQuestionText());
            for (int option = 1; option <= Question.OPTION_COUNT; option++) {
                System.out.println("   " + option + ") " + question.getOption(option));
            }
            System.out.println("   Correct answer: " + question.getCorrectOption()
                    + ") " + question.getCorrectAnswer());
        }
        System.out.println("-------------------------------------------------------");
    }

    private void deleteQuestion() {
        List<Question> questions = quizManager.getQuestions();
        if (questions.isEmpty()) {
            System.out.println("\nNo questions have been added yet, so there is nothing to delete.");
            return;
        }

        displayQuestions();
        int number = input.readIntInRange(
                "Enter the question number to delete (0 to cancel): ", 0, questions.size());

        if (number == -1) {
            System.out.println("Input ended. Delete cancelled.");
            return;
        }
        if (number == 0) {
            System.out.println("Delete cancelled.");
            return;
        }

        try {
            Question removed = quizManager.deleteQuestion(number);
            System.out.println("Deleted question " + number + ": " + removed.getQuestionText());
        } catch (InvalidQuizException e) {
            System.out.println("Could not delete question: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------
    // Student: take quiz
    // ------------------------------------------------------------------

    private void takeQuiz() {
        System.out.println("\n--- Take Quiz ---");

        if (!quizManager.hasQuestions()) {
            System.out.println("No questions are available yet.");
            System.out.println("Please ask the admin to add questions first.");
            return;
        }

        String name = input.readNonEmptyLine("Enter your name: ");
        if (name == null) {
            System.out.println("Input ended. Quiz cancelled.");
            return;
        }

        Student student;
        try {
            student = new Student(name);
        } catch (InvalidQuizException e) {
            System.out.println("Invalid student name: " + e.getMessage());
            return;
        }

        List<Question> questions = quizManager.getQuestions();
        System.out.println("\nWelcome, " + student.getName() + " (" + student.getRole() + ")!");
        System.out.println("There are " + questions.size() + " question(s). Answer each one carefully.");

        List<Integer> answers = new ArrayList<>();

        for (int i = 0; i < questions.size(); i++) {
            Question question = questions.get(i);

            System.out.println("\nQuestion " + (i + 1) + " of " + questions.size() + ": "
                    + question.getQuestionText());
            for (int option = 1; option <= Question.OPTION_COUNT; option++) {
                System.out.println("   " + option + ") " + question.getOption(option));
            }

            int answer = input.readIntInRange(
                    "Your answer (1-" + Question.OPTION_COUNT + "): ", 1, Question.OPTION_COUNT);
            if (answer == -1) {
                System.out.println("\nInput ended before the quiz was completed.");
                System.out.println("Quiz cancelled, and no result was saved.");
                return;
            }
            answers.add(answer);
        }

        try {
            QuizResult result = quizManager.submitQuiz(student, answers);
            displayResult(result);
        } catch (InvalidQuizException e) {
            System.out.println("Could not evaluate the quiz: " + e.getMessage());
        }
    }

    private void displayResult(QuizResult result) {
        System.out.println("\n================ QUIZ RESULT ================");
        System.out.println("Student    : " + result.getStudentName());
        System.out.println("Score      : " + result.getCorrectAnswers() + " / " + result.getTotalQuestions());
        System.out.println("Percentage : " + formatPercentage(result.getPercentage()));
        System.out.println("Grade      : " + result.getGrade() + " (" + result.getGrade().getDescription() + ")");
        System.out.println("Correct    : " + result.getCorrectAnswers());
        System.out.println("Wrong      : " + result.getWrongAnswers());

        System.out.println("\n---------------- ANSWER REVIEW ----------------");
        List<AnswerReview> reviews = result.getReviews();
        for (int i = 0; i < reviews.size(); i++) {
            AnswerReview review = reviews.get(i);
            String status = review.isCorrect() ? "CORRECT" : "WRONG";

            System.out.println((i + 1) + ". [" + status + "] " + review.getQuestion().getQuestionText());
            System.out.println("   Your answer    : " + review.getSelectedOption()
                    + ") " + review.getSelectedAnswer());
            System.out.println("   Correct answer : " + review.getCorrectOption()
                    + ") " + review.getCorrectAnswer());
        }
        System.out.println("-----------------------------------------------");
        System.out.println("Result saved successfully.");
    }

    // ------------------------------------------------------------------
    // View quiz results
    // ------------------------------------------------------------------

    private void showResults() {
        List<QuizResult> results = quizManager.getResults();
        if (results.isEmpty()) {
            System.out.println("\nNo quiz results yet. A student needs to take the quiz first.");
            return;
        }

        System.out.println("\n------------------------ QUIZ RESULTS ------------------------");
        System.out.printf(Locale.US, "%-4s %-24s %-7s %-11s %s%n",
                "No.", "Student Name", "Score", "Percentage", "Grade");
        System.out.println("--------------------------------------------------------------");

        double totalPercentage = 0.0;
        QuizResult topper = results.get(0);

        for (int i = 0; i < results.size(); i++) {
            QuizResult result = results.get(i);
            System.out.printf(Locale.US, "%-4d %-24s %-7s %-11s %s (%s)%n",
                    (i + 1),
                    result.getStudentName(),
                    result.getCorrectAnswers() + "/" + result.getTotalQuestions(),
                    formatPercentage(result.getPercentage()),
                    result.getGrade(),
                    result.getGrade().getDescription());

            totalPercentage += result.getPercentage();
            if (result.getPercentage() > topper.getPercentage()) {
                topper = result;
            }
        }

        double averagePercentage = totalPercentage / results.size();

        System.out.println("--------------------------------------------------------------");
        System.out.println("Total attempts : " + results.size());
        System.out.println("Average score  : " + formatPercentage(averagePercentage));
        System.out.println("Highest score  : " + formatPercentage(topper.getPercentage())
                + " (" + topper.getStudentName() + ")");
    }

    // Static helper: formats a percentage with two digits and a dot (for example 80.00%).
    private static String formatPercentage(double percentage) {
        return String.format(Locale.US, "%.2f%%", percentage);
    }
}
