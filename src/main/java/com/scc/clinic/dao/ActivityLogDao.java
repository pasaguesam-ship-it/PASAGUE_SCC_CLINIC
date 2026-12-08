package com.scc.clinic.dao;

import com.scc.clinic.model.ActivityLog;
import com.scc.clinic.util.DateTimeUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ActivityLogDao {

    public void logAction(int userId, String actionType, String description) {
        String sql = "INSERT INTO tbl_activity_logs (a_id, al_action_type, al_description, al_timestamp) VALUES (?, ?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setString(2, actionType);
            ps.setString(3, description);
            ps.setString(4, DateTimeUtil.now());
            ps.executeUpdate();
        } catch (SQLException e) {
            System.out.println("Could not save log: " + e.getMessage());
        }
    }

    public List<ActivityLog> getAllLogs() throws SQLException {
        String sql = "SELECT * FROM tbl_activity_logs ORDER BY al_timestamp DESC, al_id DESC";
        List<ActivityLog> logs = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                logs.add(toActivityLog(rs));
            }
            rs.close();
        }
        return logs;
    }

    public List<ActivityLog> getLogsByUserId(int userId) throws SQLException {
        String sql = "SELECT * FROM tbl_activity_logs WHERE a_id = ? ORDER BY al_timestamp DESC, al_id DESC";
        List<ActivityLog> logs = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                logs.add(toActivityLog(rs));
            }
            rs.close();
        }
        return logs;
    }

    public int clearAllLogs() throws SQLException {
        String sql = "DELETE FROM tbl_activity_logs";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            return ps.executeUpdate();
        }
    }

    private ActivityLog toActivityLog(ResultSet rs) throws SQLException {
        return new ActivityLog(
                rs.getInt("al_id"),
                rs.getInt("a_id"),
                rs.getString("al_action_type"),
                rs.getString("al_description"),
                rs.getString("al_timestamp"));
    }
}
