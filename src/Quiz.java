import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Represents one generated quiz round in the Quiz Arena.
 * A Quiz has a unique id, a topic, a difficulty, its questions and a time limit.
 * Correct answers are kept on the server and are NOT sent to the browser.
 */
public class Quiz {

    // Static variable: every generated quiz gets a unique id (ARENA-1, ARENA-2, ...).
    private static int nextQuizNumber = 1;

    private final String quizId;
    private final Topic topic;
    private final Difficulty difficulty;
    private final List<Question> questions;
    private final int timeLimitSeconds;

    public Quiz(Topic topic, Difficulty difficulty, List<Question> questions)
            throws InvalidQuizException {

        if (topic == null) {
            throw new InvalidQuizException("Topic cannot be null.");
        }
        if (difficulty == null) {
            throw new InvalidQuizException("Difficulty cannot be null.");
        }
        if (questions == null || questions.isEmpty()) {
            throw new InvalidQuizException("A quiz must contain at least one question.");
        }
        for (Question question : questions) {
            if (question == null) {
                throw new InvalidQuizException("A quiz cannot contain a null question.");
            }
        }

        this.quizId = "ARENA-" + nextQuizNumber;
        nextQuizNumber++;
        this.topic = topic;
        this.difficulty = difficulty;
        this.questions = Collections.unmodifiableList(new ArrayList<>(questions));
        this.timeLimitSeconds = this.questions.size() * difficulty.getSecondsPerQuestion();
    }

    public String getQuizId() {
        return quizId;
    }

    public Topic getTopic() {
        return topic;
    }

    public Difficulty getDifficulty() {
        return difficulty;
    }

    public List<Question> getQuestions() {
        return questions;
    }

    public int getQuestionCount() {
        return questions.size();
    }

    public int getTimeLimitSeconds() {
        return timeLimitSeconds;
    }
}
