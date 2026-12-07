package com.cistec.emed.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.hl7.fhir.r4.model.Annotation;
import org.hl7.fhir.r4.model.Medication;
import org.hl7.fhir.r4.model.MedicationStatement;

import java.util.List;

@AllArgsConstructor
@Getter
public class MedicationSpec {
    private Medication medication;
    private MedicationStatement.MedicationStatementStatus status;
    private String reasonText; // OPEN: support for CodableConcept?
    private DosageScheme dosage;
    private List<Annotation> notes;
}
