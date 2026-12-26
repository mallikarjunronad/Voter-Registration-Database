package com.voterdb.ui;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Scanner;

/**
 * Reusable Scanner input helpers and formatting utilities for the console UI.
 */
public final class ConsoleHelper {

    public static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE;

    private ConsoleHelper() {
        // Utility class
    }

    public static String readLine(Scanner scanner, String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim();
    }

    public static String readRequiredString(Scanner scanner, String prompt) {
        while (true) {
            String value = readLine(scanner, prompt);
            if (!value.isBlank()) {
                return value;
            }
            System.out.println("  [!] Value cannot be empty. Please try again.");
        }
    }

    public static String readOptionalWithDefault(Scanner scanner, String prompt, String currentValue) {
        String display = currentValue == null ? "" : currentValue;
        String value = readLine(scanner, prompt + " [" + display + "]: ");
        return value.isEmpty() ? currentValue : value;
    }

    public static int readInt(Scanner scanner, String prompt) {
        while (true) {
            String input = readLine(scanner, prompt);
            try {
                return Integer.parseInt(input);
            } catch (NumberFormatException e) {
                System.out.println("  [!] Please enter a valid integer.");
            }
        }
    }

    public static Integer readOptionalInt(Scanner scanner, String prompt) {
        while (true) {
            String input = readLine(scanner, prompt);
            if (input.isEmpty()) {
                return null;
            }
            try {
                return Integer.parseInt(input);
            } catch (NumberFormatException e) {
                System.out.println("  [!] Enter a valid integer or press Enter to skip.");
            }
        }
    }

    public static LocalDate readDate(Scanner scanner, String prompt) {
        while (true) {
            String input = readLine(scanner, prompt + " (YYYY-MM-DD): ");
            try {
                return LocalDate.parse(input, DATE_FORMAT);
            } catch (DateTimeParseException e) {
                System.out.println("  [!] Invalid date format. Use YYYY-MM-DD (e.g., 2001-08-15).");
            }
        }
    }

    public static LocalDate readOptionalDate(Scanner scanner, String prompt, LocalDate currentValue) {
        while (true) {
            String input = readLine(scanner, prompt + " [" + currentValue + "] (YYYY-MM-DD): ");
            if (input.isEmpty()) {
                return currentValue;
            }
            try {
                return LocalDate.parse(input, DATE_FORMAT);
            } catch (DateTimeParseException e) {
                System.out.println("  [!] Invalid date format. Use YYYY-MM-DD or press Enter to keep current.");
            }
        }
    }

    public static boolean confirm(Scanner scanner, String prompt) {
        String input = readLine(scanner, prompt + " (y/n): ");
        return input.equalsIgnoreCase("y") || input.equalsIgnoreCase("yes");
    }

    public static String truncate(String text, int maxLen) {
        if (text == null) {
            return "-";
        }
        if (text.length() <= maxLen) {
            return text;
        }
        return text.substring(0, Math.max(0, maxLen - 3)) + "...";
    }

    public static void printLine(int width) {
        System.out.println("-".repeat(width));
    }

    public static void printHeader(String title) {
        System.out.println();
        printLine(64);
        System.out.println("  " + title);
        printLine(64);
    }
}
