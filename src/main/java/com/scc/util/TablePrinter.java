package com.scc.util;

import java.util.List;

/** Prints aligned console tables using printf. */
public class TablePrinter {

    public static void print(String title, String[] headers, List<Object[]> rows) {
        System.out.println("\n=============== " + title + " ===============");
        if (rows.isEmpty()) {
            System.out.println("No records found.");
            return;
        }

        int[] widths = new int[headers.length];
        for (int i = 0; i < headers.length; i++) {
            widths[i] = headers[i].length();
            for (Object[] row : rows) {
                widths[i] = Math.max(widths[i], text(row[i]).length());
            }
        }

        StringBuilder line = new StringBuilder("+");
        for (int w : widths) line.append("-".repeat(w + 2)).append('+');

        System.out.println(line);
        printRow(headers, widths);
        System.out.println(line);
        for (Object[] row : rows) printRow(row, widths);
        System.out.println(line);
    }

    private static void printRow(Object[] row, int[] widths) {
        System.out.print("|");
        for (int i = 0; i < row.length; i++) {
            System.out.printf(" %-" + widths[i] + "s |", text(row[i]));
        }
        System.out.println();
    }

    private static String text(Object value) {
        return value == null ? "-" : value.toString();
    }
}