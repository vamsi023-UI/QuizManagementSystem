/**
 * Represents the quiz admin who manages questions.
 * Inherits from the abstract class Person.
 */
public class Admin extends Person {

    public Admin(String name) throws InvalidQuizException {
        super(name);
    }

    @Override
    public String getRole() {
        return "Admin";
    }
}
