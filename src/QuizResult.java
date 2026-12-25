import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Stores the complete result of one student's quiz attempt:
 * student name, score, percentage, grade and the answer review.
 */
public class QuizResult {

    // Static variable: gives every created result a unique id (1, 2, 3, ...).
    private static int nextResultId = 1;

    private final int resultId;
    private final String studentName;
    private final List<AnswerReview> reviews;
    private final int totalQuestions;
    private final int correctAnswers;
    private final double percentage;
    private final Grade grade;

    public QuizResult(String studentName, List<AnswerReview> reviews) throws InvalidQuizException {
        if (studentName == null || studentName.trim().isEmpty()) {
            throw new InvalidQuizException("Student name cannot be empty.");
        }
        if (reviews == null || reviews.isEmpty()) {
            throw new InvalidQuizException("A quiz result must contain at least one answer review.");
        }

        int correctCount = 0;
        for (AnswerReview review : reviews) {
            if (review == null) {
                throw new InvalidQuizException("Answer review cannot be null.");
            }
            if (review.isCorrect()) {
                correctCount++;
            }
        }

        // All data is valid, so now create the result and update the static counter.
        this.resultId = nextResultId;
        nextResultId++;
        this.studentName = studentName.trim();
        // Store a read-only copy so the result cannot be changed later.
        this.reviews = Collections.unmodifiableList(new ArrayList<>(reviews));
        this.totalQuestions = this.reviews.size();
        this.correctAnswers = correctCount;
        this.percentage = (correctCount * 100.0) / totalQuestions;
        this.grade = Grade.fromPercentage(percentage);
    }

    public int getResultId() {
        return resultId;
    }

    public String getStudentName() {
        return studentName;
    }

    public List<AnswerReview> getReviews() {
        return reviews;
    }

    public int getTotalQuestions() {
        return totalQuestions;
    }

    public int getCorrectAnswers() {
        return correctAnswers;
    }

    public int getWrongAnswers() {
        return totalQuestions - correctAnswers;
    }

    public double getPercentage() {
        return percentage;
    }

    public Grade getGrade() {
        return grade;
    }

    // Static method: returns how many results have been created in this program run.
    public static int getTotalResultsCreated() {
        return nextResultId - 1;
    }
}
