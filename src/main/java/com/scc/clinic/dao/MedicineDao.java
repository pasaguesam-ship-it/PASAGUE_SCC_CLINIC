package com.scc.clinic.dao;

import com.scc.clinic.model.Medicine;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class MedicineDao {

    public int addMedicine(String name, String dosage, int quantity, String unit,
                           int reorderLevel, String expiryDate) throws SQLException {
        String sql = "INSERT INTO tbl_medicines (m_name, m_dosage, m_quantity, m_unit, m_reorder_level, m_expiry_date, m_status) VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.setString(2, dosage);
            ps.setInt(3, quantity);
            ps.setString(4, unit);
            ps.setInt(5, reorderLevel);
            ps.setString(6, expiryDate);
            ps.setString(7, "AVAILABLE");
            ps.executeUpdate();

            ResultSet keys = ps.getGeneratedKeys();
            int newId = 0;
            if (keys.next()) {
                newId = keys.getInt(1);
            }
            keys.close();
            return newId;
        }
    }

    public List<Medicine> getAllMedicines() throws SQLException {
        String sql = "SELECT * FROM tbl_medicines ORDER BY m_id";
        List<Medicine> medicines = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                medicines.add(toMedicine(rs));
            }
            rs.close();
        }
        return medicines;
    }

    public boolean updateMedicineStatus(int medicineId, String newStatus) throws SQLException {
        String sql = "UPDATE tbl_medicines SET m_status = ? WHERE m_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newStatus.toUpperCase());
            ps.setInt(2, medicineId);
            int rows = ps.executeUpdate();
            return rows > 0;
        }
    }

    public List<Medicine> getDispensableMedicines() throws SQLException {
        String sql = "SELECT * FROM tbl_medicines WHERE m_status = ? AND m_quantity > 0 AND m_expiry_date >= date('now', 'localtime') ORDER BY m_id";
        return getMedicines(sql, "AVAILABLE");
    }

    public List<Medicine> getLowStockMedicines() throws SQLException {
        String sql = "SELECT * FROM tbl_medicines WHERE m_status = ? AND m_quantity <= m_reorder_level ORDER BY m_quantity, m_id";
        return getMedicines(sql, "AVAILABLE");
    }

    public List<Medicine> getExpiringMedicines() throws SQLException {
        String sql = "SELECT * FROM tbl_medicines WHERE m_status = ? AND m_expiry_date <= date('now', 'localtime', '+30 days') ORDER BY m_expiry_date, m_id";
        return getMedicines(sql, "AVAILABLE");
    }

    public boolean restockMedicine(int medicineId, int amount) throws SQLException {
        String sql = "UPDATE tbl_medicines SET m_quantity = m_quantity + ? WHERE m_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, amount);
            ps.setInt(2, medicineId);
            int rows = ps.executeUpdate();
            return rows > 0;
        }
    }

    private List<Medicine> getMedicines(String sql, String status) throws SQLException {
        List<Medicine> medicines = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                medicines.add(toMedicine(rs));
            }
            rs.close();
        }
        return medicines;
    }

    private Medicine toMedicine(ResultSet rs) throws SQLException {
        return new Medicine(
                rs.getInt("m_id"),
                rs.getString("m_name"),
                rs.getString("m_dosage"),
                rs.getInt("m_quantity"),
                rs.getString("m_unit"),
                rs.getInt("m_reorder_level"),
                rs.getString("m_expiry_date"),
                rs.getString("m_status"));
    }
}
