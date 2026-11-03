package com.scc.clinic.ui;

import com.scc.clinic.dao.ActivityLogDao;
import com.scc.clinic.dao.MedicineDao;
import com.scc.clinic.model.Medicine;
import com.scc.clinic.model.User;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Scanner;

public class MedicineMenu {
    private User user;
    private MedicineDao medicineDao;
    private ActivityLogDao activityLogDao;
    private Scanner scanner;
    private InputHelper input;

    public MedicineMenu(User user, MedicineDao medicineDao, ActivityLogDao activityLogDao, Scanner scanner) {
        this.user = user;
        this.medicineDao = medicineDao;
        this.activityLogDao = activityLogDao;
        this.scanner = scanner;
        this.input = new InputHelper(scanner);
    }

    public void show() {
        boolean running = true;

        while (running) {
            input.printHeader("MEDICINE STOCK");
            System.out.println("  [1] View Medicine List");
            System.out.println("  [2] Add New Medicine");
            System.out.println("  [3] Update Medicine Status");
            System.out.println("  [0] Back");

            int choice = input.readNumber("\nEnter choice: ", 0, 3);

            switch (choice) {
                case 1:
                    viewMedicines();
                    break;
                case 2:
                    addMedicine();
                    break;
                case 3:
                    updateStatus();
                    break;
                case 0:
                    running = false;
                    break;
            }
        }
    }

    private void viewMedicines() {
        input.printHeader("MEDICINE LIST");
        try {
            List<Medicine> medicines = medicineDao.getAllMedicines();
            if (medicines.isEmpty()) {
                System.out.println("  No medicines recorded yet.");
            } else {
                printMedicineTable(medicines);
            }
        } catch (SQLException e) {
            System.out.println("Error: " + e.getMessage());
        }
        input.pause();
    }

    private void addMedicine() {
        input.printHeader("ADD NEW MEDICINE");

        String name = input.readText("Medicine name (0 to cancel): ");
        while (name.length() > 20) {
            System.out.println("  Name must be 20 characters or less.");
            name = input.readText("Medicine name (0 to cancel): ");
        }
        if (name.equals("0")) {
            System.out.println("\nAdding cancelled.");
            input.pause();
            return;
        }

        String dosage = input.readText("Dosage (e.g. 500mg): ");
        while (dosage.length() > 10) {
            System.out.println("  Dosage must be 10 characters or less.");
            dosage = input.readText("Dosage (e.g. 500mg): ");
        }

        int quantity = input.readNumber("Quantity: ", 1, 100000);

        String unit = input.readText("Unit (e.g. tablet): ");
        while (unit.length() > 10) {
            System.out.println("  Unit must be 10 characters or less.");
            unit = input.readText("Unit (e.g. tablet): ");
        }

        int reorderLevel = input.readNumber("Reorder level: ", 0, 100000);
        String expiryDate = readValidDate("Expiry date (YYYY-MM-DD): ");

        try {
            int newId = medicineDao.addMedicine(name, dosage, quantity, unit, reorderLevel, expiryDate);
            activityLogDao.logAction(user.id(), "MEDICINE_ADDED",
                    "Added Med #" + newId + " " + name + " x" + quantity);
            System.out.println("\nSuccess! " + name + " (ID " + newId + ") was added with " + quantity + " " + unit + ".");
        } catch (SQLException e) {
            System.out.println("Error: " + e.getMessage());
        }
        input.pause();
    }

    private void updateStatus() {
        input.printHeader("UPDATE MEDICINE STATUS");
        try {
            List<Medicine> medicines = medicineDao.getAllMedicines();
            if (medicines.isEmpty()) {
                System.out.println("  No medicines recorded yet.");
                input.pause();
                return;
            }

            printMedicineTable(medicines);

            System.out.println();
            int medicineId = input.readNumber("Enter Medicine ID to update (0 to cancel): ", 0, 99999);
            if (medicineId == 0) {
                System.out.println("\nUpdate cancelled.");
                input.pause();
                return;
            }

            Medicine target = null;
            for (Medicine m : medicines) {
                if (m.id() == medicineId) {
                    target = m;
                }
            }

            if (target == null) {
                System.out.println("\nMedicine ID " + medicineId + " does not exist.");
                input.pause();
                return;
            }

            System.out.println("\nSelected: " + target.name() + " (" + target.status() + ")");
            String newStatus = readValidStatus();
            if (newStatus == null) {
                System.out.println("\nUpdate cancelled.");
                input.pause();
                return;
            }

            if (newStatus.equals(target.status())) {
                System.out.println("\n" + target.name() + " is already " + newStatus + ".");
            } else if (medicineDao.updateMedicineStatus(medicineId, newStatus)) {
                activityLogDao.logAction(user.id(), "MEDICINE_UPDATED",
                        "Med #" + medicineId + " " + target.status() + " to " + newStatus);
                System.out.println("\nSuccess! " + target.name() + " (ID " + medicineId + ") is now " + newStatus + ".");
            } else {
                System.out.println("\nUpdate failed. Please try again.");
            }
        } catch (SQLException e) {
            System.out.println("Error: " + e.getMessage());
        }
        input.pause();
    }

    private String readValidStatus() {
        while (true) {
            System.out.print("Enter new status (AVAILABLE, EXPIRED, DISPOSED) or 0 to cancel: ");
            String status = scanner.nextLine().trim().toUpperCase();
            if (status.equals("0")) {
                return null;
            }
            if (status.equals("AVAILABLE") || status.equals("EXPIRED") || status.equals("DISPOSED")) {
                return status;
            }
            System.out.println("  Invalid status. Please enter AVAILABLE, EXPIRED, or DISPOSED.");
        }
    }

    private String readValidDate(String prompt) {
        while (true) {
            String text = input.readText(prompt);
            try {
                LocalDate.parse(text);
                return text;
            } catch (DateTimeParseException e) {
                System.out.println("  Invalid date. Please use YYYY-MM-DD (e.g. 2027-05-31).");
            }
        }
    }

    private void printMedicineTable(List<Medicine> medicines) {
        String border = "+-------+----------------------+------------+--------+------------+------------+------------+";
        System.out.println(border);
        System.out.println(String.format("| %-5s | %-20s | %-10s | %-6s | %-10s | %-10s | %-10s |",
                "ID", "NAME", "DOSAGE", "QTY", "UNIT", "EXPIRY", "STATUS"));
        System.out.println(border);
        for (Medicine m : medicines) {
            System.out.println(String.format("| %-5s | %-20s | %-10s | %-6s | %-10s | %-10s | %-10s |",
                    m.id(), m.name(), m.dosage(), m.quantity(), m.unit(), m.expiryDate(), m.status()));
        }
        System.out.println(border);
        System.out.println("  Total: " + medicines.size());
    }
}
