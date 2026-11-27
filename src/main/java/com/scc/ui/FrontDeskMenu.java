package com.scc.ui;

import com.scc.model.User;
import com.scc.util.InputHelper;

public class FrontDeskMenu {
    private final MemberMenu memberMenu;
    private final PaymentMenu paymentMenu;
    private final AttendanceMenu attendanceMenu;
    private final InputHelper input;

    public FrontDeskMenu(MemberMenu memberMenu, PaymentMenu paymentMenu,
                         AttendanceMenu attendanceMenu, InputHelper input) {
        this.memberMenu = memberMenu;
        this.paymentMenu = paymentMenu;
        this.attendanceMenu = attendanceMenu;
        this.input = input;
    }

    public void display(User user) {
        int choice;
        do {
            System.out.println("==========================================");
            System.out.println("        GYM MEMBERSHIP SYSTEM");
            System.out.println("        FRONT DESK MENU");
            System.out.println("==========================================");
            System.out.println("[1] Manage Members");
            System.out.println("[2] Payments & Renewals");
            System.out.println("[3] Attendance");
            System.out.println("[0] Logout");
            System.out.println("------------------------------------------");
            choice = input.readChoice();

            switch (choice) {
                case 1 -> memberMenu.manageMembers(user);
                case 2 -> paymentMenu.display(user);
                case 3 -> attendanceMenu.display(user);
                case 0 -> System.out.println("\nLogging out... Goodbye!");
                default -> System.out.println("\nInvalid choice. Try again.\n");
            }
        } while (choice != 0);
    }
}