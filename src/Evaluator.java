import java.util.List;

/**
 * Interface for classes that can evaluate a quiz attempt.
 * Any evaluator must take a student, the questions and the chosen answers
 * and return a completed QuizResult.
 */
public interface Evaluator {

    QuizResult evaluate(Student student, List<Question> questions, List<Integer> selectedAnswers)
            throws InvalidQuizException;
}
