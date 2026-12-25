/**
 * Stores one student's answer for one question, together with whether it was correct.
 * Options are 1-based (1 to 4). The special value UNANSWERED (0) means the
 * question was left blank, for example when the timer ran out.
 */
public class AnswerReview {

    public static final int UNANSWERED = 0;

    private final Question question;
    private final int selectedOption; // 0 = unanswered, 1 to 4 = selected option
    private final boolean correct;

    public AnswerReview(Question question, int selectedOption) throws InvalidQuizException {
        if (question == null) {
            throw new InvalidQuizException("Question cannot be null.");
        }
        if (selectedOption < UNANSWERED || selectedOption > Question.OPTION_COUNT) {
            throw new InvalidQuizException("Selected option must be between 1 and "
                    + Question.OPTION_COUNT + ", or " + UNANSWERED + " for unanswered.");
        }
        this.question = question;
        this.selectedOption = selectedOption;
        this.correct = selectedOption != UNANSWERED && question.isCorrect(selectedOption);
    }

    public Question getQuestion() {
        return question;
    }

    public int getSelectedOption() {
        return selectedOption;
    }

    public int getCorrectOption() {
        return question.getCorrectOption();
    }

    public String getSelectedAnswer() {
        if (selectedOption == UNANSWERED) {
            return "Not answered";
        }
        return question.getOption(selectedOption);
    }

    public String getCorrectAnswer() {
        return question.getCorrectAnswer();
    }

    public boolean isCorrect() {
        return correct;
    }
}
