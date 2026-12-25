/**
 * Enum of quiz topics available in the Arena quiz generator.
 * Each topic has a URL-friendly key, a display label and a short tagline.
 */
public enum Topic {
    CORE_JAVA("core-java", "Core Java", "Syntax, data types, strings and flow"),
    OOP("oop", "OOP Concepts", "Classes, inheritance and polymorphism"),
    COLLECTIONS("collections", "Collections & Generics", "Lists, maps, sets and type-safe code");

    private final String key;
    private final String label;
    private final String tagline;

    Topic(String key, String label, String tagline) {
        this.key = key;
        this.label = label;
        this.tagline = tagline;
    }

    public String getKey() {
        return key;
    }

    public String getLabel() {
        return label;
    }

    public String getTagline() {
        return tagline;
    }

    /**
     * Converts a key such as "core-java" into a Topic.
     * Throws InvalidQuizException for unknown or empty keys.
     */
    public static Topic fromKey(String key) throws InvalidQuizException {
        if (key != null) {
            String cleaned = key.trim();
            for (Topic topic : values()) {
                if (topic.key.equalsIgnoreCase(cleaned)) {
                    return topic;
                }
            }
        }
        throw new InvalidQuizException(
                "Unknown topic '" + key + "'. Valid topics: core-java, oop, collections.");
    }
}
