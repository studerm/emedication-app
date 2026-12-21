package com.cistec.emed.ui.util;

import io.quarkus.qute.TemplateExtension;
import org.hl7.fhir.r4.model.*;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Date;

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

    // -- CH:EMED specific methods ---

    public static String medicationText(MedicationStatement statement) {
        Medication medication = (Medication) ((Reference) statement.getMedication()).getResource();
        return medication != null ? uiText(medication) : "?";
    }

    public static String uiText(Medication medication) {
        CodeableConcept codeableConcept = medication.getCode();
        if (codeableConcept.hasCoding()) {
            Coding coding = codeableConcept.getCodingFirstRep();
            if (coding.hasDisplay()) {
                return coding.getDisplay();
            }
        }
        if (codeableConcept.hasText()) {
            return codeableConcept.getText();
        }
        return "?";
    }

    // TODO: change to use Mutation as param
    public static String uiText(DomainResource resource) {
        return switch (resource.getResourceType()) {
            case MedicationStatement -> medicationText((MedicationStatement) resource);
            // TODO: add missing resource types
            default -> "TO BE IMPLEMENTED: " + resource.getResourceType().name();
        };
    }

    public static String informationSourceText(MedicationStatement statement) {
        Resource isRes = (Resource) statement.getInformationSource().getResource();
        return switch (isRes.getResourceType()) {
            case PractitionerRole -> {
                PractitionerRole pr = (PractitionerRole) isRes;
                yield humanNameText(((Practitioner) pr.getPractitioner().getResource()).getNameFirstRep()) +
                        " (" + ((Organization) pr.getOrganization().getResource()).getName() + ")";
            }
            case Patient -> "PAT";
            case RelatedPerson -> "RELP";
            default -> "unknown (" + isRes.fhirType() + ")";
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
