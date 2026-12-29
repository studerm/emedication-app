package com.cistec.emed.ui.util;

import com.cistec.emed.model.Quantity;
import com.cistec.emed.model.Substitution;
import com.cistec.emed.model.history.HistoryRealm;
import com.cistec.emed.model.history.Mutation;
import io.quarkus.qute.TemplateExtension;
import org.apache.commons.lang3.tuple.Pair;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.MedicationAdministration;
import org.hl7.fhir.r4.model.MedicationDispense;
import org.hl7.fhir.r4.model.ResourceType;

import java.util.List;

@TemplateExtension(namespace = "dis")
public class DispenseMethods {

    public static Substitution dispenseSubstitition(MedicationDispense.MedicationDispenseSubstitutionComponent substitutionComponent) {
        Substitution substitution = new Substitution();
        substitution.setSubstituted(substitutionComponent.getWasSubstituted());
        if (substitutionComponent.hasType()) {
            Coding substitutionCoding = substitutionComponent.getType().getCodingFirstRep();
            substitution.setCoding(substitutionCoding.getSystem(), substitutionCoding.getCode());
        }
        return substitution;
    }

    public static com.cistec.emed.model.Dosage dispenseDosage(MedicationAdministration.MedicationAdministrationDosageComponent dosageComponent) {
        com.cistec.emed.model.Dosage dosage = new com.cistec.emed.model.Dosage();
        if (dosageComponent.hasRoute()) {
            Coding routeCoding = dosageComponent.getRoute().getCodingFirstRep();
            dosage.setRoute(routeCoding.getSystem(), routeCoding.getCode());
        }
        if (dosageComponent.hasMethod()) {
            Coding methodCoding = dosageComponent.getMethod().getCodingFirstRep();
            dosage.setMethod(methodCoding.getSystem(), methodCoding.getCode());
        }
        if (dosageComponent.hasDose()) {
            org.hl7.fhir.r4.model.Quantity quantity = dosageComponent.getDose();
            dosage.setDoseValue(quantity.getValue());
            dosage.setDoseUnit(quantity.getSystem(), quantity.getCode());
        }
        return dosage;
    }

    public static Quantity dispenseQuantity(org.hl7.fhir.r4.model.Quantity fhirQuantity) {
        Quantity quantity = new Quantity();
        if (!fhirQuantity.isEmpty()) {
            quantity.setValue(fhirQuantity.getValue());
            quantity.setUnit(fhirQuantity.getSystem(), fhirQuantity.getCode());
        }
        return quantity;
    }

    public static Pair<String, Quantity> dispenseQuantities(List<Mutation> mutationList) {
        for (Mutation mutation : mutationList) {
            if (mutation.realm() != HistoryRealm.DISPENSE) {
                throw new IllegalArgumentException("Dispense detail lookup only supported for DISPENSE realm");
            }
            if (mutation.getResourceType() == ResourceType.MedicationDispense) {
                MedicationDispense dispense = (MedicationDispense) mutation.resource();
                return Pair.of(ResourceType.MedicationDispense.name(), dispenseQuantity(dispense.getQuantity()));
            } else if (mutation.getResourceType() == ResourceType.MedicationAdministration) {
                MedicationAdministration administration = (MedicationAdministration) mutation.resource();
                return Pair.of(ResourceType.MedicationAdministration.name(), dispenseQuantity(administration.getDosage().getDose()));
            }
        }
        throw new IllegalStateException("Failed to find MedicationDispense / MedicationAdministration in history");
    }
}