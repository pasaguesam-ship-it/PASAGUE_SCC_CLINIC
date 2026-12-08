package com.scc.clinic.model;

public record DispensedItem(
        int medicineId,
        String medicineName,
        int quantity,
        String unit
) {
}
