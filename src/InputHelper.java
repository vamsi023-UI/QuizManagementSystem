import java.util.Scanner;

/**
 * Helper class for reading and validating console input.
 * All prompts are printed here so the menu classes stay simple.
 */
public class InputHelper {

    private final Scanner scanner;

    public InputHelper(Scanner scanner) {
        if (scanner == null) {
            throw new IllegalArgumentException("Scanner cannot be null.");
        }
        this.scanner = scanner;
    }

    /**
     * Reads one line and trims extra spaces.
     * Returns null if the input has ended (for example, Ctrl+Z on Windows).
     */
    public String readLine(String prompt) {
        System.out.print(prompt);
        if (!scanner.hasNextLine()) {
            return null;
        }
        return scanner.nextLine().trim();
    }

    /**
     * Keeps asking until the user enters a non-empty line.
     * Returns null if the input has ended.
     */
    public String readNonEmptyLine(String prompt) {
        while (true) {
            String value = readLine(prompt);
            if (value == null) {
                return null;
            }
            if (!value.isEmpty()) {
                return value;
            }
            System.out.println("Input cannot be empty. Please try again.");
        }
    }

    /**
     * Reads a whole number between min and max (both included).
     * Invalid text or out-of-range numbers show a message and ask again.
     * Returns -1 if the input has ended.
     */
    public int readIntInRange(String prompt, int min, int max) {
        while (true) {
            String value = readLine(prompt);
            if (value == null) {
                return -1;
            }
            try {
                int number = Integer.parseInt(value);
                if (number >= min && number <= max) {
                    return number;
                }
                System.out.println("Invalid choice. Please enter a number between " + min + " and " + max + ".");
            } catch (NumberFormatException e) {
                System.out.println("Invalid input. Please enter a whole number.");
            }
        }
    }
}
