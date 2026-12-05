package com.cistec.emed.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.hl7.fhir.r4.model.Medication;

@AllArgsConstructor
@Getter
public class MedicationSpec {
    private Medication medication;
    private String reasonText; // OPEN: support for CodableConcept?
    private DosageScheme dosage;
}
