import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Built-in "AI-style" quiz generator.
 * It stores a curated offline question bank (3 topics x 3 difficulties x 5 questions)
 * and generates a quiz by picking questions and shuffling both question and option order.
 * No paid AI API or internet connection is needed.
 */
public class QuestionBank {

    private final Map<String, List<Question>> pools = new HashMap<>();

    public QuestionBank() {
        try {
            loadCoreJavaEasy();
            loadCoreJavaMedium();
            loadCoreJavaHard();
            loadOopEasy();
            loadOopMedium();
            loadOopHard();
            loadCollectionsEasy();
            loadCollectionsMedium();
            loadCollectionsHard();
        } catch (InvalidQuizException e) {
            // Bank data is fixed and covered by tests, so an error here is a programming mistake.
            throw new IllegalStateException("Built-in question bank is invalid: " + e.getMessage(), e);
        }
    }

    /**
     * Generates a list of questions for the given topic and difficulty.
     * Question order and option order are shuffled so every round feels fresh.
     */
    public List<Question> generateQuestions(Topic topic, Difficulty difficulty, int count, Random random)
            throws InvalidQuizException {

        if (topic == null) {
            throw new InvalidQuizException("Topic is required.");
        }
        if (difficulty == null) {
            throw new InvalidQuizException("Difficulty is required.");
        }
        if (count < 1) {
            throw new InvalidQuizException("Question count must be at least 1.");
        }

        List<Question> pool = pools.get(poolKey(topic, difficulty));
        if (pool == null || pool.isEmpty()) {
            throw new InvalidQuizException("No questions are available for "
                    + topic.getLabel() + " (" + difficulty.getLabel() + ").");
        }
        if (pool.size() < count) {
            throw new InvalidQuizException("Not enough questions in the bank for "
                    + topic.getLabel() + " (" + difficulty.getLabel() + ").");
        }

        Random safeRandom = (random == null) ? new Random() : random;
        List<Question> shuffled = new ArrayList<>(pool);
        Collections.shuffle(shuffled, safeRandom);

        List<Question> selected = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            selected.add(shuffleOptions(shuffled.get(i), safeRandom));
        }
        return selected;
    }

    public int poolSize(Topic topic, Difficulty difficulty) {
        List<Question> pool = pools.get(poolKey(topic, difficulty));
        return (pool == null) ? 0 : pool.size();
    }

    public int totalQuestions() {
        int total = 0;
        for (List<Question> pool : pools.values()) {
            total += pool.size();
        }
        return total;
    }

    // Creates a copy of a question with its four options in a new random order.
    private Question shuffleOptions(Question source, Random random) throws InvalidQuizException {
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < Question.OPTION_COUNT; i++) {
            order.add(i);
        }
        Collections.shuffle(order, random);

        String[] newOptions = new String[Question.OPTION_COUNT];
        int sourceCorrectIndex = source.getCorrectOption() - 1;
        int newCorrectOption = 1;

        for (int newIndex = 0; newIndex < Question.OPTION_COUNT; newIndex++) {
            int oldIndex = order.get(newIndex);
            newOptions[newIndex] = source.getOption(oldIndex + 1);
            if (oldIndex == sourceCorrectIndex) {
                newCorrectOption = newIndex + 1;
            }
        }
        return new Question(source.getQuestionText(), newOptions, newCorrectOption);
    }

    private void add(Topic topic, Difficulty difficulty, String text, String[] options, int correctOption)
            throws InvalidQuizException {
        String key = poolKey(topic, difficulty);
        List<Question> pool = pools.get(key);
        if (pool == null) {
            pool = new ArrayList<>();
            pools.put(key, pool);
        }
        pool.add(new Question(text, options, correctOption));
    }

    private static String poolKey(Topic topic, Difficulty difficulty) {
        return topic.getKey() + "|" + difficulty.getKey();
    }

    // ------------------------------------------------------------------
    // Core Java questions
    // ------------------------------------------------------------------

    private void loadCoreJavaEasy() throws InvalidQuizException {
        add(Topic.CORE_JAVA, Difficulty.EASY,
                "Which keyword is used to define a class in Java?",
                new String[] {"class", "interface", "enum", "package"}, 1);
        add(Topic.CORE_JAVA, Difficulty.EASY,
                "Which method is the entry point of a Java program?",
                new String[] {"start()", "main()", "run()", "init()"}, 2);
        add(Topic.CORE_JAVA, Difficulty.EASY,
                "Which of these is a primitive data type in Java?",
                new String[] {"String", "Integer", "int", "ArrayList"}, 3);
        add(Topic.CORE_JAVA, Difficulty.EASY,
                "Which method is commonly used to print output to the console in Java?",
                new String[] {"System.out.println()", "console.log()", "echo", "print()"}, 1);
        add(Topic.CORE_JAVA, Difficulty.EASY,
                "What is the default value of an int field in a Java class?",
                new String[] {"0", "null", "1", "undefined"}, 1);
    }

    private void loadCoreJavaMedium() throws InvalidQuizException {
        add(Topic.CORE_JAVA, Difficulty.MEDIUM,
                "What is the size of an int in Java?",
                new String[] {"2 bytes", "4 bytes", "8 bytes", "Depends on the JVM"}, 2);
        add(Topic.CORE_JAVA, Difficulty.MEDIUM,
                "Which block always executes, whether an exception occurs or not?",
                new String[] {"try", "catch", "finally", "throw"}, 3);
        add(Topic.CORE_JAVA, Difficulty.MEDIUM,
                "What does == compare when used with two String variables in Java?",
                new String[] {"Their text content", "Their memory references",
                        "Their hash codes", "Their lengths"}, 2);
        add(Topic.CORE_JAVA, Difficulty.MEDIUM,
                "Which of these is NOT a valid access modifier in Java?",
                new String[] {"public", "private", "protected", "friendly"}, 4);
        add(Topic.CORE_JAVA, Difficulty.MEDIUM,
                "What is the result of 7 / 2 when both operands are int in Java?",
                new String[] {"3.5", "3", "4", "3.0"}, 2);
    }

    private void loadCoreJavaHard() throws InvalidQuizException {
        add(Topic.CORE_JAVA, Difficulty.HARD,
                "Which exception is thrown when an array is accessed with an invalid index?",
                new String[] {"ArrayIndexOutOfBoundsException", "NullPointerException",
                        "ClassCastException", "NumberFormatException"}, 1);
        add(Topic.CORE_JAVA, Difficulty.HARD,
                "Calling substring(1, 3) on the string Java returns which value?",
                new String[] {"Ja", "av", "ava", "va"}, 2);
        add(Topic.CORE_JAVA, Difficulty.HARD,
                "Which statement about the finally block is TRUE?",
                new String[] {"It runs only when an exception is thrown",
                        "It runs only when no exception is thrown",
                        "It runs whether or not an exception is thrown",
                        "It cannot be used with try-catch"}, 3);
        add(Topic.CORE_JAVA, Difficulty.HARD,
                "What happens if a public class name does not match its .java file name?",
                new String[] {"It compiles and runs normally",
                        "Compilation fails",
                        "It compiles but fails only at runtime",
                        "The JVM prints a warning and continues"}, 2);
        add(Topic.CORE_JAVA, Difficulty.HARD,
                "Which of these is a checked exception in Java?",
                new String[] {"NullPointerException", "ArrayIndexOutOfBoundsException",
                        "IOException", "ArithmeticException"}, 3);
    }

    // ------------------------------------------------------------------
    // OOP Concepts questions
    // ------------------------------------------------------------------

    private void loadOopEasy() throws InvalidQuizException {
        add(Topic.OOP, Difficulty.EASY,
                "Which OOP concept bundles data and methods into a single unit?",
                new String[] {"Inheritance", "Encapsulation", "Polymorphism", "Abstraction"}, 2);
        add(Topic.OOP, Difficulty.EASY,
                "Which keyword is used to inherit a class in Java?",
                new String[] {"extends", "implements", "inherits", "super"}, 1);
        add(Topic.OOP, Difficulty.EASY,
                "Which method is called automatically when an object is created?",
                new String[] {"main()", "constructor", "finalize()", "toString()"}, 2);
        add(Topic.OOP, Difficulty.EASY,
                "What is an object in Java?",
                new String[] {"A blueprint for creating classes", "An instance of a class",
                        "A reserved keyword", "A type of loop"}, 2);
        add(Topic.OOP, Difficulty.EASY,
                "Which keyword refers to the current object inside a class?",
                new String[] {"self", "this", "super", "me"}, 2);
    }

    private void loadOopMedium() throws InvalidQuizException {
        add(Topic.OOP, Difficulty.MEDIUM,
                "Which OOP principle lets one interface represent different underlying forms?",
                new String[] {"Encapsulation", "Inheritance", "Polymorphism", "Composition"}, 3);
        add(Topic.OOP, Difficulty.MEDIUM,
                "What is method overloading?",
                new String[] {"Multiple methods with the same name but different parameter lists",
                        "A method with the same name and parameters in a subclass",
                        "A method that loads classes at runtime",
                        "A constructor that takes no parameters"}, 1);
        add(Topic.OOP, Difficulty.MEDIUM,
                "Which keyword is used by a subclass to call its parent class constructor?",
                new String[] {"this()", "parent()", "super()", "base()"}, 3);
        add(Topic.OOP, Difficulty.MEDIUM,
                "An abstract class in Java can contain:",
                new String[] {"Only abstract methods", "Only concrete methods",
                        "Both abstract and concrete methods", "No constructors"}, 3);
        add(Topic.OOP, Difficulty.MEDIUM,
                "What is method overriding?",
                new String[] {"Defining a method with the same name and parameters as a parent class method",
                        "Defining two methods with the same name in the same class",
                        "Hiding a variable with a local variable",
                        "Calling the same method twice"}, 1);
    }

    private void loadOopHard() throws InvalidQuizException {
        add(Topic.OOP, Difficulty.HARD,
                "Which statement about interfaces in Java is TRUE?",
                new String[] {"An interface can be instantiated using new",
                        "A class can implement multiple interfaces",
                        "An interface can extend a class",
                        "Interface methods are always final"}, 2);
        add(Topic.OOP, Difficulty.HARD,
                "Which mechanism resolves an overridden method call at runtime in Java?",
                new String[] {"Compile-time binding", "Dynamic method dispatch",
                        "Method overloading", "Static binding"}, 2);
        add(Topic.OOP, Difficulty.HARD,
                "Can a final class in Java be extended?",
                new String[] {"Yes, by any class", "Yes, but only in the same package",
                        "No, it cannot be subclassed", "Only if it has a no-argument constructor"}, 3);
        add(Topic.OOP, Difficulty.HARD,
                "What does super.methodName() do inside a subclass?",
                new String[] {"Calls the current class version of the method",
                        "Calls the parent class version of the method",
                        "Creates a new parent object",
                        "Makes the method static"}, 2);
        add(Topic.OOP, Difficulty.HARD,
                "Which statement about abstract methods is TRUE?",
                new String[] {"They can be declared inside a concrete class",
                        "They have a body but no return type",
                        "They are declared without a body and must be implemented by subclasses",
                        "They are automatically static"}, 3);
    }

    // ------------------------------------------------------------------
    // Collections & Generics questions
    // ------------------------------------------------------------------

    private void loadCollectionsEasy() throws InvalidQuizException {
        add(Topic.COLLECTIONS, Difficulty.EASY,
                "Which collection class allows duplicate elements and keeps insertion order?",
                new String[] {"HashSet", "ArrayList", "TreeSet", "HashMap"}, 2);
        add(Topic.COLLECTIONS, Difficulty.EASY,
                "Which interface is the root of the collection hierarchy (excluding Map)?",
                new String[] {"Collection", "List", "Set", "Queue"}, 1);
        add(Topic.COLLECTIONS, Difficulty.EASY,
                "Which collection stores key-value pairs?",
                new String[] {"List", "Set", "Map", "Queue"}, 3);
        add(Topic.COLLECTIONS, Difficulty.EASY,
                "Which of these collections does NOT allow duplicate elements?",
                new String[] {"ArrayList", "LinkedList", "Set", "Vector"}, 3);
        add(Topic.COLLECTIONS, Difficulty.EASY,
                "Which declaration correctly defines a generic class named Box?",
                new String[] {"class Box<T> { }", "class Box(T) { }",
                        "class Box[T] { }", "generic class Box { }"}, 1);
    }

    private void loadCollectionsMedium() throws InvalidQuizException {
        add(Topic.COLLECTIONS, Difficulty.MEDIUM,
                "What is the time complexity of get(index) on an ArrayList?",
                new String[] {"O(1)", "O(log n)", "O(n)", "O(n log n)"}, 1);
        add(Topic.COLLECTIONS, Difficulty.MEDIUM,
                "Which class implements a doubly linked list in Java?",
                new String[] {"ArrayList", "LinkedList", "Vector", "Stack"}, 2);
        add(Topic.COLLECTIONS, Difficulty.MEDIUM,
                "Which Map implementation maintains the insertion order of keys?",
                new String[] {"HashMap", "TreeMap", "LinkedHashMap", "Hashtable"}, 3);
        add(Topic.COLLECTIONS, Difficulty.MEDIUM,
                "Which interface must a class implement to be sorted with Collections.sort() without a comparator?",
                new String[] {"Serializable", "Comparable", "Comparator", "Cloneable"}, 2);
        add(Topic.COLLECTIONS, Difficulty.MEDIUM,
                "What does the diamond operator <> do in Java generics?",
                new String[] {"Creates a diamond-shaped array",
                        "Infers the type argument from the context",
                        "Removes all generic type checks at runtime",
                        "Compares two generic types"}, 2);
    }

    private void loadCollectionsHard() throws InvalidQuizException {
        add(Topic.COLLECTIONS, Difficulty.HARD,
                "Which of these is NOT a method of the List interface?",
                new String[] {"add(E e)", "get(int index)", "put(K key, V value)", "remove(int index)"}, 3);
        add(Topic.COLLECTIONS, Difficulty.HARD,
                "What happens when you add a duplicate key to a HashMap?",
                new String[] {"It throws a DuplicateKeyException", "It keeps both entries",
                        "It replaces the value for the existing key",
                        "It ignores the new value and keeps the old one"}, 3);
        add(Topic.COLLECTIONS, Difficulty.HARD,
                "Why does Java generics use type erasure?",
                new String[] {"To keep generics compatible with older bytecode and reduce runtime overhead",
                        "To allow primitive type parameters",
                        "To make all generic types immutable",
                        "To enable multiple class inheritance"}, 1);
        add(Topic.COLLECTIONS, Difficulty.HARD,
                "Which Iterator method removes the last element returned by next()?",
                new String[] {"delete()", "remove()", "erase()", "clear()"}, 2);
        add(Topic.COLLECTIONS, Difficulty.HARD,
                "Which Map class keeps its keys sorted in natural order?",
                new String[] {"HashMap", "LinkedHashMap", "TreeMap", "IdentityHashMap"}, 3);
    }
}
