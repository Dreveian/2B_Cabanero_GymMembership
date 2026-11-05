package com.scc.ui;

import com.scc.dao.MemberDao;
import com.scc.dao.PaymentDao;
import com.scc.model.User;

import java.util.Scanner;

public class FrontDeskMenu {
    private final MemberMenu memberMenu;
    private final Scanner sc;

    public FrontDeskMenu(MemberDao memberDao, PaymentDao paymentDao, Scanner sc) {
        this.memberMenu = new MemberMenu(memberDao, paymentDao, sc);
        this.sc = sc;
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
            System.out.print("Enter choice: ");

            try {
                choice = Integer.parseInt(sc.nextLine().trim());
            } catch (NumberFormatException e) {
                choice = -1;
            }

            switch (choice) {
                case 1 -> memberMenu.manageMembers(user);
                case 2 -> memberMenu.processPayment(user);
                case 3 -> System.out.println("\nComing soon...\n");
                case 0 -> System.out.println("\nLogging out... Goodbye!");
                default -> System.out.println("\nInvalid choice. Try again.\n");
            }
        } while (choice != 0);
    }
}