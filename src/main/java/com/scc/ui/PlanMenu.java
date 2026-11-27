package com.scc.ui;

import com.scc.dao.MembershipPlanDao;
import com.scc.model.MembershipPlan;
import com.scc.model.User;
import com.scc.util.InputHelper;
import com.scc.util.TablePrinter;

import java.util.List;

public class PlanMenu {
    private final MembershipPlanDao planDao;
    private final InputHelper input;

    public PlanMenu(MembershipPlanDao planDao, InputHelper input) {
        this.planDao = planDao;
        this.input = input;
    }

    public void display(User actor) {
        int choice;
        do {
            System.out.println("\n==========================================");
            System.out.println("        MEMBERSHIP PLANS");
            System.out.println("==========================================");
            System.out.println("[1] View Plans");
            System.out.println("[2] Add Plan");
            System.out.println("[3] Update Plan / Status");
            System.out.println("[0] Back");
            System.out.println("------------------------------------------");
            choice = input.readChoice();

            switch (choice) {
                case 1 -> showPlans(planDao.getPlans(false));
                case 2 -> addPlan(actor);
                case 3 -> updatePlan(actor);
                case 0 -> System.out.println();
                default -> System.out.println("\nInvalid choice. Try again.");
            }
        } while (choice != 0);
    }

    static void showPlans(List<MembershipPlan> plans) {
        TablePrinter.print("MEMBERSHIP PLANS",
                new String[]{"ID", "PLAN NAME", "PRICE (PHP)", "DAYS", "STATUS"},
                plans.stream().map(p -> new Object[]{p.planId(), p.planName(),
                        String.format("%.2f", p.price()), p.durationDays(), p.status()}).toList());
    }

    private void addPlan(User actor) {
        String name = input.readString("Plan name: ");
        double price = input.readAmount("Price (PHP): ");
        int days = input.readInt("Duration in days (1-730): ", 1, 730);
        if (planDao.addPlan(actor.user_id(), name, price, days)) {
            System.out.println("-> Plan added.");
        }
    }

    private void updatePlan(User actor) {
        showPlans(planDao.getPlans(false));
        Integer id = input.readId("\nEnter Plan ID (blank or 0 to cancel): ");
        if (id == null) return;

        MembershipPlan plan = planDao.findById(id);
        if (plan == null) {
            System.out.println("-> Plan not found.");
            return;
        }

        double price = input.readAmount("New price (PHP): ");
        int days = input.readInt("New duration in days (1-730): ", 1, 730);
        String status = input.readInt("Status [1] ACTIVE | [2] INACTIVE: ", 1, 2) == 1 ? "ACTIVE" : "INACTIVE";

        if (planDao.updatePlan(actor.user_id(), id, price, days, status)) {
            System.out.println("-> Plan updated.");
        } else {
            System.out.println("-> [ERROR] Failed to update plan.");
        }
    }
}