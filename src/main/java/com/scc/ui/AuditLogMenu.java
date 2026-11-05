package com.scc.ui;

import com.scc.dao.ActivityLogDao;
import com.scc.model.ActivityLog;

import java.util.List;
import java.util.Scanner;

/** Audit log viewer (Admin only). No SQL here, only calls to ActivityLogDao. */
public class AuditLogMenu {
    private final ActivityLogDao logDao;
    private final Scanner sc;

    public AuditLogMenu(ActivityLogDao logDao, Scanner sc) {
        this.logDao = logDao;
        this.sc = sc;
    }

    public void display() {
        tableDisplay(logDao.getLogs(null), "ALL AUDIT LOGS");

        while (true) {
            List<String> types = logDao.getActionTypes();

            System.out.println("\nFilter by action type:");
            System.out.println("[A] All logs");
            for (int i = 0; i < types.size(); i++) {
                System.out.printf("[%d] %s%n", i + 1, types.get(i));
            }
            System.out.println("[0] Back");
            System.out.print("Enter choice: ");
            String input = sc.nextLine().trim();

            if (input.equals("0")) return;

            if (input.equalsIgnoreCase("A")) {
                tableDisplay(logDao.getLogs(null), "ALL AUDIT LOGS");
                continue;
            }

            int index;
            try {
                index = Integer.parseInt(input);
            } catch (NumberFormatException e) {
                System.out.println("-> Invalid input. Enter a number from the list, A, or 0.");
                continue;   // re-prompt, no crash
            }

            if (index < 1 || index > types.size()) {
                System.out.println("-> Invalid choice. Try again.");
                continue;
            }

            String type = types.get(index - 1);
            tableDisplay(logDao.getLogs(type), type);
        }
    }

    private void tableDisplay(List<ActivityLog> logs, String title) {
        System.out.println("\n=============================================== " + title + " ===============================================");
        if (logs.isEmpty()) {
            System.out.println("\nNo logs found.");
            return;
        }

        String line = "+------+---------+-----------------+------------------------+------------------------------------------------------------+---------------------+";
        System.out.println(line);
        System.out.printf("| %-4s | %-7s | %-15s | %-22s | %-58s | %-19s |\n",
                "ID", "USER ID", "USERNAME", "ACTION TYPE", "DESCRIPTION", "TIMESTAMP");
        System.out.println(line);
        for (ActivityLog l : logs) {
            String desc = l.description();
            if (desc.length() > 58) desc = desc.substring(0, 55) + "...";
            System.out.printf("| %-4s | %-7s | %-15s | %-22s | %-58s | %-19s |\n",
                    l.id(), l.userId(), l.username(), l.actionType(), desc, l.timestamp());
        }
        System.out.println(line);
    }
}