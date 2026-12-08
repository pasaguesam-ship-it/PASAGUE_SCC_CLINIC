package com.scc.clinic.ui;

import com.scc.clinic.dao.ActivityLogDao;
import com.scc.clinic.dao.StudentDao;
import com.scc.clinic.dao.UserDao;
import com.scc.clinic.dao.VisitDao;
import com.scc.clinic.model.Student;
import com.scc.clinic.model.User;
import com.scc.clinic.util.InputHelper;

import java.sql.SQLException;
import java.util.Scanner;

public class StudentMenu {
    private User user;
    private UserDao userDao;
    private StudentDao studentDao;
    private VisitDao visitDao;
    private ActivityLogDao activityLogDao;
    private InputHelper input;

    public StudentMenu(User user, UserDao userDao, StudentDao studentDao, VisitDao visitDao,
                       ActivityLogDao activityLogDao, Scanner scanner) {
        this.user = user;
        this.userDao = userDao;
        this.studentDao = studentDao;
        this.visitDao = visitDao;
        this.activityLogDao = activityLogDao;
        this.input = new InputHelper(scanner);
    }

    public void show() {
        boolean loggedIn = true;

        while (loggedIn) {
            input.printHeader("STUDENT MENU - " + user.fullName());
            System.out.println("  [1] View My Visit History");
            System.out.println("  [2] Update My Contact Info");
            System.out.println("  [3] View My Profile");
            System.out.println("  [0] Logout");

            int choice = input.readNumber("\nEnter choice: ", 0, 3);

            switch (choice) {
                case 1:
                    viewHistory();
                    break;
                case 2:
                    updateContact();
                    break;
                case 3:
                    viewProfile();
                    break;
                case 0:
                    loggedIn = false;
                    break;
            }
        }
    }

    private void viewHistory() {
        input.printHeader("MY VISIT HISTORY");
        try {
            Student student = getMyRecord();
            if (student != null) {
                new VisitHistoryView(visitDao).printHistory(student);
            }
        } catch (SQLException e) {
            System.out.println("Error: " + e.getMessage());
        }
        input.pause();
    }

    private void updateContact() {
        input.printHeader("UPDATE MY CONTACT INFO");
        try {
            Student student = getMyRecord();
            if (student == null) {
                input.pause();
                return;
            }

            System.out.println("  Current contact no.          : " + student.contactNo());
            System.out.println("  Current emergency contact no.: " + student.emergencyContact());
            System.out.println();

            String contactNo = input.readPhone("New contact no. (09XXXXXXXXX): ");
            String emergencyContact = input.readPhone("New emergency contact no. (09XXXXXXXXX): ");

            if (studentDao.updateContact(student.id(), contactNo, emergencyContact)) {
                activityLogDao.logAction(user.id(), "CONTACT_UPDATED",
                        "Student #" + student.id() + " updated contact info");
                System.out.println("\nSuccess! Your contact info was updated.");
            } else {
                System.out.println("\nUpdate failed. Please try again.");
            }
        } catch (SQLException e) {
            System.out.println("Error: " + e.getMessage());
        }
        input.pause();
    }

    private Student getMyRecord() throws SQLException {
        Student student = studentDao.findByAccountId(user.id());
        if (student != null) {
            return student;
        }

        System.out.println("  Your account is not linked to a student record yet.");
        if (!input.readYesNo("  Link it now? (Y/N): ")) {
            return null;
        }

        String studentNo = input.readText("\nStudent No. (e.g. 2024-00123): ");
        String lastName = input.readText("Last name: ");

        Student found = studentDao.findByStudentNo(studentNo);
        if (found == null || !found.lastName().equalsIgnoreCase(lastName)) {
            System.out.println("\nNo matching student record was found.");
            System.out.println("Please visit the clinic so the nurse can add your record.");
            return null;
        }
        if (studentDao.isLinkedToAccount(found.id())) {
            System.out.println("\nThis student record is already linked to another account.");
            return null;
        }

        if (studentDao.linkAccount(user.id(), found.id())) {
            activityLogDao.logAction(user.id(), "STUDENT_LINKED",
                    "Account " + user.id() + " linked to Student #" + found.id());
            System.out.println("\nSuccess! Your account is now linked to " + found.fullName() + ".\n");
            return found;
        }
        System.out.println("\nLinking failed. Please try again.");
        return null;
    }

    private void viewProfile() {
        try {
            User current = userDao.findByUsername(user.username());
            input.printProfile(current);

            Student student = studentDao.findByAccountId(user.id());
            if (student != null) {
                System.out.println("  Student No.: " + student.studentNo());
                System.out.println("  Course     : " + student.course() + " - Year " + student.yearLevel());
                System.out.println("  Contact no.: " + student.contactNo());
                System.out.println("  Emergency  : " + student.emergencyContact());
            }
        } catch (SQLException e) {
            System.out.println("Error: " + e.getMessage());
        }
        input.pause();
    }
}
