package wildliferescue.ui;

import wildliferescue.exception.InvalidInputException;
import wildliferescue.exception.RescueException;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Scanner;
import java.util.function.Function;

public class InputHelper {

    private final Scanner scanner;

    public InputHelper(Scanner scanner) {
        this.scanner = scanner;
    }

    public String readLine(String prompt) {
        System.out.print(prompt);
        if (!scanner.hasNextLine()) {
            System.out.println("\nInput closed. Goodbye.");
            System.exit(0);
        }
        return scanner.nextLine().trim();
    }

    public int readInt(String prompt, int min, int max) {
        while (true) {
            String text = readLine(prompt);
            try {
                int value = Integer.parseInt(text);
                if (value < min || value > max) {
                    throw new InvalidInputException("Enter a number from " + min + " to " + max + ".");
                }
                return value;
            } catch (NumberFormatException e) {
                System.out.println("  Error: '" + text + "' is not a whole number.");
            } catch (InvalidInputException e) {
                System.out.println("  Error: " + e.getMessage());
            }
        }
    }

    public boolean readYesNo(String prompt) {
        while (true) {
            String text = readLine(prompt + " (y/n): ").toLowerCase();
            if (text.equals("y") || text.equals("yes")) {
                return true;
            }
            if (text.equals("n") || text.equals("no")) {
                return false;
            }
            System.out.println("  Error: please answer y or n.");
        }
    }

    public LocalDate readOptionalDate(String prompt) {
        while (true) {
            String text = readLine(prompt);
            if (text.isEmpty()) {
                return null;
            }
            try {
                return LocalDate.parse(text);
            } catch (DateTimeParseException e) {
                System.out.println("  Error: '" + text + "' is not a date in the form yyyy-mm-dd.");
            }
        }
    }

    public <T> T readValid(String prompt, Function<String, T> converter) {
        while (true) {
            try {
                return converter.apply(readLine(prompt));
            } catch (RescueException e) {
                System.out.println("  Error: " + e.getMessage());
            }
        }
    }
}
