/**
 * Custom checked exception used when quiz data or a quiz operation is invalid.
 * Examples: an empty question, duplicate options, or an answer out of range.
 */
public class InvalidQuizException extends Exception {

    private static final long serialVersionUID = 1L;

    public InvalidQuizException(String message) {
        super(message);
    }
}
