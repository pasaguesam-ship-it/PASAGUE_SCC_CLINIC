package com.scc.clinic.ui;

import com.scc.clinic.dao.MedicineDao;
import com.scc.clinic.dao.VisitDao;
import com.scc.clinic.model.Medicine;
import com.scc.clinic.model.ReportRow;
import com.scc.clinic.util.InputHelper;

import java.sql.SQLException;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Scanner;

public class ReportView {
    private VisitDao visitDao;
    private MedicineDao medicineDao;
    private InputHelper input;

    public ReportView(VisitDao visitDao, MedicineDao medicineDao, Scanner scanner) {
        this.visitDao = visitDao;
        this.medicineDao = medicineDao;
        this.input = new InputHelper(scanner);
    }

    public void show() {
        boolean running = true;

        while (running) {
            input.printHeader("REPORTS");
            System.out.println("  [1] Monthly Clinic Visit Summary");
            System.out.println("  [2] Medicine Usage and Stock Report");
            System.out.println("  [0] Back");

            int choice = input.readNumber("\nEnter choice: ", 0, 2);

            switch (choice) {
                case 1:
                    visitSummary();
                    break;
                case 2:
                    medicineReport();
                    break;
                case 0:
                    running = false;
                    break;
            }
        }
    }

    private void visitSummary() {
        input.printHeader("MONTHLY CLINIC VISIT SUMMARY");
        String month = readMonth();
        try {
            int total = visitDao.countVisitsForMonth(month);
            System.out.println("\n  Month        : " + month);
            System.out.println("  Total visits : " + total);

            if (total > 0) {
                System.out.println("\n  Top 5 complaint types");
                printRows(visitDao.getTopComplaints(month), "COMPLAINT", "VISITS");
                System.out.println("\n  Visits per course and year level");
                printRows(visitDao.getVisitsPerCourse(month), "COURSE - YEAR", "VISITS");
            } else {
                System.out.println("\n  No visits were recorded in " + month + ".");
            }
        } catch (SQLException e) {
            System.out.println("Error: " + e.getMessage());
        }
        input.pause();
    }

    private void medicineReport() {
        input.printHeader("MEDICINE USAGE AND STOCK REPORT");
        String month = readMonth();
        try {
            System.out.println("\n  Month: " + month);

            System.out.println("\n  Quantity given per medicine");
            List<ReportRow> used = visitDao.getDispensedPerMedicine(month);
            if (used.isEmpty()) {
                System.out.println("  No medicine was given in " + month + ".");
            } else {
                printRows(used, "MEDICINE", "QTY GIVEN");
            }

            System.out.println("\n  Low stock (at or below reorder level)");
            List<Medicine> lowStock = medicineDao.getLowStockMedicines();
            if (lowStock.isEmpty()) {
                System.out.println("  No medicine is low on stock.");
            } else {
                printMedicines(lowStock);
            }

            System.out.println("\n  Expired or expiring within 30 days");
            List<Medicine> expiring = medicineDao.getExpiringMedicines();
            if (expiring.isEmpty()) {
                System.out.println("  No medicine is expiring soon.");
            } else {
                printMedicines(expiring);
            }
        } catch (SQLException e) {
            System.out.println("Error: " + e.getMessage());
        }
        input.pause();
    }

    private String readMonth() {
        while (true) {
            String text = input.readText("Month (YYYY-MM, e.g. " + YearMonth.now() + "): ");
            try {
                return YearMonth.parse(text).toString();
            } catch (DateTimeParseException e) {
                System.out.println("  Invalid month. Please use YYYY-MM (e.g. " + YearMonth.now() + ").");
            }
        }
    }

    private void printRows(List<ReportRow> rows, String labelHeader, String totalHeader) {
        String border = "+----------------------------------+------------+";
        System.out.println(border);
        System.out.println(String.format("| %-32s | %-10s |", labelHeader, totalHeader));
        System.out.println(border);
        for (ReportRow row : rows) {
            System.out.println(String.format("| %-32s | %-10s |", row.label(), row.total()));
        }
        System.out.println(border);
    }

    private void printMedicines(List<Medicine> medicines) {
        String border = "+-------+----------------------+--------+---------+------------+";
        System.out.println(border);
        System.out.println(String.format("| %-5s | %-20s | %-6s | %-7s | %-10s |",
                "ID", "NAME", "STOCK", "REORDER", "EXPIRY"));
        System.out.println(border);
        for (Medicine m : medicines) {
            System.out.println(String.format("| %-5s | %-20s | %-6s | %-7s | %-10s |",
                    m.id(), m.name(), m.quantity(), m.reorderLevel(), m.expiryDate()));
        }
        System.out.println(border);
    }
}
