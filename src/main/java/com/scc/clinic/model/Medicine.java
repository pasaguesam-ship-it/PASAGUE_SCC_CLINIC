package com.scc.clinic.model;

public record Medicine(
        int id,
        String name,
        String dosage,
        int quantity,
        String unit,
        int reorderLevel,
        String expiryDate,
        String status
) {
}
