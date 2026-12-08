package com.scc.clinic.model;

public record Student(
        int id,
        String studentNo,
        String firstName,
        String lastName,
        String course,
        int yearLevel,
        String contactNo,
        String emergencyContact,
        String status
) {
    public String fullName() {
        return firstName + " " + lastName;
    }
}
