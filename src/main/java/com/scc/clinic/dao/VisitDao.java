package com.scc.clinic.dao;

import com.scc.clinic.model.DispensedItem;
import com.scc.clinic.model.ReportRow;
import com.scc.clinic.model.Visit;
import com.scc.clinic.util.DateTimeUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class VisitDao {

    public int recordVisit(int studentId, int nurseId, String complaintType, String complaintDetails,
                           String diagnosis, String treatment, List<DispensedItem> items) throws SQLException {
        String visitSql = "INSERT INTO tbl_visits (s_id, a_id, v_visit_date, v_complaint_type, v_complaint_details, v_diagnosis, v_treatment, v_status) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        String stockSql = "UPDATE tbl_medicines SET m_quantity = m_quantity - ? WHERE m_id = ? AND m_quantity >= ?";
        String dispenseSql = "INSERT INTO tbl_dispensed (v_id, m_id, d_quantity, d_date_dispensed) VALUES (?, ?, ?, ?)";
        String now = DateTimeUtil.now();

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int visitId = 0;
                PreparedStatement visit = conn.prepareStatement(visitSql, Statement.RETURN_GENERATED_KEYS);
                visit.setInt(1, studentId);
                visit.setInt(2, nurseId);
                visit.setString(3, now);
                visit.setString(4, complaintType);
                visit.setString(5, complaintDetails);
                visit.setString(6, diagnosis);
                visit.setString(7, treatment);
                visit.setString(8, "ACTIVE");
                visit.executeUpdate();
                ResultSet keys = visit.getGeneratedKeys();
                if (keys.next()) {
                    visitId = keys.getInt(1);
                }
                keys.close();
                visit.close();

                for (DispensedItem item : items) {
                    PreparedStatement stock = conn.prepareStatement(stockSql);
                    stock.setInt(1, item.quantity());
                    stock.setInt(2, item.medicineId());
                    stock.setInt(3, item.quantity());
                    int rows = stock.executeUpdate();
                    stock.close();
                    if (rows == 0) {
                        throw new SQLException("Not enough stock for " + item.medicineName() + ".");
                    }

                    PreparedStatement dispense = conn.prepareStatement(dispenseSql);
                    dispense.setInt(1, visitId);
                    dispense.setInt(2, item.medicineId());
                    dispense.setInt(3, item.quantity());
                    dispense.setString(4, now);
                    dispense.executeUpdate();
                    dispense.close();
                }

                conn.commit();
                return visitId;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    public List<Visit> getVisitsByStudent(int studentId) throws SQLException {
        String sql = "SELECT v.*, a.a_full_name FROM tbl_visits v JOIN tbl_accounts a ON a.a_id = v.a_id WHERE v.s_id = ? ORDER BY v.v_visit_date DESC, v.v_id DESC";
        List<Visit> visits = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, studentId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                visits.add(toVisit(rs));
            }
            rs.close();
        }
        return visits;
    }

    public List<DispensedItem> getDispensedByVisit(int visitId) throws SQLException {
        String sql = "SELECT d.m_id, m.m_name, d.d_quantity, m.m_unit FROM tbl_dispensed d JOIN tbl_medicines m ON m.m_id = d.m_id WHERE d.v_id = ? ORDER BY d.d_id";
        List<DispensedItem> items = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, visitId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                items.add(new DispensedItem(
                        rs.getInt("m_id"),
                        rs.getString("m_name"),
                        rs.getInt("d_quantity"),
                        rs.getString("m_unit")));
            }
            rs.close();
        }
        return items;
    }

    public boolean updateVisit(int visitId, String diagnosis, String treatment) throws SQLException {
        String sql = "UPDATE tbl_visits SET v_diagnosis = ?, v_treatment = ? WHERE v_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, diagnosis);
            ps.setString(2, treatment);
            ps.setInt(3, visitId);
            int rows = ps.executeUpdate();
            return rows > 0;
        }
    }

    public int countVisitsForMonth(String month) throws SQLException {
        String sql = "SELECT COUNT(*) AS total FROM tbl_visits WHERE substr(v_visit_date, 1, 7) = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, month);
            ResultSet rs = ps.executeQuery();
            int total = 0;
            if (rs.next()) {
                total = rs.getInt("total");
            }
            rs.close();
            return total;
        }
    }

    public List<ReportRow> getTopComplaints(String month) throws SQLException {
        String sql = "SELECT v_complaint_type AS label, COUNT(*) AS total FROM tbl_visits WHERE substr(v_visit_date, 1, 7) = ? GROUP BY v_complaint_type ORDER BY total DESC, label LIMIT 5";
        return getReportRows(sql, month);
    }

    public List<ReportRow> getVisitsPerCourse(String month) throws SQLException {
        String sql = "SELECT s.s_course || ' - Year ' || s.s_year_level AS label, COUNT(*) AS total FROM tbl_visits v JOIN tbl_students s ON s.s_id = v.s_id WHERE substr(v.v_visit_date, 1, 7) = ? GROUP BY s.s_course, s.s_year_level ORDER BY total DESC, label";
        return getReportRows(sql, month);
    }

    public List<ReportRow> getDispensedPerMedicine(String month) throws SQLException {
        String sql = "SELECT m.m_name || ' ' || m.m_dosage AS label, SUM(d.d_quantity) AS total FROM tbl_dispensed d JOIN tbl_medicines m ON m.m_id = d.m_id WHERE substr(d.d_date_dispensed, 1, 7) = ? GROUP BY d.m_id ORDER BY total DESC, label";
        return getReportRows(sql, month);
    }

    private List<ReportRow> getReportRows(String sql, String month) throws SQLException {
        List<ReportRow> rows = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, month);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                rows.add(new ReportRow(rs.getString("label"), rs.getInt("total")));
            }
            rs.close();
        }
        return rows;
    }

    private Visit toVisit(ResultSet rs) throws SQLException {
        return new Visit(
                rs.getInt("v_id"),
                rs.getInt("s_id"),
                rs.getInt("a_id"),
                rs.getString("a_full_name"),
                rs.getString("v_visit_date"),
                rs.getString("v_complaint_type"),
                rs.getString("v_complaint_details"),
                rs.getString("v_diagnosis"),
                rs.getString("v_treatment"),
                rs.getString("v_status"));
    }
}
