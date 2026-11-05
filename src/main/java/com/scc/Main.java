package com.scc;

import com.scc.dao.*;
import com.scc.ui.Authentication;

import java.util.Scanner;

public class Main {
    public static void main(String[] args) {

        DatabaseInitializer.initialize();

        ActivityLogDao logDao = new ActivityLogDao();
        UserDao userDao = new UserDao(logDao);
        MemberDao memberDao = new MemberDao(logDao);
        PaymentDao paymentDao = new PaymentDao(logDao, memberDao);
        Scanner sc = new Scanner(System.in);

        new Authentication(userDao, logDao, memberDao, paymentDao, sc).start();

        sc.close();
    }
}