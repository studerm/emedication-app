package com.cistec.emed.service.mapper;

import com.cistec.emed.model.DosageScheme;
import com.cistec.emed.model.MedicationSpec;
import org.hl7.fhir.r4.model.*;

import java.math.BigDecimal;
import java.util.List;

import static com.cistec.emed.service.fhir.EMedFhirHelper.toLocalDate;
import static org.hl7.fhir.r4.model.Timing.EventTiming.*;
import static org.hl7.fhir.r4.model.Timing.EventTiming.NIGHT;

public abstract class FhirToDomainMapper {

    public static List<MedicationSpec> mapMedicationStatements(List<MedicationStatement> medicationStatements) {
        return medicationStatements.stream()
                .map(ms -> {
                    Medication medication = (Medication) ((Reference) ms.getMedication()).getResource();
                    DosageScheme dosageScheme = mapDosage(ms.getDosage());
                    return new MedicationSpec(medication, ms.getStatus(), ms.getReasonCodeFirstRep().getText(), dosageScheme, ms.getNote());
                })
                .toList();
    }

    public static DosageScheme mapDosage(List<Dosage> dosages) {
        DosageScheme dosageScheme = new DosageScheme();
        for (Dosage dosage : dosages) {
            Period period = dosage.getTiming().getRepeat().getBoundsPeriod();
            if (period.hasStart()) {
                dosageScheme.setStartDate(toLocalDate(period.getStartElement()));
            }
            if (period.hasEnd()) {
                dosageScheme.setEndDate(toLocalDate(period.getEndElement()));
            }

            dosageScheme.setPatientInstruction(dosage.getPatientInstruction());
            if (dosage.hasRoute()) {
                Coding route = dosage.getRoute().getCodingFirstRep();
                dosageScheme.setRoute(route.getSystem(), route.getCode());
            }

            Quantity quantity = dosage.getDoseAndRateFirstRep().getDoseQuantity();
            dosageScheme.setUnit(quantity.getSystem(), quantity.getCode()); // e.g. code 732936001 for "Tablet"
            BigDecimal quantityValue = quantity.getValue();
            if (dosage.getTiming().getRepeat().hasWhen(MORN)) {
                dosageScheme.setMorning(quantityValue);
            }
            if (dosage.getTiming().getRepeat().hasWhen(NOON)) {
                dosageScheme.setNoon(quantityValue);
            }
            if (dosage.getTiming().getRepeat().hasWhen(EVE)) {
                dosageScheme.setEvening(quantityValue);
            }
            if (dosage.getTiming().getRepeat().hasWhen(NIGHT)) {
                dosageScheme.setNight(quantityValue);
            }
        }
        return dosageScheme;
    }

}
