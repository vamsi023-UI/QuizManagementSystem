/**
 * Abstract base class for every person who uses the quiz system.
 * Admin and Student inherit the name and validation logic from this class.
 */
public abstract class Person {

    private final String name;

    protected Person(String name) throws InvalidQuizException {
        if (name == null || name.trim().isEmpty()) {
            throw new InvalidQuizException("Name cannot be empty.");
        }
        this.name = name.trim();
    }

    public String getName() {
        return name;
    }

    // Every subclass must provide its own role ("Admin" or "Student").
    public abstract String getRole();
}
