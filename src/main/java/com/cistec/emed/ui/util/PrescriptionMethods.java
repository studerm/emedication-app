package com.cistec.emed.ui.util;

import com.cistec.emed.model.DispenseRequest;
import com.cistec.emed.model.history.HistoryRealm;
import com.cistec.emed.model.history.Mutation;
import io.quarkus.qute.TemplateExtension;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.MedicationRequest;
import org.hl7.fhir.r4.model.Period;
import org.hl7.fhir.r4.model.ResourceType;

import java.util.List;

import static com.cistec.emed.service.fhir.EMedFhirHelper.toLocalDate;

@TemplateExtension(namespace = "pre")
public class PrescriptionMethods {

    public static DispenseRequest dispenseRequest(
            MedicationRequest.MedicationRequestDispenseRequestComponent requestComponent,
            MedicationRequest.MedicationRequestSubstitutionComponent substitutionComponent) {
        DispenseRequest dispenseRequest = new DispenseRequest();
        Period period = requestComponent.getValidityPeriod();
        if (period.hasStartElement()) {
            dispenseRequest.setStartDate(toLocalDate(period.getStartElement()));
        }
        if (period.hasEndElement()) {
            dispenseRequest.setEndDate(toLocalDate(period.getEndElement()));
        }
        if (requestComponent.hasQuantity()) {
            org.hl7.fhir.r4.model.Quantity quantity = requestComponent.getQuantity();
            dispenseRequest.setQuantityCount(quantity.getValue());
            dispenseRequest.setQuantityUnit(quantity.getSystem(), quantity.getCode());
        }
        if (requestComponent.hasNumberOfRepeatsAllowed()) {
            dispenseRequest.setRepeatsCount(requestComponent.getNumberOfRepeatsAllowed());
        }

        if (substitutionComponent.hasAllowedCodeableConcept()) {
            Coding substitutionCoding = substitutionComponent.getAllowedCodeableConcept().getCodingFirstRep();
            dispenseRequest.setSubstitution(substitutionCoding.getSystem(), substitutionCoding.getCode());
        }
        return dispenseRequest;
    }

    public static DispenseRequest dispenseInfoOfPrescription(List<Mutation> mutationList) {
        for (Mutation mutation : mutationList) {
            if (mutation.realm() != HistoryRealm.PRESCRIPTION) {
                throw new IllegalArgumentException("Dispense-Request info lookup only supported for PRESCRIPTION realm");
            }
            if (mutation.isPadvWithChange()) {
                MedicationRequest request = (MedicationRequest) mutation.changedResource();
                return dispenseRequest(request.getDispenseRequest(), request.getSubstitution());
            } else if (mutation.getResourceType() == ResourceType.MedicationRequest) {
                MedicationRequest request = (MedicationRequest) mutation.resource();
                return dispenseRequest(request.getDispenseRequest(), request.getSubstitution());
            }
        }
        throw new IllegalStateException("Failed to find Dispense-Request info in history");
    }
}
