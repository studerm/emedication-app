package com.cistec.emed.model.history;

import org.apache.commons.lang3.time.DateUtils;
import org.hl7.fhir.r4.model.*;

import java.time.LocalDateTime;

import static com.cistec.emed.service.fhir.EMedFhirHelper.toLocalDateTime;

public record Mutation(
        HistoryRealm realm,
        MutationType type,
        Extension parentLink,
        DomainResource resource
) {

    public ResourceType getResourceType() {
        return resource.getResourceType();
    }

    public LocalDateTime getDateTime() {
        return switch (resource.getResourceType()) {
            case MedicationStatement -> toLocalDateTime(((MedicationStatement) resource).getDateAssertedElement());
            case MedicationRequest -> toLocalDateTime(((MedicationRequest) resource).getAuthoredOnElement());
            case MedicationDispense -> toLocalDateTime(((MedicationDispense) resource).getWhenHandedOverElement());
            case MedicationAdministration -> toLocalDateTime(((MedicationAdministration) resource).getEffectiveDateTimeType());
            case Observation -> DateUtils.toLocalDateTime(((Observation) resource).getIssued());
            default -> throw new IllegalArgumentException("DateTime lookup not supported for resourceType=" + resource.getResourceType().name());
        };
    }

    // TODO: method to get document/resource identifier from parentLink (externalDocumentId + id)
}
