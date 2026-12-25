/**
 * Represents a student who takes the quiz.
 * Inherits from the abstract class Person.
 */
public class Student extends Person {

    public Student(String name) throws InvalidQuizException {
        super(name);
    }

    @Override
    public String getRole() {
        return "Student";
    }
}
