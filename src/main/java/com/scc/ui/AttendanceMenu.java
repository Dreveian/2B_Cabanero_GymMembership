package com.scc.ui;

import com.scc.dao.AttendanceDao;
import com.scc.dao.MemberDao;
import com.scc.model.Attendance;
import com.scc.model.Member;
import com.scc.model.User;
import com.scc.util.InputHelper;
import com.scc.util.TablePrinter;

import java.util.List;

public class AttendanceMenu {
    private final AttendanceDao attendanceDao;
    private final MemberDao memberDao;
    private final InputHelper input;

    public AttendanceMenu(AttendanceDao attendanceDao, MemberDao memberDao, InputHelper input) {
        this.attendanceDao = attendanceDao;
        this.memberDao = memberDao;
        this.input = input;
    }

    public void display(User actor) {
        int choice;
        do {
            System.out.println("\n==========================================");
            System.out.println("        ATTENDANCE");
            System.out.println("==========================================");
            System.out.println("[1] Check In");
            System.out.println("[2] Check Out");
            System.out.println("[3] View Attendance");
            System.out.println("[0] Back");
            System.out.println("------------------------------------------");
            choice = input.readChoice();

            switch (choice) {
                case 1 -> record(actor, true);
                case 2 -> record(actor, false);
                case 3 -> showAttendance(attendanceDao.getAll());
                case 0 -> System.out.println();
                default -> System.out.println("\nInvalid choice. Try again.");
            }
        } while (choice != 0);
    }

    private void record(User actor, boolean checkIn) {
        memberDao.expireOverdue(actor.user_id());
        MemberMenu.showMembers(memberDao.getMembers(null), checkIn ? "CHECK IN" : "CHECK OUT");

        Integer id = input.readId("\nEnter Member ID (blank or 0 to cancel): ");
        if (id == null) return;
        Member member = memberDao.findById(id);
        if (member == null) {
            System.out.println("-> Member not found.");
            return;
        }

        if (!checkIn) {
            System.out.println(attendanceDao.checkOut(actor.user_id(), member)
                    ? "-> Checked out." : "-> Member is not checked in.");
        } else if (!"ACTIVE".equals(member.status())) {
            System.out.println("-> Check-in denied. Membership is " + member.status() + ".");
        } else if (!attendanceDao.hasValidSubscription(member.memberId())) {
            System.out.println("-> Check-in denied. No paid subscription for today.");
        } else {
            System.out.println(attendanceDao.checkIn(actor.user_id(), member)
                    ? "-> Checked in." : "-> Member is already checked in.");
        }
    }

    static void showAttendance(List<Attendance> records) {
        TablePrinter.print("ATTENDANCE",
                new String[]{"ID", "MEMBER ID", "FULL NAME", "CHECK IN", "CHECK OUT"},
                records.stream().map(a -> new Object[]{a.attendanceId(), a.memberId(), a.memberName(),
                        a.checkIn(), a.checkOut()}).toList());
    }
}