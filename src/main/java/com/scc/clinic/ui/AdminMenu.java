package com.scc.clinic.ui;

import com.scc.clinic.dao.ActivityLogDao;
import com.scc.clinic.dao.MedicineDao;
import com.scc.clinic.dao.UserDao;
import com.scc.clinic.dao.VisitDao;
import com.scc.clinic.model.ActivityLog;
import com.scc.clinic.model.User;
import com.scc.clinic.util.InputHelper;

import java.sql.SQLException;
import java.util.List;
import java.util.Scanner;

public class AdminMenu {
    private User user;
    private UserDao userDao;
    private ActivityLogDao activityLogDao;
    private MedicineDao medicineDao;
    private VisitDao visitDao;
    private Scanner scanner;
    private InputHelper input;

    public AdminMenu(User user, UserDao userDao, ActivityLogDao activityLogDao, MedicineDao medicineDao,
                     VisitDao visitDao, Scanner scanner) {
        this.user = user;
        this.userDao = userDao;
        this.activityLogDao = activityLogDao;
        this.medicineDao = medicineDao;
        this.visitDao = visitDao;
        this.scanner = scanner;
        this.input = new InputHelper(scanner);
    }

    public void show() {
        boolean loggedIn = true;

        while (loggedIn) {
            input.printHeader("ADMIN MENU - " + user.fullName());
            System.out.println("  [1] View All System Users");
            System.out.println("  [2] View Pending Registrations");
            System.out.println("  [3] Approve User Account");
            System.out.println("  [4] Update User Role and Status");
            System.out.println("  [5] Manage Medicines");
            System.out.println("  [6] View Reports");
            System.out.println("  [7] View System Audit Logs");
            System.out.println("  [8] View My Profile");
            System.out.println("  [0] Logout");

            int choice = input.readNumber("\nEnter choice: ", 0, 8);

            switch (choice) {
                case 1:
                    viewAllUsers();
                    break;
                case 2:
                    viewPendingUsers();
                    break;
                case 3:
                    approveUser();
                    break;
                case 4:
                    updateUser();
                    break;
                case 5:
                    new MedicineMenu(user, medicineDao, activityLogDao, scanner).show();
                    break;
                case 6:
                    new ReportView(visitDao, medicineDao, scanner).show();
                    break;
                case 7:
                    auditLogs();
                    break;
                case 8:
                    viewProfile();
                    break;
                case 0:
                    loggedIn = false;
                    break;
            }
        }
    }

    private void viewAllUsers() {
        input.printHeader("ALL SYSTEM USERS");
        try {
            List<User> users = userDao.getAllUsers();
            printUserTable(users);
        } catch (SQLException e) {
            System.out.println("Error: " + e.getMessage());
        }
        input.pause();
    }

    private void viewPendingUsers() {
        input.printHeader("PENDING REGISTRATIONS");
        try {
            List<User> pending = userDao.getPendingUsers();
            if (pending.isEmpty()) {
                System.out.println("  No pending accounts.");
            } else {
                printUserTable(pending);
            }
        } catch (SQLException e) {
            System.out.println("Error: " + e.getMessage());
        }
        input.pause();
    }

    private void approveUser() {
        input.printHeader("APPROVE USER ACCOUNT");
        try {
            List<User> pending = userDao.getPendingUsers();
            if (pending.isEmpty()) {
                System.out.println("  No pending accounts to approve.");
                input.pause();
                return;
            }

            printUserTable(pending);

            System.out.println();
            int userId = readIntInput("Enter User ID to approve (0 to cancel): ");
            if (userId == 0) {
                System.out.println("\nApproval cancelled.");
                input.pause();
                return;
            }

            User target = null;
            for (User u : pending) {
                if (u.id() == userId) {
                    target = u;
                }
            }

            if (target == null) {
                System.out.println("\nUser ID " + userId + " is not in the pending list.");
            } else if (userDao.approveUser(userId)) {
                activityLogDao.logAction(user.id(), "USER_APPROVED",
                        "Admin " + user.id() + " approved User " + userId);
                System.out.println("\nSuccess! " + target.username() + " (ID " + userId + ") is now APPROVED.");
            } else {
                System.out.println("\nApproval failed. Please try again.");
            }
        } catch (SQLException e) {
            System.out.println("Error: " + e.getMessage());
        }
        input.pause();
    }

    private void updateUser() {
        input.printHeader("UPDATE USER ROLE AND STATUS");
        try {
            List<User> users = userDao.getAllUsers();
            printUserTable(users);

            System.out.println();
            int userId = readIntInput("Enter User ID to update (0 to cancel): ");
            if (userId == 0) {
                System.out.println("\nUpdate cancelled.");
                input.pause();
                return;
            }

            if (userId == user.id()) {
                System.out.println("\nWARNING: Modifying the currently active admin account is restricted.");
                input.pause();
                return;
            }

            User target = null;
            for (User u : users) {
                if (u.id() == userId) {
                    target = u;
                }
            }

            if (target == null) {
                System.out.println("\nUser ID " + userId + " does not exist.");
                input.pause();
                return;
            }

            System.out.println("\nSelected: " + target.username() + " (" + target.role() + ", " + target.status() + ")");

            String newRole = readValidRole();
            if (newRole == null) {
                System.out.println("\nUpdate cancelled.");
                input.pause();
                return;
            }

            String newStatus = readValidStatus();
            if (newStatus == null) {
                System.out.println("\nUpdate cancelled.");
                input.pause();
                return;
            }

            if (userDao.updateUserRoleAndStatus(userId, newRole, newStatus)) {
                activityLogDao.logAction(user.id(), "USER_UPDATED",
                        "Admin " + user.id() + ": User " + userId + " to " + newRole + "/" + newStatus);
                System.out.println("\nSuccess! " + target.username() + " (ID " + userId + ") is now "
                        + newRole + " and " + newStatus + ".");
            } else {
                System.out.println("\nUpdate failed. Please try again.");
            }
        } catch (SQLException e) {
            System.out.println("Error: " + e.getMessage());
        }
        input.pause();
    }

    private int readIntInput(String prompt) {
        while (true) {
            System.out.print(prompt);
            String text = scanner.nextLine().trim();
            try {
                return Integer.parseInt(text);
            } catch (NumberFormatException e) {
                System.out.println("  Invalid input. Please enter numbers only.");
            }
        }
    }

    private String readValidRole() {
        while (true) {
            System.out.print("Enter new role (ADMIN, NURSE, STUDENT) or 0 to cancel: ");
            String role = scanner.nextLine().trim().toUpperCase();
            if (role.equals("0")) {
                return null;
            }
            if (role.equals("ADMIN") || role.equals("NURSE") || role.equals("STUDENT")) {
                return role;
            }
            System.out.println("  Invalid role. Please enter ADMIN, NURSE, or STUDENT.");
        }
    }

    private String readValidStatus() {
        while (true) {
            System.out.print("Enter new status (APPROVED, PENDING, INACTIVE) or 0 to cancel: ");
            String status = scanner.nextLine().trim().toUpperCase();
            if (status.equals("0")) {
                return null;
            }
            if (status.equals("APPROVED") || status.equals("PENDING") || status.equals("INACTIVE")) {
                return status;
            }
            System.out.println("  Invalid status. Please enter APPROVED, PENDING, or INACTIVE.");
        }
    }

    private void auditLogs() {
        boolean running = true;

        while (running) {
            input.printHeader("SYSTEM AUDIT LOGS");
            System.out.println("  [1] View All System Logs");
            System.out.println("  [2] Filter Logs by User ID");
            System.out.println("  [3] Clear All Logs");
            System.out.println("  [0] Back");

            int choice = input.readNumber("\nEnter choice: ", 0, 3);

            switch (choice) {
                case 1:
                    viewAllLogs();
                    break;
                case 2:
                    filterLogsByUser();
                    break;
                case 3:
                    clearLogs();
                    break;
                case 0:
                    running = false;
                    break;
            }
        }
    }

    private void viewAllLogs() {
        input.printHeader("ALL SYSTEM LOGS");
        try {
            List<ActivityLog> logs = activityLogDao.getAllLogs();
            if (logs.isEmpty()) {
                System.out.println("  No logs recorded yet.");
            } else {
                printLogTable(logs);
            }
        } catch (SQLException e) {
            System.out.println("Error: " + e.getMessage());
        }
        input.pause();
    }

    private void filterLogsByUser() {
        input.printHeader("FILTER LOGS BY USER ID");
        int userId = readIntInput("Enter User ID (0 to cancel): ");
        if (userId == 0) {
            System.out.println("\nFilter cancelled.");
            input.pause();
            return;
        }

        try {
            List<ActivityLog> logs = activityLogDao.getLogsByUserId(userId);
            if (logs.isEmpty()) {
                System.out.println("\nNo logs found for User ID " + userId + ".");
            } else {
                System.out.println();
                printLogTable(logs);
            }
        } catch (SQLException e) {
            System.out.println("Error: " + e.getMessage());
        }
        input.pause();
    }

    private void clearLogs() {
        input.printHeader("CLEAR ALL LOGS");
        System.out.print("Type YES to delete all logs (anything else cancels): ");
        String answer = scanner.nextLine().trim();

        if (!answer.equals("YES")) {
            System.out.println("\nClear cancelled. No logs were deleted.");
            input.pause();
            return;
        }

        try {
            int deleted = activityLogDao.clearAllLogs();
            activityLogDao.logAction(user.id(), "LOGS_CLEARED",
                    "Admin " + user.id() + " cleared " + deleted + " logs");
            System.out.println("\n" + deleted + " log(s) deleted.");
        } catch (SQLException e) {
            System.out.println("Error: " + e.getMessage());
        }
        input.pause();
    }

    private void printLogTable(List<ActivityLog> logs) {
        String border = "+-------+----------+--------------------+-------------------------------------+----------------------+";
        System.out.println(border);
        System.out.println(String.format("| %-5s | %-8s | %-18s | %-35s | %-20s |",
                "ID", "USER ID", "ACTION TYPE", "DESCRIPTION", "TIMESTAMP"));
        System.out.println(border);
        for (ActivityLog log : logs) {
            String description = log.description();
            if (description.length() > 35) {
                description = description.substring(0, 32) + "...";
            }
            System.out.println(String.format("| %-5s | %-8s | %-18s | %-35s | %-20s |",
                    log.id(), log.userId(), log.actionType(), description, log.timestamp()));
        }
        System.out.println(border);
        System.out.println("  Total: " + logs.size());
    }

    private void printUserTable(List<User> users) {
        String border = "+-------+-----------------+--------------+------------+";
        System.out.println(border);
        System.out.println(String.format("| %-5s | %-15s | %-12s | %-10s |", "ID", "USERNAME", "ROLE", "STATUS"));
        System.out.println(border);
        for (User u : users) {
            System.out.println(String.format("| %-5s | %-15s | %-12s | %-10s |",
                    u.id(), u.username(), u.role(), u.status()));
        }
        System.out.println(border);
        System.out.println("  Total: " + users.size());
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
