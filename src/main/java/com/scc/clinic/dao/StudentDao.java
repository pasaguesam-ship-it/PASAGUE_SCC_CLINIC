package com.scc.clinic.dao;

import com.scc.clinic.model.Student;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class StudentDao {

    public int addStudent(String studentNo, String firstName, String lastName, String course,
                          int yearLevel, String contactNo, String emergencyContact) throws SQLException {
        String sql = "INSERT INTO tbl_students (s_student_no, s_first_name, s_last_name, s_course, s_year_level, s_contact_no, s_emergency_contact, s_status) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, studentNo);
            ps.setString(2, firstName);
            ps.setString(3, lastName);
            ps.setString(4, course);
            ps.setInt(5, yearLevel);
            ps.setString(6, contactNo);
            ps.setString(7, emergencyContact);
            ps.setString(8, "ACTIVE");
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

    public Student findByStudentNo(String studentNo) throws SQLException {
        String sql = "SELECT * FROM tbl_students WHERE s_student_no = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, studentNo);
            ResultSet rs = ps.executeQuery();

            Student student = null;
            if (rs.next()) {
                student = toStudent(rs);
            }
            rs.close();
            return student;
        }
    }

    public Student findByAccountId(int accountId) throws SQLException {
        String sql = "SELECT s.* FROM tbl_students s JOIN tbl_accounts a ON a.s_id = s.s_id WHERE a.a_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, accountId);
            ResultSet rs = ps.executeQuery();

            Student student = null;
            if (rs.next()) {
                student = toStudent(rs);
            }
            rs.close();
            return student;
        }
    }

    public List<Student> searchByName(String name) throws SQLException {
        String sql = "SELECT * FROM tbl_students WHERE LOWER(s_first_name || ' ' || s_last_name) LIKE LOWER(?) ORDER BY s_last_name, s_first_name";
        List<Student> students = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, "%" + name + "%");
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                students.add(toStudent(rs));
            }
            rs.close();
        }
        return students;
    }

    public boolean isLinkedToAccount(int studentId) throws SQLException {
        String sql = "SELECT a_id FROM tbl_accounts WHERE s_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, studentId);
            ResultSet rs = ps.executeQuery();
            boolean linked = rs.next();
            rs.close();
            return linked;
        }
    }

    public boolean linkAccount(int accountId, int studentId) throws SQLException {
        String sql = "UPDATE tbl_accounts SET s_id = ? WHERE a_id = ? AND s_id IS NULL";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, studentId);
            ps.setInt(2, accountId);
            int rows = ps.executeUpdate();
            return rows > 0;
        }
    }

    public boolean updateContact(int studentId, String contactNo, String emergencyContact) throws SQLException {
        String sql = "UPDATE tbl_students SET s_contact_no = ?, s_emergency_contact = ? WHERE s_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, contactNo);
            ps.setString(2, emergencyContact);
            ps.setInt(3, studentId);
            int rows = ps.executeUpdate();
            return rows > 0;
        }
    }

    private Student toStudent(ResultSet rs) throws SQLException {
        return new Student(
                rs.getInt("s_id"),
                rs.getString("s_student_no"),
                rs.getString("s_first_name"),
                rs.getString("s_last_name"),
                rs.getString("s_course"),
                rs.getInt("s_year_level"),
                rs.getString("s_contact_no"),
                rs.getString("s_emergency_contact"),
                rs.getString("s_status"));
    }
}
