package com.scc.ui;

import com.scc.dao.MemberDao;
import com.scc.dao.PaymentDao;
import com.scc.model.Member;
import com.scc.model.User;

import java.util.List;
import java.util.Scanner;

/** Members + Payments screens, shared by Admin and Front Desk. No SQL here. */
public class MemberMenu {
    private final MemberDao memberDao;
    private final PaymentDao paymentDao;
    private final Scanner sc;

    public MemberMenu(MemberDao memberDao, PaymentDao paymentDao, Scanner sc) {
        this.memberDao = memberDao;
        this.paymentDao = paymentDao;
        this.sc = sc;
    }

    public void manageMembers(User actor) {
        int choice;
        do {
            System.out.println("\n==========================================");
            System.out.println("        MANAGE MEMBERS");
            System.out.println("==========================================");
            System.out.println("[1] View Members");
            System.out.println("[2] Add Member");
            System.out.println("[3] Update Member Status");
            System.out.println("[0] Back");
            System.out.println("------------------------------------------");
            System.out.print("Enter choice: ");

            try {
                choice = Integer.parseInt(sc.nextLine().trim());
            } catch (NumberFormatException e) {
                choice = -1;
            }

            switch (choice) {
                case 1 -> tableDisplay(memberDao.getMembers(null), "ALL MEMBERS");
                case 2 -> addMember(actor);
                case 3 -> updateMemberStatus(actor);
                case 0 -> System.out.println();
                default -> System.out.println("\nInvalid choice. Try again.");
            }
        } while (choice != 0);
    }

    private void tableDisplay(List<Member> members, String title) {
        System.out.println("\n============================ " + title + " ============================");
        if (members.isEmpty()) {
            System.out.println("\nNo members found.");
            return;
        }
        String line = "+------+--------------------+--------------------+-----------+---------------------+";
        System.out.println(line);
        System.out.printf("| %-4s | %-18s | %-18s | %-9s | %-19s |\n", "ID", "FULL NAME", "CONTACT", "STATUS", "DATE CREATED");
        System.out.println(line);
        for (Member m : members) {
            System.out.printf("| %-4s | %-18s | %-18s | %-9s | %-19s |\n",
                    m.memberId(), m.fullname(), m.contact(), m.status(), m.createdAt());
        }
        System.out.println(line);
    }

    private void addMember(User actor) {
        String fullname = readString("Member full name: ");
        String contact = readString("Contact number: ");
        if (memberDao.addMember(actor.user_id(), fullname, contact)) {
            System.out.println("-> Member added.");
        } else {
            System.out.println("-> [ERROR] Failed to add member.");
        }
    }

    private void updateMemberStatus(User actor) {
        List<Member> members = memberDao.getMembers(null);
        tableDisplay(members, "UPDATE MEMBER STATUS");
        if (members.isEmpty()) return;

        Integer id = askId("\nEnter Member ID (blank or 0 to cancel): ");
        if (id == null || id == 0) return;

        Member target = memberDao.findById(id);
        if (target == null) {
            System.out.println("-> Member not found.");
            return;
        }

        String status = readValidStatus();
        if (status == null) {
            System.out.println("-> Cancelled.");
            return;
        }
        if (status.equals(target.status())) {
            System.out.println("-> Member is already " + status + ".");
            return;
        }
        if (memberDao.updateStatus(actor.user_id(), id, status)) {
            System.out.println("-> " + target.fullname() + " is now " + status + ".");
        } else {
            System.out.println("-> [ERROR] Failed to update status.");
        }
    }

    private String readValidStatus() {
        while (true) {
            String c = readString("New status [1] ACTIVE | [2] EXPIRED | [3] CANCELLED | [0] Cancel: ");
            if (c.equals("0")) return null;

            String status = c.equals("1") ? "ACTIVE" : c.equals("2") ? "EXPIRED" : c.equals("3") ? "CANCELLED" : null;
            if (status != null) return status;

            System.out.println(" -> [ERROR] Invalid Status. Choose 1, 2, 3, or 0 to cancel.");
        }
    }

    public void processPayment(User actor) {
        List<Member> members = memberDao.getMembers(null);
        tableDisplay(members, "PAYMENTS & RENEWALS");
        if (members.isEmpty()) return;

        Integer id = askId("\nEnter Member ID (blank or 0 to cancel): ");
        if (id == null || id == 0) return;

        Member target = memberDao.findById(id);
        if (target == null) {
            System.out.println("-> Member not found.");
            return;
        }

        Double amount = askAmount("Amount (PHP, blank to cancel): ");
        if (amount == null) return;

        if (paymentDao.processPayment(actor.user_id(), id, amount)) {
            System.out.printf("-> Payment of P%.2f recorded for %s.%n", amount, target.fullname());
        } else {
            System.out.println("-> [ERROR] Failed to process payment.");
        }
    }

    private Double askAmount(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = sc.nextLine().trim();
            if (input.isEmpty()) return null;
            try {
                double amount = Double.parseDouble(input);
                if (amount > 0) return amount;
                System.out.println("-> Amount must be greater than 0.");
            } catch (NumberFormatException e) {
                System.out.println("-> Invalid amount.");
            }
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
            if (!input.isEmpty()) return input;
            System.out.println("It must not be empty.");
        }
    }
}