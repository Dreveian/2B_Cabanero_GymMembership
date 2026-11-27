package com.scc.ui;

import com.scc.dao.MemberDao;
import com.scc.dao.MembershipPlanDao;
import com.scc.dao.PaymentDao;
import com.scc.model.Member;
import com.scc.model.MembershipPlan;
import com.scc.model.User;
import com.scc.util.InputHelper;
import com.scc.util.TablePrinter;

import java.util.List;

public class PaymentMenu {
    private final PaymentDao paymentDao;
    private final MemberDao memberDao;
    private final MembershipPlanDao planDao;
    private final InputHelper input;

    public PaymentMenu(PaymentDao paymentDao, MemberDao memberDao,
                       MembershipPlanDao planDao, InputHelper input) {
        this.paymentDao = paymentDao;
        this.memberDao = memberDao;
        this.planDao = planDao;
        this.input = input;
    }

    public void display(User actor) {
        int choice;
        do {
            System.out.println("\n==========================================");
            System.out.println("        PAYMENTS & RENEWALS");
            System.out.println("==========================================");
            System.out.println("[1] New Payment / Renewal");
            System.out.println("[2] Payment History");
            System.out.println("[0] Back");
            System.out.println("------------------------------------------");
            choice = input.readChoice();

            switch (choice) {
                case 1 -> newPayment(actor);
                case 2 -> showHistory();
                case 0 -> System.out.println();
                default -> System.out.println("\nInvalid choice. Try again.");
            }
        } while (choice != 0);
    }

    private void newPayment(User actor) {
        List<Member> members = memberDao.getMembers(null);
        MemberMenu.showMembers(members, "SELECT MEMBER");
        if (members.isEmpty()) return;

        Integer memberId = input.readId("\nEnter Member ID (blank or 0 to cancel): ");
        if (memberId == null) return;
        Member member = memberDao.findById(memberId);
        if (member == null) {
            System.out.println("-> Member not found.");
            return;
        }
        if ("CANCELLED".equals(member.status())) {
            System.out.println("-> Member is CANCELLED. Update the status first.");
            return;
        }

        List<MembershipPlan> plans = planDao.getPlans(true);
        PlanMenu.showPlans(plans);
        if (plans.isEmpty()) {
            System.out.println("-> Ask the Admin to add a membership plan first.");
            return;
        }
        Integer planId = input.readId("\nEnter Plan ID (blank or 0 to cancel): ");
        if (planId == null) return;
        MembershipPlan plan = plans.stream().filter(p -> p.planId() == planId).findFirst().orElse(null);
        if (plan == null) {
            System.out.println("-> Plan not found.");
            return;
        }

        int quantity = input.readInt("Quantity (1-12): ", 1, 12);
        double total = PaymentDao.computeTotal(plan, quantity);
        System.out.printf("TOTAL: P%.2f%n", total);

        double cash = input.readAmount("Cash received (PHP): ");
        while (cash < total) {
            System.out.printf("-> Insufficient cash. Total is P%.2f.%n", total);
            if (!input.confirm("Enter cash again?")) return;
            cash = input.readAmount("Cash received (PHP): ");
        }
        if (!input.confirm("Confirm payment?")) {
            System.out.println("-> Cancelled.");
            return;
        }

        String period = paymentDao.processPayment(actor.user_id(), member, plan, quantity);
        if (period == null) {
            System.out.println("-> [ERROR] Failed to process payment.");
            return;
        }
        System.out.println("\n----------------- RECEIPT -----------------");
        System.out.printf("Member : %s%n", member.fullname());
        System.out.printf("Plan   : %s x%d%n", plan.planName(), quantity);
        System.out.printf("Total  : P%.2f%n", total);
        System.out.printf("Cash   : P%.2f%n", cash);
        System.out.printf("Change : P%.2f%n", cash - total);
        System.out.printf("Valid  : %s%n", period);
        System.out.println("-------------------------------------------");
    }

    private void showHistory() {
        TablePrinter.print("PAYMENT HISTORY",
                new String[]{"ID", "MEMBER", "PLAN", "AMOUNT", "START", "END", "PAID ON", "BY"},
                paymentDao.getPayments().stream().map(p -> new Object[]{p.paymentId(), p.memberName(),
                        p.planName(), String.format("%.2f", p.amount()), p.startDate(), p.endDate(),
                        p.paymentDate(), p.processedBy()}).toList());
    }
}