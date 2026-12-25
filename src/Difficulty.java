/**
 * Enum of quiz difficulty levels.
 * Each level decides how many seconds a player gets per question.
 */
public enum Difficulty {
    EASY("easy", "Easy", 35),
    MEDIUM("medium", "Medium", 30),
    HARD("hard", "Hard", 25);

    private final String key;
    private final String label;
    private final int secondsPerQuestion;

    Difficulty(String key, String label, int secondsPerQuestion) {
        this.key = key;
        this.label = label;
        this.secondsPerQuestion = secondsPerQuestion;
    }

    public String getKey() {
        return key;
    }

    public String getLabel() {
        return label;
    }

    public int getSecondsPerQuestion() {
        return secondsPerQuestion;
    }

    /**
     * Converts a key such as "easy" into a Difficulty.
     * Throws InvalidQuizException for unknown or empty keys.
     */
    public static Difficulty fromKey(String key) throws InvalidQuizException {
        if (key != null) {
            String cleaned = key.trim();
            for (Difficulty difficulty : values()) {
                if (difficulty.key.equalsIgnoreCase(cleaned)) {
                    return difficulty;
                }
            }
        }
        throw new InvalidQuizException(
                "Unknown difficulty '" + key + "'. Valid difficulties: easy, medium, hard.");
    }
}
