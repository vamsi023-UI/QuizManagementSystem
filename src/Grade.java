/**
 * Enum that stores the possible grades and their descriptions.
 * The static method fromPercentage() converts a percentage into a Grade.
 */
public enum Grade {
    A("Excellent"),
    B("Good"),
    C("Average"),
    D("Needs Improvement"),
    F("Fail");

    private final String description;

    Grade(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }

    /**
     * Returns the grade for a percentage (0 to 100).
     * A: 90 and above, B: 75 and above, C: 60 and above,
     * D: 40 and above, F: below 40.
     */
    public static Grade fromPercentage(double percentage) {
        if (Double.isNaN(percentage) || percentage < 0 || percentage > 100) {
            throw new IllegalArgumentException("Percentage must be between 0 and 100.");
        }
        if (percentage >= 90) {
            return A;
        }
        if (percentage >= 75) {
            return B;
        }
        if (percentage >= 60) {
            return C;
        }
        if (percentage >= 40) {
            return D;
        }
        return F;
    }
}
