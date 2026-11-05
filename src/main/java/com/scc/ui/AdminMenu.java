package com.scc.ui;

import com.scc.dao.ActivityLogDao;
import com.scc.dao.MemberDao;
import com.scc.dao.PaymentDao;
import com.scc.dao.UserDao;
import com.scc.model.User;

import java.util.List;
import java.util.Objects;
import java.util.Scanner;

public class AdminMenu {
    private final UserDao userDao;
    private final MemberMenu memberMenu;
    private final AuditLogMenu auditLogMenu;
    private final Scanner sc;

    public AdminMenu(UserDao userDao, ActivityLogDao logDao, MemberDao memberDao,
                     PaymentDao paymentDao, Scanner sc) {
        this.userDao = userDao;
        this.memberMenu = new MemberMenu(memberDao, paymentDao, sc);
        this.auditLogMenu = new AuditLogMenu(logDao, sc);
        this.sc = sc;
    }

    public void display(User admin) {
        int choice;
        do {
            System.out.println("==========================================");
            System.out.println("        GYM MEMBERSHIP SYSTEM");
            System.out.println("        ADMIN MENU");
            System.out.println("==========================================");
            System.out.println("[1] Manage Users");
            System.out.println("[2] Manage Membership Plans");
            System.out.println("[3] Manage Members");
            System.out.println("[4] Payments & Renewals");
            System.out.println("[5] Attendance");
            System.out.println("[6] Reports");
            System.out.println("[7] Audit Logs");
            System.out.println("[0] Logout");
            System.out.println("------------------------------------------");
            System.out.print("Enter choice: ");

            try {
                choice = Integer.parseInt(sc.nextLine().trim());
            } catch (NumberFormatException e) {
                choice = -1;
            }

            switch (choice) {
                case 1:
                    manageUsers(admin);
                    break;
                case 3:
                    memberMenu.manageMembers(admin);
                    break;
                case 4:
                    memberMenu.processPayment(admin);
                    break;
                case 7:
                    auditLogMenu.display();
                    break;
                case 2:
                case 5:
                case 6:
                    System.out.println("\nComing soon...\n");
                    break;
                case 0:
                    System.out.println("\nLogging out... Goodbye!");
                    break;
                default:
                    System.out.println("\nInvalid choice. Try again.\n");
            }
        } while (choice != 0);
    }

    // ================= MANAGE USERS =================

    private void manageUsers(User admin) {
        int choice;
        do {
            System.out.println("\n==========================================");
            System.out.println("        MANAGE USERS");
            System.out.println("==========================================");
            System.out.println("[1] Add User");
            System.out.println("[2] View All Users");
            System.out.println("[3] Pending Approvals");
            System.out.println("[4] Change User Role");
            System.out.println("[5] Change User Status");
            System.out.println("[0] Back");
            System.out.println("------------------------------------------");
            System.out.print("Enter choice: ");

            try {
                choice = Integer.parseInt(sc.nextLine().trim());
            } catch (NumberFormatException e) {
                choice = -1;
            }

            switch (choice) {
                case 1:
                    handleAddUser(admin);
                    break;
                case 2:
                    filterStatus();
                    break;
                case 3:
                    handlePending(admin, "PENDING");
                    break;
                case 4:
                    handleChangeRole(admin);
                    break;
                case 5:
                    handleChangeStatus(admin);
                    break;
                case 0:
                    System.out.println();
                    break;
                default:
                    System.out.println("\nInvalid choice. Try again.");
            }
        } while (choice != 0);
    }

    private void handleAddUser(User admin) {
        System.out.println("\n---------- ADD USER ----------");

        String fullname = readString("Full name: ");

        String username;
        while (true) {
            username = readString("Username (4-20 letters/numbers/underscore): ");
            if (username.matches("[A-Za-z0-9_]{4,20}")) break;
            System.out.println("-> Invalid username. Use 4-20 letters, numbers, or underscore only.");
        }

        String password;
        while (true) {
            System.out.print("Password (at least 6 characters): ");
            password = sc.nextLine();
            if (password.length() >= 6) break;
            System.out.println("-> Password is too short. Try again.");
        }

        String role = readValidRole();
        if (role == null) {
            System.out.println("-> Cancelled.");
            return;
        }

        if (userDao.addUser(admin.user_id(), fullname, username, password, role)) {
            System.out.println("-> User " + username + " added as " + role + " (APPROVED).");
        } else {
            System.out.println("-> [ERROR] Failed to add user.");
        }
    }

    private void tableDisplay(List<User> users, String title) {
        System.out.println("\n====================================== " + title + " ======================================");
        if (users.isEmpty()) {
            System.out.println("\nNo users found.");
            return;
        }

        System.out.println("\n+------+--------------------+--------------------+--------------+----------+---------------------+");
        System.out.printf("| %-4s | %-18s | %-18s | %-12s | %-8s | %-19s |\n", "ID", "USERNAME", "FULL NAME", "ROLE", "STATUS", "DATE CREATED");
        System.out.println("+------+--------------------+--------------------+--------------+----------+---------------------+");
        for (User u : users) {
            System.out.printf("| %-4s | %-18s | %-18s | %-12s | %-8s | %-19s |\n", u.user_id(), u.username(), u.fullname(), u.role(), u.status(), u.created_at());
        }
        System.out.println("+------+--------------------+--------------------+--------------+----------+---------------------+");
    }

    private void filterStatus() {
        tableDisplay(userDao.getUsers(null), "ALL USERS");
        while (true) {
            String input = readString("Filter ([1] APPROVED | [2] PENDING | [3] REJECTED | [0] Back): ");

            if (input.equals("0")) {
                return;
            }

            String status = input.equals("1") ? "APPROVED" : input.equals("2") ? "PENDING" : input.equals("3") ? "REJECTED" : null;

            if (status != null) {
                tableDisplay(userDao.getUsers(status), status);
            } else {
                System.out.println("Invalid choice. Try again.");
            }
        }
    }

    private void handlePending(User admin, String pending) {
        List<User> user = userDao.getUsers(pending);

        tableDisplay(user, "PENDING USER APPROVALS");

        if (user.isEmpty()) return;

        Integer id = askId("\nEnter User ID to review (blank to cancel): ");
        if (id == null) return;

        User target = userDao.findById(id);
        if (target == null || !"PENDING".equals(target.status())) {
            System.out.println("-> That user is not in the pending list.");
            return;
        }

        String c = readString("[1] Approve | [2] Reject | [0] Cancel: ");

        switch (c) {
            case "1":
                if (userDao.approveUser(admin.user_id(), id)) {
                    System.out.println("-> " + target.username() + " approved.");
                } else {
                    System.out.println("-> [ERROR] Failed to approve.");
                }
                break;
            case "2":
                if (userDao.rejectUser(admin.user_id(), id)) {
                    System.out.println("-> " + target.username() + " rejected.");
                } else {
                    System.out.println("-> [ERROR] Failed to reject.");
                }
                break;
            case "0":
                System.out.println("-> Cancelled.");
                break;
            default:
                System.out.println("-> Invalid choice.");
        }
    }

    private void handleChangeRole(User admin) {
        tableDisplay(userDao.getUsers(null), "UPDATE USER ROLE");

        Integer id = askId("\nEnter User ID (blank or 0 to cancel): ");
        if (id == null || id == 0) return;

        User target = userDao.findById(id);
        if (target == null) {
            System.out.println("-> User not found.");
            return;
        }
        if (Objects.equals(target.user_id(), admin.user_id())) {
            System.out.println("-> You cannot change your own role.");
            return;
        }

        String role = readValidRole();

        if (role == null) {
            System.out.println("-> Cancelled.");
            return;
        }
        if (userDao.updateUserRole(admin.user_id(), id, role)) {
            System.out.println("-> " + target.username() + " is now " + role + ".");
        } else {
            System.out.println("-> [ERROR] Failed to update role.");
        }
    }

    private String readValidRole() {
        while (true) {
            String c = readString("New role [1] ADMIN | [2] FRONT_DESK | [3] TRAINER | [0] Cancel: ");
            if (c.equals("0")) return null;

            String role = c.equals("1") ? "ADMIN" : c.equals("2") ? "FRONT_DESK" : c.equals("3") ? "TRAINER" : null;
            if (role != null) return role;

            System.out.println(" -> [ERROR] Invalid Role");
        }
    }

    private void handleChangeStatus(User admin) {
        tableDisplay(userDao.getUsers(null), "UPDATE USER STATUS");

        Integer id = askId("\nEnter User ID (blank or 0 to cancel): ");
        if (id == null || id == 0) return;

        User target = userDao.findById(id);
        if (target == null) {
            System.out.println("-> User not found.");
            return;
        }
        if (Objects.equals(target.user_id(), admin.user_id())) {
            System.out.println("-> You cannot change your own status.");
            return;
        }

        String status = readValidStatus();

        if (status == null) {
            System.out.println("-> Cancelled.");
            return;
        }
        if (userDao.updateUserStatus(admin.user_id(), id, status)) {
            System.out.println("-> " + target.username() + " is now " + status + ".");
        } else {
            System.out.println("-> [ERROR] Failed to update status.");
        }
    }

    private String readValidStatus() {
        while (true) {
            String c = readString("New status [1] APPROVED | [2] PENDING | [3] REJECTED | [0] Cancel: ");
            if (c.equals("0")) return null;

            String status = c.equals("1") ? "APPROVED" : c.equals("2") ? "PENDING" : c.equals("3") ? "REJECTED" : null;

            if (status != null) return status;

            System.out.println(" -> [ERROR] Invalid Status. Choose 1, 2, 3, or 0 to cancel.");
        }
    }

    private Integer askId(String prompt) {
        System.out.print(prompt);
        String input = sc.nextLine().trim();
        if (input.isEmpty()) return null;
        try {
            return Integer.parseInt(input);
        } catch (NumberFormatException e) {
            System.out.println("-> Invalid ID.");
            return null;
        }
    }

    private String readString(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = sc.nextLine().trim();
            if (!input.isEmpty()) {
                return input;
            }
            System.out.println("It must not be empty.");
        }
    }

}