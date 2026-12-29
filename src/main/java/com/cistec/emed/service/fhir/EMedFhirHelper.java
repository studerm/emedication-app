package com.cistec.emed.service.fhir;

import com.google.common.collect.Lists;
import io.quarkus.logging.Log;
import io.quarkus.qute.TemplateExtension;
import org.hl7.fhir.r4.model.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

@TemplateExtension(namespace = "fhir")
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

    public static Optional<Composition.SectionComponent> findOptionalSectionComponentByCodeAndSystem(List<Composition.SectionComponent> sections, String code, String system) {
        return findSectionComponentsByCodeAndSystem(sections, code, system)
                .stream()
                .findFirst();
    }

    public static List<Composition.SectionComponent> findSectionComponentsByCodeAndSystem(List<Composition.SectionComponent> sections, String code, String system) {
        return sections
                .stream()
                .filter(s -> findCodingByCodeAndSystem(s.getCode(), code, system).isPresent())
                .collect(Collectors.toList());
    }

    public static Optional<Coding> findCodingByCodeAndSystem(CodeableConcept codeableConcept, String code, String system) {
        return codeableConcept
                .getCoding()
                .stream()
                .filter(c -> c.getCode().equalsIgnoreCase(code) && c.getSystem().equalsIgnoreCase(system)).findFirst();
    }

    public static LocalDate toLocalDate(DateTimeType fhirDateTime) {
        return fhirDateTime.getValue().toInstant()
                .atZone(ZoneId.of("Europe/Zurich"))
                .toLocalDate();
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
            case MedicationStatement -> ((MedicationStatement) resource).getIdentifierFirstRep();
            case MedicationRequest -> ((MedicationRequest) resource).getIdentifierFirstRep();
            case MedicationDispense -> ((MedicationDispense) resource).getIdentifierFirstRep();
            case MedicationAdministration -> ((MedicationAdministration) resource).getIdentifierFirstRep();
            case Observation -> ((Observation) resource).getIdentifierFirstRep();
            case Patient -> ((Patient) resource).getIdentifierFirstRep();
            case Organization -> ((Organization) resource).getIdentifierFirstRep();
            case PractitionerRole -> ((PractitionerRole) resource).getIdentifierFirstRep();
            default -> null;
        };
    }

    // SEE vaccination-service: map with reference to originating composition might be useful for later aggregation
    public static <T extends DomainResource> List<T> getResources(List<Composition> compositions, Coding section, Class<T> type) {
        List<T> referencedResources = Lists.newArrayList();
        for (Composition composition : compositions) {
            findOptionalSectionComponentByCodeAndSystem(composition.getSection(), section.getCode(), section.getSystem())
                    .ifPresent(sc -> sc.getEntry().forEach(ref -> {
                        if (type.isInstance(ref.getResource())) {
                            T resource = type.cast(ref.getResource());
                            Log.debugv("getResources: composition={0}, section={1}, resource={2}",
                                    composition.getIdentifier().getValue(), section.getCode(), Objects.requireNonNull(getFirstIdentifier(resource)).getValue());
                            referencedResources.add(resource);
                        }
                    }));
        }
        return referencedResources;
    }

    public static <T extends DomainResource> T getSingleResource(Composition composition, Coding section, Class<T> type) {
        List<T> referencedResources = Lists.newArrayList();
        findOptionalSectionComponentByCodeAndSystem(composition.getSection(), section.getCode(), section.getSystem())
                .ifPresent(sc -> sc.getEntry().forEach(ref -> {
                    if (type.isInstance(ref.getResource())) {
                        T resource = type.cast(ref.getResource());
                        Log.debugv("getResources: composition={0}, section={1}, resource={2}",
                                composition.getIdentifier().getValue(), section.getCode(), Objects.requireNonNull(getFirstIdentifier(resource)).getValue());
                        referencedResources.add(resource);
                    }
                }));
        if (referencedResources.size() != 1) {
            throw new IllegalStateException("Exactly 1 " + type.getSimpleName() + " resource expected, but found " + referencedResources.size());
        }
        return referencedResources.getFirst();
    }
}
