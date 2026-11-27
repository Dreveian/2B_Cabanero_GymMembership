package com.scc.ui;

import com.scc.dao.*;
import com.scc.model.User;
import com.scc.util.InputHelper;

public class Authentication {
    private final UserDao userDao;
    private final ActivityLogDao logDao;
    private final AdminMenu adminMenu;
    private final FrontDeskMenu frontDeskMenu;
    private final TrainerMenu trainerMenu;
    private final InputHelper input;

    public Authentication(UserDao userDao, ActivityLogDao logDao, AdminMenu adminMenu,
                          FrontDeskMenu frontDeskMenu, TrainerMenu trainerMenu, InputHelper input) {
        this.userDao = userDao;
        this.logDao = logDao;
        this.adminMenu = adminMenu;
        this.frontDeskMenu = frontDeskMenu;
        this.trainerMenu = trainerMenu;
        this.input = input;
    }

    public void start() {
        boolean running = true;

        while (running) {
            System.out.println("\n==========================");
            System.out.println(" GYM MEMBERSHIP SYSTEM ");
            System.out.println("==========================");
            System.out.println("1. Login");
            System.out.println("2. Register");
            System.out.println("3. Exit");

            switch (input.readChoice()) {
                case 1 -> handleLogin();
                case 2 -> handleRegister();
                case 3 -> {
                    System.out.println("Goodbye!");
                    running = false;
                }
                default -> System.out.println("Invalid option! Please choose 1, 2, or 3.");
            }
        }
    }

    // Admin accounts cannot be self-registered; only an Admin can add them
    private void handleRegister() {
        String fullname = input.readString("Full name: ");
        String username = input.readUsername("Username (4-20 letters/numbers/underscore): ");
        String password = input.readPassword("Password (at least 6 characters): ");
        int role = input.readInt("Select Role [1] FRONT_DESK | [2] TRAINER: ", 1, 2);

        userDao.registerUser(fullname, username, password, role == 1 ? "FRONT_DESK" : "TRAINER");
    }

    // Mandatory log #1: login
    private void handleLogin() {
        String username = input.readString("Enter Username: ");
        String password = input.readSecret("Enter Password: ");

        User user = userDao.login(username, password);

        if (user != null) {
            logDao.logAction(user.user_id(), "LOGIN",
                    String.format("User %s (ID: %d) logged in.", user.username(), user.user_id()));

            System.out.println("\n -> Welcome " + user.fullname() + " | ROLE: " + user.role());
            routeByRole(user);
            logout(user);
        }
    }

    // Mandatory log #1: logout (runs after any role menu returns, so all 3 menus are covered)
    private void logout(User user) {
        logDao.logAction(user.user_id(), "LOGOUT",
                String.format("User %s (ID: %d) logged out.", user.username(), user.user_id()));
    }

    private void routeByRole(User user) {
        switch (user.role()) {
            case "ADMIN" -> adminMenu.display(user);
            case "FRONT_DESK" -> frontDeskMenu.display(user);
            case "TRAINER" -> trainerMenu.display(user);
            default -> System.out.println("Account role not found!");
        }
    }
}