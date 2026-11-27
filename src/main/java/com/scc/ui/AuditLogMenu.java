package com.scc.ui;

import com.scc.dao.ActivityLogDao;
import com.scc.model.ActivityLog;

import com.scc.util.InputHelper;
import com.scc.util.TablePrinter;

import java.util.List;

/** Audit log viewer (Admin only). No SQL here, only calls to ActivityLogDao. */
public class AuditLogMenu {
    private final ActivityLogDao logDao;
    private final InputHelper input;

    public AuditLogMenu(ActivityLogDao logDao, InputHelper input) {
        this.logDao = logDao;
        this.input = input;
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
            System.out.println("[U] Filter by User ID");
            System.out.println("[0] Back");
            String choice = input.readString("Enter choice: ");

            if (choice.equals("0")) return;

            if (choice.equalsIgnoreCase("U")) {
                Integer userId = input.readId("Enter User ID (blank or 0 to cancel): ");
                if (userId != null) {
                    tableDisplay(logDao.getLogsByUserId(userId), "LOGS OF USER #" + userId);
                }
                continue;
            }

            if (choice.equalsIgnoreCase("A")) {
                tableDisplay(logDao.getLogs(null), "ALL AUDIT LOGS");
                continue;
            }

            int index;
            try {
                index = Integer.parseInt(choice);
            } catch (NumberFormatException e) {
                System.out.println("-> Invalid input. Enter a number from the list, A, U, or 0.");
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
        TablePrinter.print(title,
                new String[]{"ID", "USER ID", "USERNAME", "ACTION TYPE", "DESCRIPTION", "TIMESTAMP"},
                logs.stream().map(l -> new Object[]{l.id(), l.userId(), l.username(),
                        l.actionType(), l.description(), l.timestamp()}).toList());
    }
}