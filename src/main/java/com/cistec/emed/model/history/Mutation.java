package com.cistec.emed.model.history;

import com.cistec.emed.model.fhir.PADVCode;
import org.apache.commons.lang3.time.DateUtils;
import org.hl7.fhir.r4.model.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static com.cistec.emed.service.fhir.EMedFhirHelper.toLocalDateTime;

public record Mutation(
        HistoryRealm realm,
        MutationType type,
        Extension parentLink,
        DomainResource resource,
        DomainResource changedResource
) {

    public Identifier getDocumentIdentifier() {
        return ((Identifier) parentLink.getExtensionByUrl("externalDocumentId").getValue());
    }

    public Identifier getResourceIdentifier() {
        return ((Identifier) parentLink.getExtensionByUrl("id").getValue());
    }

    public ResourceType getResourceType() {
        return resource.getResourceType();
    }

    // PADV with type "CHANGE": changedResource set in case of MEDICATION / PRESCRIPTION
    public boolean isPadvWithChange() {
        if (resource.getResourceType() != ResourceType.Observation) {
            return false;
        }
        PADVCode code = PADVCode.valueOf(((Observation) resource).getCode().getCodingFirstRep().getCode());
        return code == PADVCode.CHANGE;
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

    public Medication getMedication() {
        DomainResource realmResource = getRealmResource();
        if (realmResource == null) {
            return null;
        }
        Type medicationRef = switch (realmResource.getResourceType()) {
            case MedicationStatement -> ((MedicationStatement) realmResource).getMedication();
            case MedicationRequest -> ((MedicationRequest) realmResource).getMedication();
            case MedicationDispense -> ((MedicationDispense) realmResource).getMedication();
            case MedicationAdministration -> ((MedicationAdministration) realmResource).getMedication();
            default -> null;
        };
        return medicationRef != null ? (Medication) ((Reference) medicationRef).getResource() : null;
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
}
