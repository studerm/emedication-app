package com.cistec.emed.ui.util;

import com.cistec.emed.model.DispenseRequest;
import com.cistec.emed.model.Quantity;
import com.cistec.emed.model.history.HistoryRealm;
import com.cistec.emed.model.history.Mutation;
import io.quarkus.qute.TemplateExtension;
import org.apache.commons.lang3.tuple.Pair;
import org.hl7.fhir.r4.model.*;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.List;
import java.util.Objects;

import static com.cistec.emed.service.fhir.EMedFhirHelper.*;

@TemplateExtension
public class ExtensionMethods {

    // TODO: refactor helper methods to get latest/current resource (e.g. latestMedicationStatement, dispenseRequestInfo) > generify

    public static String uiText(LocalDateTime dateTime) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        return formatter.format(dateTime);
    }

    public static String formatDate(Date date) {
        DateFormat formatter = new SimpleDateFormat("yyyy-MM-dd");
        return formatter.format(date);
    }

    // -- CH:EMED specific methods ---

    // TODO: consider merging the med-uiText methods (param to define if coding or text is preferred)

    public static String medicationText(Type medicationRef) {
        Medication medication = (Medication) ((Reference) medicationRef).getResource();
        return medication != null ? uiText(medication) : "?";
    }

    public static String uiText(Medication medication) {
        CodeableConcept codeableConcept = medication.getCode();
        if (codeableConcept.hasText()) {
            return codeableConcept.getText();
        }
        /* TODO: verify if needed (text is without, coding with number of meds)
        if (codeableConcept.hasCoding()) {
            Coding coding = codeableConcept.getCodingFirstRep();
            if (coding.hasDisplay()) {
                return coding.getDisplay();
            }
        } */
        return "?";
    }

    public static String medicationText(List<Mutation> mutationList) {
        for (Mutation mutation : mutationList) {
            if (mutation.isPadvWithChange()) {
                return medicationText(mutation.changedResource());
            }
            if (mutation.getResourceType() != ResourceType.Observation) {
                return medicationText(mutation.resource());
            }
        }
        throw new IllegalStateException("Failed to find medication info in mutation list, first resource with identifier="
                + Objects.requireNonNull(getFirstIdentifier(mutationList.getFirst().resource())).getValue());
    }

    public static String medicationText(DomainResource resource) {
        return switch (resource.getResourceType()) {
            case MedicationStatement -> medicationText(((MedicationStatement) resource).getMedication());
            case MedicationRequest -> medicationText(((MedicationRequest) resource).getMedication());
            case MedicationDispense -> medicationText(((MedicationDispense) resource).getMedication());
            case MedicationAdministration -> medicationText(((MedicationAdministration) resource).getMedication());
            default -> "No medication info found in resource with type=" + resource.getResourceType().name();
        };
    }

    public static String medicationCodingText(Type medicationRef) {
        Medication medication = (Medication) ((Reference) medicationRef).getResource();
        return medication != null ? uiCodingText(medication) : "?";
    }

    public static String uiCodingText(Medication medication) {
        CodeableConcept codeableConcept = medication.getCode();
        if (codeableConcept.hasCoding()) {
            Coding coding = codeableConcept.getCodingFirstRep();
            if (coding.hasDisplay()) {
                return coding.getDisplay();
            }
        }
        return "?";
    }

    public static String medicationCodingText(DomainResource resource) {
        return switch (resource.getResourceType()) {
            case MedicationStatement -> medicationCodingText(((MedicationStatement) resource).getMedication());
            case MedicationRequest -> medicationCodingText(((MedicationRequest) resource).getMedication());
            case MedicationDispense -> medicationCodingText(((MedicationDispense) resource).getMedication());
            case MedicationAdministration -> medicationCodingText(((MedicationAdministration) resource).getMedication());
            default -> "No medication info found in resource with type=" + resource.getResourceType().name();
        };
    }

    public static MedicationStatement latestMedicationStatement(List<Mutation> mutationList) {
        for (Mutation mutation : mutationList) {
            if (mutation.realm() != HistoryRealm.MEDICATION) {
                throw new IllegalArgumentException("MedicationStatement lookup only supported for MEDICATION realm");
            }
            if (mutation.isPadvWithChange()) {
                return (MedicationStatement) mutation.changedResource();
            } else if (mutation.getResourceType() == ResourceType.MedicationStatement) {
                return (MedicationStatement) mutation.resource();
            }
        }
        throw new IllegalStateException("Failed to find MedicationStatement in history");
    }

    public static String informationSourceText(MedicationStatement statement) {
        return authorInfoText((DomainResource) statement.getInformationSource().getResource());
    }

    public static String authorInfoText(DomainResource resource) {
        if (resource == null) {
            return "(missing)";
        }
        return switch (resource.getResourceType()) {
            case PractitionerRole -> {
                PractitionerRole pr = (PractitionerRole) resource;
                yield humanNameText(((Practitioner) pr.getPractitioner().getResource()).getNameFirstRep()) +
                        " (" + ((Organization) pr.getOrganization().getResource()).getName() + ")";
            }
            case Patient -> "Patient: " + humanNameText(((Patient) resource).getNameFirstRep());
            case RelatedPerson -> "Bezugsperson: " + humanNameText(((RelatedPerson) resource).getNameFirstRep());
            default -> "unknown (" + resource.fhirType() + ")";
        };
    }

    public static String humanNameText(HumanName humanName) {
        StringBuilder builder = new StringBuilder();
        if (humanName.hasPrefix()) {
            builder.append(humanName.getPrefix()).append(" ");
        }
        builder.append(humanName.getFamily());
        if (humanName.hasGiven()) {
            builder.append(", ").append(humanName.getGivenAsSingleString());
        }
        return builder.toString();
    }

    public static DispenseRequest dispenseRequestInfo(List<Mutation> mutationList) {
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

    public static Pair<String, Quantity> dispenseDetail(List<Mutation> mutationList) {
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
