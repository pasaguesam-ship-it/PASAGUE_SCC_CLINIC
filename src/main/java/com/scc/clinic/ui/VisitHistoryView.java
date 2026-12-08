package com.scc.clinic.ui;

import com.scc.clinic.dao.VisitDao;
import com.scc.clinic.model.DispensedItem;
import com.scc.clinic.model.Student;
import com.scc.clinic.model.Visit;

import java.sql.SQLException;
import java.util.List;

public class VisitHistoryView {
    private VisitDao visitDao;

    public VisitHistoryView(VisitDao visitDao) {
        this.visitDao = visitDao;
    }

    public List<Visit> printHistory(Student student) throws SQLException {
        System.out.println("  Student No : " + student.studentNo());
        System.out.println("  Name       : " + student.fullName());
        System.out.println("  Course     : " + student.course() + " - Year " + student.yearLevel());
        System.out.println();

        List<Visit> visits = visitDao.getVisitsByStudent(student.id());
        if (visits.isEmpty()) {
            System.out.println("  No clinic visits recorded yet.");
            return visits;
        }

        for (Visit v : visits) {
            System.out.println("-------------------------------------------------");
            System.out.println("  Visit ID   : " + v.id());
            System.out.println("  Date       : " + v.visitDate());
            System.out.println("  Complaint  : " + v.complaintType() + " - " + v.complaintDetails());
            System.out.println("  Diagnosis  : " + v.diagnosis());
            System.out.println("  Treatment  : " + v.treatment());
            System.out.println("  Medicines  : " + formatMedicines(visitDao.getDispensedByVisit(v.id())));
            System.out.println("  Attended by: " + v.nurseName());
        }
        System.out.println("-------------------------------------------------");
        System.out.println("  Total visits: " + visits.size());
        return visits;
    }

    private String formatMedicines(List<DispensedItem> items) {
        if (items.isEmpty()) {
            return "None";
        }
        String text = "";
        for (DispensedItem item : items) {
            if (!text.isEmpty()) {
                text = text + ", ";
            }
            text = text + item.medicineName() + " x" + item.quantity() + " " + item.unit();
        }
        return text;
    }
}
