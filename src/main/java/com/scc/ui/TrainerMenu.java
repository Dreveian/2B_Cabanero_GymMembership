package com.scc.ui;

import com.scc.dao.AttendanceDao;
import com.scc.dao.MemberDao;
import com.scc.model.User;
import com.scc.util.InputHelper;

public class TrainerMenu {
    private final MemberDao memberDao;
    private final AttendanceDao attendanceDao;
    private final InputHelper input;

    public TrainerMenu(MemberDao memberDao, AttendanceDao attendanceDao, InputHelper input) {
        this.memberDao = memberDao;
        this.attendanceDao = attendanceDao;
        this.input = input;
    }

    public void display(User user) {
        int choice;
        do {
            System.out.println("==========================================");
            System.out.println("        GYM MEMBERSHIP SYSTEM");
            System.out.println("        TRAINER MENU");
            System.out.println("==========================================");
            System.out.println("[1] My Assigned Members");
            System.out.println("[2] Attendance of My Members");
            System.out.println("[0] Logout");
            System.out.println("------------------------------------------");
            choice = input.readChoice();

            switch (choice) {
                case 1 -> MemberMenu.showMembers(memberDao.getMembersByTrainer(user.user_id()), "MY ASSIGNED MEMBERS");
                case 2 -> AttendanceMenu.showAttendance(attendanceDao.getByTrainer(user.user_id()));
                case 0 -> System.out.println("\nLogging out... Goodbye!");
                default -> System.out.println("\nInvalid choice. Try again.\n");
            }
        } while (choice != 0);
    }
}