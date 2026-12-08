package com.scc.clinic.model;

public record Visit(
        int id,
        int studentId,
        int nurseId,
        String nurseName,
        String visitDate,
        String complaintType,
        String complaintDetails,
        String diagnosis,
        String treatment,
        String status
) {
}
