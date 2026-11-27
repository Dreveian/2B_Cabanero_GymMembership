package com.scc.util;

import java.util.Scanner;

/** All keyboard input and validation in one place. Invalid entries re-prompt. */
public class InputHelper {
    private final Scanner sc;

    public InputHelper(Scanner sc) {
        this.sc = sc;
    }

    private String readLine(String prompt) {
        System.out.print(prompt);
        return sc.nextLine().trim();
    }

    /** Menu choice. Returns -1 if the input is not a number. */
    public int readChoice() {
        try {
            return Integer.parseInt(readLine("Enter choice: "));
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    public String readString(String prompt) {
        while (true) {
            String input = readLine(prompt);
            if (!input.isEmpty()) return input;
            System.out.println("-> It must not be empty.");
        }
    }

    /** Blank input keeps the old value. */
    public String readOptional(String prompt, String oldValue) {
        String input = readLine(prompt + " [" + oldValue + "]: ");
        return input.isEmpty() ? oldValue : input;
    }

    /** Returns null if the user enters blank or 0 (cancel). */
    public Integer readId(String prompt) {
        while (true) {
            String input = readLine(prompt);
            if (input.isEmpty() || input.equals("0")) return null;
            try {
                int id = Integer.parseInt(input);
                if (id > 0) return id;
            } catch (NumberFormatException ignored) {
                // falls through to the message below
            }
            System.out.println("-> Invalid ID. Enter a positive number, or 0 to cancel.");
        }
    }

    public int readInt(String prompt, int min, int max) {
        while (true) {
            try {
                int value = Integer.parseInt(readLine(prompt));
                if (value >= min && value <= max) return value;
            } catch (NumberFormatException ignored) {
                // falls through to the message below
            }
            System.out.printf("-> Enter a whole number from %d to %d.%n", min, max);
        }
    }

    /** Rejects text, zero, negatives, NaN, Infinity and very large values. */
    public double readAmount(String prompt) {
        while (true) {
            try {
                double value = Double.parseDouble(readLine(prompt));
                if (Double.isFinite(value) && value > 0 && value <= 1_000_000) return value;
            } catch (NumberFormatException ignored) {
                // falls through to the message below
            }
            System.out.println("-> Invalid amount. Enter a number greater than 0 (max 1,000,000).");
        }
    }

    public String readContact(String prompt) {
        while (true) {
            String input = readLine(prompt);
            if (isContact(input)) return input;
            System.out.println("-> Invalid contact. Use 11 digits starting with 09.");
        }
    }

    public boolean isContact(String value) {
        return value.matches("09\\d{9}");
    }

    public String readUsername(String prompt) {
        while (true) {
            String input = readLine(prompt);
            if (input.matches("[A-Za-z0-9_]{4,20}")) return input;
            System.out.println("-> Invalid username. Use 4-20 letters, numbers, or underscore only.");
        }
    }

    /** Not trimmed, so that a password is compared exactly as typed. */
    public String readSecret(String prompt) {
        System.out.print(prompt);
        return sc.nextLine();
    }

    public String readPassword(String prompt) {
        while (true) {
            String input = readSecret(prompt);
            if (input.length() >= 6) return input;
            System.out.println("-> Password is too short. Use at least 6 characters.");
        }
    }

    public boolean confirm(String prompt) {
        while (true) {
            String input = readLine(prompt + " (Y/N): ");
            if (input.equalsIgnoreCase("Y")) return true;
            if (input.equalsIgnoreCase("N")) return false;
            System.out.println("-> Please enter Y or N.");
        }
    }
}