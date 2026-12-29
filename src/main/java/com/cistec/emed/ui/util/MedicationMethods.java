package com.cistec.emed.ui.util;

import com.cistec.emed.model.DosageScheme;
import io.quarkus.qute.TemplateExtension;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.Dosage;
import org.hl7.fhir.r4.model.Period;

import java.math.BigDecimal;
import java.util.List;

import static com.cistec.emed.service.fhir.EMedFhirHelper.toLocalDate;
import static org.hl7.fhir.r4.model.Timing.EventTiming.*;
import static org.hl7.fhir.r4.model.Timing.EventTiming.NIGHT;

@TemplateExtension(namespace = "med")
public class MedicationMethods {

    public static DosageScheme dosageScheme(List<Dosage> dosageList) {
        DosageScheme dosageScheme = new DosageScheme();
        for (Dosage dosage : dosageList) {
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

            org.hl7.fhir.r4.model.Quantity quantity = dosage.getDoseAndRateFirstRep().getDoseQuantity();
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
