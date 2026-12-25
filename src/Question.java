/**
 * Represents one multiple-choice question with exactly four options.
 * The correct option is stored as a number from 1 to 4.
 */
public class Question {

    // Static constant: every question has this many options.
    public static final int OPTION_COUNT = 4;

    private final String questionText;
    private final String[] options;
    private final int correctOption; // 1 to 4

    public Question(String questionText, String[] options, int correctOption)
            throws InvalidQuizException {

        if (questionText == null || questionText.trim().isEmpty()) {
            throw new InvalidQuizException("Question text cannot be empty.");
        }
        if (options == null || options.length != OPTION_COUNT) {
            throw new InvalidQuizException("A question must have exactly " + OPTION_COUNT + " options.");
        }

        // Trim every option and make sure none of them is empty.
        String[] cleanedOptions = new String[OPTION_COUNT];
        for (int i = 0; i < OPTION_COUNT; i++) {
            if (options[i] == null || options[i].trim().isEmpty()) {
                throw new InvalidQuizException("Option " + (i + 1) + " cannot be empty.");
            }
            cleanedOptions[i] = options[i].trim();
        }

        // Reject duplicate options (ignoring upper/lower case).
        for (int i = 0; i < OPTION_COUNT; i++) {
            for (int j = i + 1; j < OPTION_COUNT; j++) {
                if (cleanedOptions[i].equalsIgnoreCase(cleanedOptions[j])) {
                    throw new InvalidQuizException("All options must be different. Option "
                            + (i + 1) + " and option " + (j + 1) + " are the same.");
                }
            }
        }

        if (correctOption < 1 || correctOption > OPTION_COUNT) {
            throw new InvalidQuizException("Correct option must be between 1 and " + OPTION_COUNT + ".");
        }

        this.questionText = questionText.trim();
        this.options = cleanedOptions;
        this.correctOption = correctOption;
    }

    public String getQuestionText() {
        return questionText;
    }

    // Returns a copy so outside code cannot change the stored options.
    public String[] getOptions() {
        return options.clone();
    }

    // optionNumber is 1-based (1 to 4).
    public String getOption(int optionNumber) {
        if (optionNumber < 1 || optionNumber > OPTION_COUNT) {
            throw new IllegalArgumentException("Option number must be between 1 and " + OPTION_COUNT + ".");
        }
        return options[optionNumber - 1];
    }

    public int getCorrectOption() {
        return correctOption;
    }

    public String getCorrectAnswer() {
        return options[correctOption - 1];
    }

    public boolean isCorrect(int optionNumber) {
        return optionNumber == correctOption;
    }
}
