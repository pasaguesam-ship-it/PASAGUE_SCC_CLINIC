package com.scc.clinic.ui;

import com.scc.clinic.dao.ActivityLogDao;
import com.scc.clinic.dao.MedicineDao;
import com.scc.clinic.dao.StudentDao;
import com.scc.clinic.dao.VisitDao;
import com.scc.clinic.model.DispensedItem;
import com.scc.clinic.model.Medicine;
import com.scc.clinic.model.Student;
import com.scc.clinic.model.User;
import com.scc.clinic.model.Visit;
import com.scc.clinic.util.InputHelper;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class VisitMenu {
    private static final String[] COMPLAINT_TYPES = {"HEADACHE", "FEVER", "STOMACHACHE", "INJURY", "OTHERS"};

    private User user;
    private StudentDao studentDao;
    private VisitDao visitDao;
    private MedicineDao medicineDao;
    private ActivityLogDao activityLogDao;
    private InputHelper input;

    public VisitMenu(User user, StudentDao studentDao, VisitDao visitDao, MedicineDao medicineDao,
                     ActivityLogDao activityLogDao, Scanner scanner) {
        this.user = user;
        this.studentDao = studentDao;
        this.visitDao = visitDao;
        this.medicineDao = medicineDao;
        this.activityLogDao = activityLogDao;
        this.input = new InputHelper(scanner);
    }

    public void recordVisit() {
        input.printHeader("RECORD CLINIC VISIT");
        try {
            String studentNo = readStudentNo("Student No. (0 to cancel): ");
            if (studentNo.equals("0")) {
                System.out.println("\nRecording cancelled.");
                input.pause();
                return;
            }

            Student student = studentDao.findByStudentNo(studentNo);
            if (student == null) {
                System.out.println("\nNo student record found for " + studentNo + ".");
                if (!input.readYesNo("Add a new student record? (Y/N): ")) {
                    System.out.println("\nRecording cancelled.");
                    input.pause();
                    return;
                }
                student = addStudent(studentNo);
            } else if (student.status().equals("INACTIVE")) {
                System.out.println("\n" + student.fullName() + " is INACTIVE. A visit cannot be recorded.");
                input.pause();
                return;
            }

            System.out.println("\nPatient: " + student.fullName() + " (" + student.course() + " - Year " + student.yearLevel() + ")");

            System.out.println("\nComplaint type:");
            for (int i = 0; i < COMPLAINT_TYPES.length; i++) {
                System.out.println("  [" + (i + 1) + "] " + COMPLAINT_TYPES[i]);
            }
            int typeChoice = input.readNumber("Enter choice: ", 1, COMPLAINT_TYPES.length);
            String complaintType = COMPLAINT_TYPES[typeChoice - 1];

            String details = input.readText("Complaint details: ", 100);
            String diagnosis = input.readText("Diagnosis: ", 100);
            String treatment = input.readText("Treatment: ", 100);

            List<DispensedItem> items = chooseMedicines();

            input.printHeader("VISIT SUMMARY");
            System.out.println("  Patient    : " + student.fullName() + " (" + student.studentNo() + ")");
            System.out.println("  Complaint  : " + complaintType + " - " + details);
            System.out.println("  Diagnosis  : " + diagnosis);
            System.out.println("  Treatment  : " + treatment);
            if (items.isEmpty()) {
                System.out.println("  Medicines  : None");
            } else {
                for (DispensedItem item : items) {
                    System.out.println("  Medicine   : " + item.medicineName() + " x" + item.quantity() + " " + item.unit());
                }
            }

            if (!input.readYesNo("\nSave this visit? (Y/N): ")) {
                System.out.println("\nVisit not saved.");
                input.pause();
                return;
            }

            int visitId = visitDao.recordVisit(student.id(), user.id(), complaintType, details,
                    diagnosis, treatment, items);
            activityLogDao.logAction(user.id(), "VISIT_RECORDED",
                    "Visit #" + visitId + " for Student #" + student.id());
            for (DispensedItem item : items) {
                activityLogDao.logAction(user.id(), "MEDICINE_DISPENSED",
                        "Visit #" + visitId + ": Med #" + item.medicineId() + " x" + item.quantity());
            }
            System.out.println("\nSuccess! Visit #" + visitId + " was saved.");
            if (!items.isEmpty()) {
                System.out.println("The medicine given was deducted from the stock.");
            }
        } catch (SQLException e) {
            System.out.println("Error: " + e.getMessage());
        }
        input.pause();
    }

    public void searchHistory() {
        input.printHeader("SEARCH STUDENT VISIT HISTORY");
        System.out.println("  [1] Search by Student No.");
        System.out.println("  [2] Search by Name");
        System.out.println("  [0] Back");
        int choice = input.readNumber("\nEnter choice: ", 0, 2);
        if (choice == 0) {
            return;
        }

        try {
            Student student;
            if (choice == 1) {
                String studentNo = readStudentNo("Student No. (0 to cancel): ");
                if (studentNo.equals("0")) {
                    System.out.println("\nSearch cancelled.");
                    input.pause();
                    return;
                }
                student = studentDao.findByStudentNo(studentNo);
                if (student == null) {
                    System.out.println("\nNo student record found for " + studentNo + ".");
                    input.pause();
                    return;
                }
            } else {
                student = searchByName();
                if (student == null) {
                    input.pause();
                    return;
                }
            }

            input.printHeader("VISIT HISTORY");
            List<Visit> visits = new VisitHistoryView(visitDao).printHistory(student);
            if (!visits.isEmpty() && input.readYesNo("\nCorrect the details of a visit? (Y/N): ")) {
                updateVisit(visits);
            }
        } catch (SQLException e) {
            System.out.println("Error: " + e.getMessage());
        }
        input.pause();
    }

    private Student searchByName() throws SQLException {
        String name = input.readText("Name (first or last): ", 50);
        List<Student> students = studentDao.searchByName(name);
        if (students.isEmpty()) {
            System.out.println("\nNo student found with the name \"" + name + "\".");
            return null;
        }

        String border = "+-----------------+--------------------------------+------------+";
        System.out.println();
        System.out.println(border);
        System.out.println(String.format("| %-15s | %-30s | %-10s |", "STUDENT NO", "NAME", "COURSE"));
        System.out.println(border);
        for (Student s : students) {
            System.out.println(String.format("| %-15s | %-30s | %-10s |",
                    s.studentNo(), s.fullName(), s.course() + "-" + s.yearLevel()));
        }
        System.out.println(border);
        System.out.println("  Total: " + students.size());

        String studentNo = readStudentNo("\nEnter Student No. to view (0 to cancel): ");
        if (studentNo.equals("0")) {
            System.out.println("\nSearch cancelled.");
            return null;
        }
        for (Student s : students) {
            if (s.studentNo().equals(studentNo)) {
                return s;
            }
        }
        System.out.println("\nStudent No. " + studentNo + " is not in the list.");
        return null;
    }

    private void updateVisit(List<Visit> visits) throws SQLException {
        int visitId = input.readNumber("Enter Visit ID to correct (0 to cancel): ", 0, 999999);
        if (visitId == 0) {
            System.out.println("\nCorrection cancelled.");
            return;
        }

        Visit target = null;
        for (Visit v : visits) {
            if (v.id() == visitId) {
                target = v;
            }
        }
        if (target == null) {
            System.out.println("\nVisit ID " + visitId + " is not in this student's history.");
            return;
        }

        String diagnosis = input.readText("New diagnosis: ", 100);
        String treatment = input.readText("New treatment: ", 100);

        if (visitDao.updateVisit(visitId, diagnosis, treatment)) {
            activityLogDao.logAction(user.id(), "VISIT_UPDATED",
                    "Visit #" + visitId + " diagnosis/treatment fixed");
            System.out.println("\nSuccess! Visit #" + visitId + " was updated.");
        } else {
            System.out.println("\nUpdate failed. Please try again.");
        }
    }

    private Student addStudent(String studentNo) throws SQLException {
        input.printHeader("ADD STUDENT RECORD");
        System.out.println("  Student No.: " + studentNo);
        String firstName = input.readText("First name: ", 30);
        String lastName = input.readText("Last name: ", 30);
        String course = input.readText("Course (e.g. BSIT): ", 10).toUpperCase();
        int yearLevel = input.readNumber("Year level (1-4): ", 1, 4);
        String contactNo = input.readPhone("Contact no. (09XXXXXXXXX): ");
        String emergencyContact = input.readPhone("Emergency contact no. (09XXXXXXXXX): ");

        int newId = studentDao.addStudent(studentNo, firstName, lastName, course, yearLevel,
                contactNo, emergencyContact);
        activityLogDao.logAction(user.id(), "STUDENT_ADDED",
                "Added Student #" + newId + " (" + studentNo + ")");
        System.out.println("\nStudent record saved.");
        return studentDao.findByStudentNo(studentNo);
    }

    private List<DispensedItem> chooseMedicines() throws SQLException {
        List<DispensedItem> items = new ArrayList<>();
        if (!input.readYesNo("\nGive medicine? (Y/N): ")) {
            return items;
        }

        List<Medicine> medicines = medicineDao.getDispensableMedicines();
        if (medicines.isEmpty()) {
            System.out.println("\nNo medicine is available to give right now.");
            return items;
        }

        printMedicineTable(medicines);
        boolean adding = true;
        while (adding) {
            int medicineId = input.readNumber("\nEnter Medicine ID (0 to stop): ", 0, 99999);
            if (medicineId == 0) {
                adding = false;
                continue;
            }

            Medicine chosen = null;
            for (Medicine m : medicines) {
                if (m.id() == medicineId) {
                    chosen = m;
                }
            }

            boolean alreadyAdded = false;
            for (DispensedItem item : items) {
                if (item.medicineId() == medicineId) {
                    alreadyAdded = true;
                }
            }

            if (chosen == null) {
                System.out.println("  Medicine ID " + medicineId + " is not in the available list.");
            } else if (alreadyAdded) {
                System.out.println("  " + chosen.name() + " is already added to this visit.");
            } else {
                int quantity = input.readNumber("Quantity to give (1-" + chosen.quantity() + "): ", 1, chosen.quantity());
                items.add(new DispensedItem(chosen.id(), chosen.name(), quantity, chosen.unit()));
                System.out.println("  Added " + chosen.name() + " x" + quantity + " " + chosen.unit() + ".");
                adding = input.readYesNo("Give another medicine? (Y/N): ");
            }
        }
        return items;
    }

    private String readStudentNo(String prompt) {
        while (true) {
            String studentNo = input.readText(prompt);
            if (studentNo.equals("0") || studentNo.matches("\\d{4}-\\d{4,6}")) {
                return studentNo;
            }
            System.out.println("  Student No. must look like 2024-00123.");
        }
    }

    private void printMedicineTable(List<Medicine> medicines) {
        String border = "+-------+----------------------+------------+--------+------------+------------+";
        System.out.println();
        System.out.println(border);
        System.out.println(String.format("| %-5s | %-20s | %-10s | %-6s | %-10s | %-10s |",
                "ID", "NAME", "DOSAGE", "STOCK", "UNIT", "EXPIRY"));
        System.out.println(border);
        for (Medicine m : medicines) {
            System.out.println(String.format("| %-5s | %-20s | %-10s | %-6s | %-10s | %-10s |",
                    m.id(), m.name(), m.dosage(), m.quantity(), m.unit(), m.expiryDate()));
        }
        System.out.println(border);
    }
}
