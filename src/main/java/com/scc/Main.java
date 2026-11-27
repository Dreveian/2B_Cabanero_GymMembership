package com.scc;

import com.scc.dao.*;
import com.scc.ui.*;
import com.scc.util.InputHelper;

import java.util.Scanner;

public class Main {
    public static void main(String[] args) {

        DatabaseInitializer.initialize();

        ActivityLogDao logDao = new ActivityLogDao();
        UserDao userDao = new UserDao(logDao);
        MemberDao memberDao = new MemberDao(logDao);
        MembershipPlanDao planDao = new MembershipPlanDao(logDao);
        PaymentDao paymentDao = new PaymentDao(logDao);
        AttendanceDao attendanceDao = new AttendanceDao(logDao);
        ReportDao reportDao = new ReportDao();

        Scanner sc = new Scanner(System.in);
        InputHelper input = new InputHelper(sc);

        MemberMenu memberMenu = new MemberMenu(memberDao, userDao, input);
        PlanMenu planMenu = new PlanMenu(planDao, input);
        PaymentMenu paymentMenu = new PaymentMenu(paymentDao, memberDao, planDao, input);
        AttendanceMenu attendanceMenu = new AttendanceMenu(attendanceDao, memberDao, input);
        ReportMenu reportMenu = new ReportMenu(reportDao);
        AuditLogMenu auditLogMenu = new AuditLogMenu(logDao, input);

        AdminMenu adminMenu = new AdminMenu(userDao, planMenu, memberMenu, paymentMenu,
                attendanceMenu, reportMenu, auditLogMenu, input);
        FrontDeskMenu frontDeskMenu = new FrontDeskMenu(memberMenu, paymentMenu, attendanceMenu, input);
        TrainerMenu trainerMenu = new TrainerMenu(memberDao, attendanceDao, input);

        new Authentication(userDao, logDao, adminMenu, frontDeskMenu, trainerMenu, input).start();

        sc.close();
    }
}