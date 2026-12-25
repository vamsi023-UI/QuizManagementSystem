import java.util.ArrayList;
import java.util.List;

/**
 * Simple evaluator that checks each answer, builds the answer review
 * and calculates the student's score and grade.
 * Implements the Evaluator interface.
 *
 * An answer of 0 means "unanswered" and is always marked wrong.
 */
public class ScoreEvaluator implements Evaluator {

    @Override
    public QuizResult evaluate(Student student, List<Question> questions, List<Integer> selectedAnswers)
            throws InvalidQuizException {

        if (student == null) {
            throw new InvalidQuizException("Student cannot be null.");
        }
        if (questions == null || questions.isEmpty()) {
            throw new InvalidQuizException("The quiz has no questions to evaluate.");
        }
        if (selectedAnswers == null || selectedAnswers.size() != questions.size()) {
            int answerCount = (selectedAnswers == null) ? 0 : selectedAnswers.size();
            throw new InvalidQuizException("Number of answers (" + answerCount
                    + ") must match number of questions (" + questions.size() + ").");
        }

        List<AnswerReview> reviews = new ArrayList<>();
        for (int i = 0; i < questions.size(); i++) {
            Question question = questions.get(i);
            if (question == null) {
                throw new InvalidQuizException("Question " + (i + 1) + " is missing.");
            }

            Integer selected = selectedAnswers.get(i);
            if (selected == null) {
                throw new InvalidQuizException("Answer for question " + (i + 1) + " is missing.");
            }
            if (selected < AnswerReview.UNANSWERED || selected > Question.OPTION_COUNT) {
                throw new InvalidQuizException("Answer for question " + (i + 1)
                        + " must be between 1 and " + Question.OPTION_COUNT
                        + " (or 0 if unanswered).");
            }

            // AnswerReview checks whether this answer is correct.
            reviews.add(new AnswerReview(question, selected));
        }

        return new QuizResult(student.getName(), reviews);
    }
}
