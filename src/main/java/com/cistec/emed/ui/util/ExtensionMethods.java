package com.cistec.emed.ui.util;

import com.cistec.emed.model.history.HistoryRealm;
import com.cistec.emed.model.history.Mutation;
import io.quarkus.qute.TemplateExtension;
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

    public static String uiText(LocalDateTime dateTime) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        return formatter.format(dateTime);
    }

    public static String formatDate(Date date) {
        DateFormat formatter = new SimpleDateFormat("yyyy-MM-dd");
        return formatter.format(date);
    }

    public static String uiText(Identifier identifier) {
        if (identifier.isEmpty()) {
            return "-";
        }
        return identifier.getSystem() + "|" + identifier.getValue();
    }

    // -- CH:EMED: medication text (medication > codeable concept > text) ---

    public static String medicationText(Medication medication) {
        CodeableConcept codeableConcept = medication.getCode();
        if (codeableConcept.hasText()) {
            return codeableConcept.getText();
        }
        return "?";
    }

    public static String medicationText(Type medicationRef) {
        Medication medication = (Medication) ((Reference) medicationRef).getResource();
        return medication != null ? medicationText(medication) : "?";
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

    // -- CH:EMED: medication coding (medication > codeable concept > coding > display) ---

    public static String medicationCodingDisplay(Medication medication) {
        CodeableConcept codeableConcept = medication.getCode();
        if (codeableConcept.hasCoding()) {
            Coding coding = codeableConcept.getCodingFirstRep();
            if (coding.hasDisplay()) {
                return coding.getDisplay();
            }
        }
        return "?";
    }

    public static String medicationCodingDisplay(Type medicationRef) {
        Medication medication = (Medication) ((Reference) medicationRef).getResource();
        return medication != null ? medicationCodingDisplay(medication) : "?";
    }

    public static String medicationCodingDisplay(DomainResource resource) {
        return switch (resource.getResourceType()) {
            case MedicationStatement -> medicationCodingDisplay(((MedicationStatement) resource).getMedication());
            case MedicationRequest -> medicationCodingDisplay(((MedicationRequest) resource).getMedication());
            case MedicationDispense -> medicationCodingDisplay(((MedicationDispense) resource).getMedication());
            case MedicationAdministration -> medicationCodingDisplay(((MedicationAdministration) resource).getMedication());
            default -> "No medication info found in resource with type=" + resource.getResourceType().name();
        };
    }

    // -- CH:EMED: MedicationStatement related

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

    // -- CH:EMED: author / info-source related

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

}
