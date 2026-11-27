package com.scc.ui;

import com.scc.dao.MemberDao;
import com.scc.dao.UserDao;
import com.scc.model.Member;
import com.scc.model.User;
import com.scc.util.InputHelper;
import com.scc.util.TablePrinter;

import java.util.List;

/** Member screens, shared by Admin and Front Desk. No SQL here. */
public class MemberMenu {
    private final MemberDao memberDao;
    private final UserDao userDao;
    private final InputHelper input;

    public MemberMenu(MemberDao memberDao, UserDao userDao, InputHelper input) {
        this.memberDao = memberDao;
        this.userDao = userDao;
        this.input = input;
    }

    public void manageMembers(User actor) {
        boolean admin = "ADMIN".equals(actor.role());
        int choice;
        do {
            memberDao.expireOverdue(actor.user_id());

            System.out.println("\n==========================================");
            System.out.println("        MANAGE MEMBERS");
            System.out.println("==========================================");
            System.out.println("[1] View Members");
            System.out.println("[2] Add Member");
            System.out.println("[3] Update Member Info");
            System.out.println("[4] Update Member Status");
            System.out.println("[5] Delete Member");
            if (admin) System.out.println("[6] Assign Trainer");
            System.out.println("[0] Back");
            System.out.println("------------------------------------------");
            choice = input.readChoice();

            switch (choice) {
                case 1 -> showMembers(memberDao.getMembers(null), "ALL MEMBERS");
                case 2 -> addMember(actor);
                case 3 -> updateMemberInfo(actor);
                case 4 -> updateMemberStatus(actor);
                case 5 -> deleteMember(actor);
                case 6 -> {
                    if (admin) assignTrainer(actor);
                    else System.out.println("\nInvalid choice. Try again.");
                }
                case 0 -> System.out.println();
                default -> System.out.println("\nInvalid choice. Try again.");
            }
        } while (choice != 0);
    }

    static void showMembers(List<Member> members, String title) {
        TablePrinter.print(title,
                new String[]{"ID", "FULL NAME", "CONTACT", "STATUS", "DATE CREATED"},
                members.stream().map(m -> new Object[]{m.memberId(), m.fullname(), m.contact(),
                        m.status(), m.createdAt()}).toList());
    }

    private void addMember(User actor) {
        String fullname = input.readString("Member full name: ");
        String contact = input.readContact("Contact number (09XXXXXXXXX): ");
        if (memberDao.addMember(actor.user_id(), fullname, contact)) {
            System.out.println("-> Member added.");
        } else {
            System.out.println("-> [ERROR] Failed to add member.");
        }
    }

    private Member selectMember(String title) {
        List<Member> members = memberDao.getMembers(null);
        showMembers(members, title);
        if (members.isEmpty()) return null;

        Integer id = input.readId("\nEnter Member ID (blank or 0 to cancel): ");
        if (id == null) return null;

        Member member = memberDao.findById(id);
        if (member == null) System.out.println("-> Member not found.");
        return member;
    }

    private void updateMemberInfo(User actor) {
        Member target = selectMember("UPDATE MEMBER INFO");
        if (target == null) return;

        String fullname = input.readOptional("Full name", target.fullname());
        String contact = input.readOptional("Contact number", target.contact());
        while (!contact.equals(target.contact()) && !input.isContact(contact)) {
            System.out.println("-> Invalid contact. Use 11 digits starting with 09.");
            contact = input.readOptional("Contact number", target.contact());
        }

        if (memberDao.updateInfo(actor.user_id(), target.memberId(), fullname, contact)) {
            System.out.println("-> Member updated.");
        } else {
            System.out.println("-> [ERROR] Failed to update member.");
        }
    }

    private void updateMemberStatus(User actor) {
        Member target = selectMember("UPDATE MEMBER STATUS");
        if (target == null) return;

        int c = input.readInt("New status [1] ACTIVE | [2] EXPIRED | [3] CANCELLED | [0] Cancel: ", 0, 3);
        if (c == 0) {
            System.out.println("-> Cancelled.");
            return;
        }
        String status = c == 1 ? "ACTIVE" : c == 2 ? "EXPIRED" : "CANCELLED";
        if (status.equals(target.status())) {
            System.out.println("-> Member is already " + status + ".");
            return;
        }
        if (memberDao.updateStatus(actor.user_id(), target.memberId(), status)) {
            System.out.println("-> " + target.fullname() + " is now " + status + ".");
        } else {
            System.out.println("-> [ERROR] Failed to update status.");
        }
    }

    private void deleteMember(User actor) {
        Member target = selectMember("DELETE MEMBER");
        if (target == null || !input.confirm("Delete " + target.fullname() + "?")) return;

        if (memberDao.deleteMember(actor.user_id(), target.memberId())) {
            System.out.println("-> Member deleted.");
        } else {
            System.out.println("-> Cannot delete a member with payment records. Set status to CANCELLED instead.");
        }
    }

    private void assignTrainer(User actor) {
        Member target = selectMember("ASSIGN TRAINER");
        if (target == null) return;

        List<User> trainers = userDao.getUsers("APPROVED").stream()
                .filter(u -> "TRAINER".equals(u.role())).toList();
        TablePrinter.print("TRAINERS", new String[]{"ID", "FULL NAME"},
                trainers.stream().map(u -> new Object[]{u.user_id(), u.fullname()}).toList());
        if (trainers.isEmpty()) return;

        Integer id = input.readId("\nEnter Trainer ID (blank or 0 to cancel): ");
        if (id == null) return;
        if (trainers.stream().noneMatch(u -> u.user_id() == id)) {
            System.out.println("-> Trainer not found.");
            return;
        }
        if (memberDao.assignTrainer(actor.user_id(), target.memberId(), id)) {
            System.out.println("-> Trainer assigned.");
        } else {
            System.out.println("-> [ERROR] Failed to assign trainer.");
        }
    }
}