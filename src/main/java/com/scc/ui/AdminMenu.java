package com.scc.ui;

import com.scc.dao.UserDao;
import com.scc.model.User;
import com.scc.util.InputHelper;
import com.scc.util.TablePrinter;

import java.util.List;
import java.util.Objects;

public class AdminMenu {
    private final UserDao userDao;
    private final PlanMenu planMenu;
    private final MemberMenu memberMenu;
    private final PaymentMenu paymentMenu;
    private final AttendanceMenu attendanceMenu;
    private final ReportMenu reportMenu;
    private final AuditLogMenu auditLogMenu;
    private final InputHelper input;

    public AdminMenu(UserDao userDao, PlanMenu planMenu, MemberMenu memberMenu, PaymentMenu paymentMenu,
                     AttendanceMenu attendanceMenu, ReportMenu reportMenu, AuditLogMenu auditLogMenu,
                     InputHelper input) {
        this.userDao = userDao;
        this.planMenu = planMenu;
        this.memberMenu = memberMenu;
        this.paymentMenu = paymentMenu;
        this.attendanceMenu = attendanceMenu;
        this.reportMenu = reportMenu;
        this.auditLogMenu = auditLogMenu;
        this.input = input;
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
            choice = input.readChoice();

            switch (choice) {
                case 1:
                    manageUsers(admin);
                    break;
                case 2:
                    planMenu.display(admin);
                    break;
                case 3:
                    memberMenu.manageMembers(admin);
                    break;
                case 4:
                    paymentMenu.display(admin);
                    break;
                case 5:
                    attendanceMenu.display(admin);
                    break;
                case 6:
                    reportMenu.display();
                    break;
                case 7:
                    auditLogMenu.display();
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
            choice = input.readChoice();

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

        String fullname = input.readString("Full name: ");
        String username = input.readUsername("Username (4-20 letters/numbers/underscore): ");
        String password = input.readPassword("Password (at least 6 characters): ");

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
        TablePrinter.print(title,
                new String[]{"ID", "USERNAME", "FULL NAME", "ROLE", "STATUS", "DATE CREATED"},
                users.stream().map(u -> new Object[]{u.user_id(), u.username(), u.fullname(),
                        u.role(), u.status(), u.created_at()}).toList());
    }

    private void filterStatus() {
        tableDisplay(userDao.getUsers(null), "ALL USERS");
        while (true) {
            String filter = input.readString("Filter ([1] APPROVED | [2] PENDING | [3] REJECTED | [0] Back): ");

            if (filter.equals("0")) {
                return;
            }

            String status = filter.equals("1") ? "APPROVED" : filter.equals("2") ? "PENDING" : filter.equals("3") ? "REJECTED" : null;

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

        Integer id = input.readId("\nEnter User ID to review (blank to cancel): ");
        if (id == null) return;

        User target = userDao.findById(id);
        if (target == null || !"PENDING".equals(target.status())) {
            System.out.println("-> That user is not in the pending list.");
            return;
        }

        int c = input.readInt("[1] Approve | [2] Reject | [0] Cancel: ", 0, 2);

        switch (c) {
            case 1:
                if (userDao.approveUser(admin.user_id(), id)) {
                    System.out.println("-> " + target.username() + " approved.");
                } else {
                    System.out.println("-> [ERROR] Failed to approve.");
                }
                break;
            case 2:
                if (userDao.rejectUser(admin.user_id(), id)) {
                    System.out.println("-> " + target.username() + " rejected.");
                } else {
                    System.out.println("-> [ERROR] Failed to reject.");
                }
                break;
            default:
                System.out.println("-> Cancelled.");
        }
    }

    private void handleChangeRole(User admin) {
        tableDisplay(userDao.getUsers(null), "UPDATE USER ROLE");

        Integer id = input.readId("\nEnter User ID (blank or 0 to cancel): ");
        if (id == null) return;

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
            String c = input.readString("New role [1] ADMIN | [2] FRONT_DESK | [3] TRAINER | [0] Cancel: ");
            if (c.equals("0")) return null;

            String role = c.equals("1") ? "ADMIN" : c.equals("2") ? "FRONT_DESK" : c.equals("3") ? "TRAINER" : null;
            if (role != null) return role;

            System.out.println(" -> [ERROR] Invalid Role");
        }
    }

    private void handleChangeStatus(User admin) {
        tableDisplay(userDao.getUsers(null), "UPDATE USER STATUS");

        Integer id = input.readId("\nEnter User ID (blank or 0 to cancel): ");
        if (id == null) return;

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
            String c = input.readString("New status [1] APPROVED | [2] PENDING | [3] REJECTED | [0] Cancel: ");
            if (c.equals("0")) return null;

            String status = c.equals("1") ? "APPROVED" : c.equals("2") ? "PENDING" : c.equals("3") ? "REJECTED" : null;

            if (status != null) return status;

            System.out.println(" -> [ERROR] Invalid Status. Choose 1, 2, 3, or 0 to cancel.");
        }
    }
}