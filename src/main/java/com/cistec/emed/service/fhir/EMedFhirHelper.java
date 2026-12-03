package com.cistec.emed.service.fhir;

import org.hl7.fhir.r4.model.*;

import java.time.LocalDateTime;
import java.time.ZoneId;

public class EMedFhirHelper {

    private EMedFhirHelper() {
        throw new IllegalStateException("Utility class");
    }

    // --- common utility methods ---

    public static Composition getComposition(Bundle bundle/*, String typeCodingSystem, String typeCodingCode*/) {
        return bundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(r -> r.getResourceType() == ResourceType.Composition)
                .map(r -> (Composition) r)
                //.filter(r -> typeCodingSystem.equals(r.getType().getCodingFirstRep().getSystem()))
                //.filter(r -> typeCodingCode.equals(r.getType().getCodingFirstRep().getCode()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Can't find Composition resource in bundle with id: " + bundle.getId()));
    }

    public static String getTypeBySystem(Composition composition, String codingSystem) {
        return composition.getType().getCoding().stream()
                .filter(coding -> codingSystem.equals(coding.getSystem()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Can't find code with system [" + codingSystem + "] in composition with id: " + composition.getId()))
                .getCode();
    }

    public static String toText(Identifier identifier) {
        return identifier != null ? identifier.getSystem() + "|" + identifier.getValue() : "(no-identifier)";
    }

    public static LocalDateTime toLocalDateTime(DateTimeType fhirDateTime) {
        return fhirDateTime.getValue().toInstant()
                .atZone(ZoneId.of("Europe/Zurich"))
                .toLocalDateTime();
    }

    // --- CH:EMED specific utility methods ---

    public static Identifier getFirstIdentifier(Resource resource) {
        return switch (resource.getResourceType()) {
            case Composition -> ((Composition) resource).getIdentifier();
            /*
            case Immunization -> ((Immunization) resource).getIdentifierFirstRep();
            case AllergyIntolerance -> ((AllergyIntolerance) resource).getIdentifierFirstRep();
            case Observation -> ((Observation) resource).getIdentifierFirstRep();
            case Condition -> ((Condition) resource).getIdentifierFirstRep();
            case Practitioner -> ((Practitioner) resource).getIdentifierFirstRep();
            case Organization -> ((Organization) resource).getIdentifierFirstRep();
            case PractitionerRole -> ((PractitionerRole) resource).getIdentifierFirstRep();
            case Medication -> ((Medication) resource).getIdentifierFirstRep();
            case Patient -> ((Patient) resource).getIdentifierFirstRep();
             */
            default -> null;
        };
    }

}
