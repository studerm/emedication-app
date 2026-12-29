package com.cistec.emed.model.history;

import com.cistec.emed.model.fhir.PADVCode;
import org.apache.commons.lang3.time.DateUtils;
import org.hl7.fhir.r4.model.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static com.cistec.emed.service.fhir.EMedFhirHelper.toLocalDateTime;

public record Mutation(
        HistoryRealm realm,
        MutationType type,
        Extension parentLink,
        DomainResource resource,
        DomainResource changedResource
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

    // Medication depending on resource / PADV type
    public boolean isPadvWithChange() {
        if (resource.getResourceType() != ResourceType.Observation) {
            return false;
        }
        PADVCode code = PADVCode.valueOf(((Observation) resource).getCode().getCodingFirstRep().getCode());
        return code == PADVCode.CHANGE;
    }

    public DomainResource getRealmResource() {
        return switch (realm) {
            case MEDICATION, PRESCRIPTION -> {
                if (changedResource != null) {
                    yield changedResource;
                } else if (resource.getResourceType() != ResourceType.Observation) {
                    yield resource;
                }
                yield null;
            }
            default -> resource;
        };
    }

    public Optional<Medication> getMedication() {
        DomainResource domRes = getRealmResource();
        if (domRes == null) {
            return Optional.empty();
        }
        Type medicationRef = switch (domRes.getResourceType()) {
            case MedicationStatement -> ((MedicationStatement) domRes).getMedication();
            case MedicationRequest -> ((MedicationRequest) domRes).getMedication();
            case MedicationDispense -> ((MedicationDispense) domRes).getMedication();
            case MedicationAdministration -> ((MedicationAdministration) domRes).getMedication();
            default -> null;
        };
        assert medicationRef != null;
        return Optional.ofNullable((Medication) ((Reference) medicationRef).getResource());
    }

    public DomainResource getAuthorInfo() {
        return switch (resource.getResourceType()) {
            case MedicationStatement -> (DomainResource) ((MedicationStatement) resource).getInformationSource().getResource();
            case MedicationRequest -> (DomainResource) ((MedicationRequest) resource).getRequester().getResource();
            case MedicationDispense -> (DomainResource) ((MedicationDispense) resource).getPerformerFirstRep().getActor().getResource();
            case MedicationAdministration -> (DomainResource) ((MedicationAdministration) resource).getPerformerFirstRep().getActor().getResource();
            case Observation -> (DomainResource) ((Observation) resource).getPerformerFirstRep().getResource();
            default -> null;
        };
    }

    public List<Annotation> getNotes() {
        List<Annotation> notes = new ArrayList<>();
        notes.addAll(getNotes(changedResource));
        notes.addAll(getNotes(resource));
        return notes;
    }

    private List<Annotation> getNotes(DomainResource resource) {
        if (resource == null) {
            return Collections.emptyList();
        }
        return switch (resource.getResourceType()) {
            case MedicationStatement -> ((MedicationStatement) resource).getNote();
            case MedicationRequest -> ((MedicationRequest) resource).getNote();
            case MedicationDispense -> ((MedicationDispense) resource).getNote();
            case MedicationAdministration -> ((MedicationAdministration) resource).getNote();
            case Observation -> ((Observation) resource).getNote();
            default -> Collections.emptyList();
        };
    }

    public Identifier getDocumentIdentifier() {
        return ((Identifier) parentLink.getExtensionByUrl("externalDocumentId").getValue());
    }

    public Identifier getResourceIdentifier() {
        return ((Identifier) parentLink.getExtensionByUrl("id").getValue());
    }
}
