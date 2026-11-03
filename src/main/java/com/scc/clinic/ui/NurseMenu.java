package com.scc.clinic.ui;

import com.scc.clinic.dao.ActivityLogDao;
import com.scc.clinic.dao.MedicineDao;
import com.scc.clinic.dao.UserDao;
import com.scc.clinic.model.User;

import java.sql.SQLException;
import java.util.Scanner;

public class NurseMenu {
    private User user;
    private UserDao userDao;
    private ActivityLogDao activityLogDao;
    private MedicineDao medicineDao;
    private Scanner scanner;
    private InputHelper input;

    public NurseMenu(User user, UserDao userDao, ActivityLogDao activityLogDao, MedicineDao medicineDao, Scanner scanner) {
        this.user = user;
        this.userDao = userDao;
        this.activityLogDao = activityLogDao;
        this.medicineDao = medicineDao;
        this.scanner = scanner;
        this.input = new InputHelper(scanner);
    }

    public void show() {
        boolean loggedIn = true;

        while (loggedIn) {
            input.printHeader("NURSE MENU - " + user.fullName());
            System.out.println("  [1] Record Clinic Visit");
            System.out.println("  [2] Search Student Visit History");
            System.out.println("  [3] Manage Medicine Stock");
            System.out.println("  [4] View Reports");
            System.out.println("  [5] View My Profile");
            System.out.println("  [0] Logout");

            int choice = input.readNumber("\nEnter choice: ", 0, 5);

            if (choice == 0) {
                loggedIn = false;
            } else if (choice == 3) {
                new MedicineMenu(user, medicineDao, activityLogDao, scanner).show();
            } else if (choice == 5) {
                viewProfile();
            } else {
                System.out.println("\nThis feature is not available yet.");
                input.pause();
            }
        }
    }

    private void viewProfile() {
        try {
            User current = userDao.findByUsername(user.username());
            input.printProfile(current);
        } catch (SQLException e) {
            System.out.println("Error: " + e.getMessage());
        }
        input.pause();
    }
}
