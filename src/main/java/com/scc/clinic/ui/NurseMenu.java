package com.scc.clinic.ui;

import com.scc.clinic.dao.ActivityLogDao;
import com.scc.clinic.dao.MedicineDao;
import com.scc.clinic.dao.StudentDao;
import com.scc.clinic.dao.UserDao;
import com.scc.clinic.dao.VisitDao;
import com.scc.clinic.model.User;
import com.scc.clinic.util.InputHelper;

import java.sql.SQLException;
import java.util.Scanner;

public class NurseMenu {
    private User user;
    private UserDao userDao;
    private ActivityLogDao activityLogDao;
    private MedicineDao medicineDao;
    private StudentDao studentDao;
    private VisitDao visitDao;
    private Scanner scanner;
    private InputHelper input;

    public NurseMenu(User user, UserDao userDao, ActivityLogDao activityLogDao, MedicineDao medicineDao,
                     StudentDao studentDao, VisitDao visitDao, Scanner scanner) {
        this.user = user;
        this.userDao = userDao;
        this.activityLogDao = activityLogDao;
        this.medicineDao = medicineDao;
        this.studentDao = studentDao;
        this.visitDao = visitDao;
        this.scanner = scanner;
        this.input = new InputHelper(scanner);
    }

    public void show() {
        boolean loggedIn = true;
        VisitMenu visitMenu = new VisitMenu(user, studentDao, visitDao, medicineDao, activityLogDao, scanner);

        while (loggedIn) {
            input.printHeader("NURSE MENU - " + user.fullName());
            System.out.println("  [1] Record Clinic Visit");
            System.out.println("  [2] Search Student Visit History");
            System.out.println("  [3] Manage Medicine Stock");
            System.out.println("  [4] View Reports");
            System.out.println("  [5] View My Profile");
            System.out.println("  [0] Logout");

            int choice = input.readNumber("\nEnter choice: ", 0, 5);

            switch (choice) {
                case 1:
                    visitMenu.recordVisit();
                    break;
                case 2:
                    visitMenu.searchHistory();
                    break;
                case 3:
                    new MedicineMenu(user, medicineDao, activityLogDao, scanner).show();
                    break;
                case 4:
                    new ReportView(visitDao, medicineDao, scanner).show();
                    break;
                case 5:
                    viewProfile();
                    break;
                case 0:
                    loggedIn = false;
                    break;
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
