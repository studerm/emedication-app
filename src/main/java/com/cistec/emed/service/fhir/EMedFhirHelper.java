package com.cistec.emed.service.fhir;

import com.cistec.emed.model.Quantity;
import com.cistec.emed.model.DispenseRequest;
import com.cistec.emed.model.DosageScheme;
import com.cistec.emed.model.Substitution;
import com.google.common.collect.Lists;
import io.quarkus.logging.Log;
import io.quarkus.qute.TemplateExtension;
import org.hl7.fhir.r4.model.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

import static org.hl7.fhir.r4.model.Timing.EventTiming.*;
import static org.hl7.fhir.r4.model.Timing.EventTiming.NIGHT;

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

    public static String toText(Identifier identifier) {
        return identifier != null ? identifier.getSystem() + "|" + identifier.getValue() : "(no-identifier)";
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

    public static DosageScheme dosageScheme(List<Dosage> dosageList) {
        DosageScheme dosageScheme = new DosageScheme();
        for (Dosage dosage : dosageList) {
            Period period = dosage.getTiming().getRepeat().getBoundsPeriod();
            if (period.hasStart()) {
                dosageScheme.setStartDate(toLocalDate(period.getStartElement()));
            }
            if (period.hasEnd()) {
                dosageScheme.setEndDate(toLocalDate(period.getEndElement()));
            }

            dosageScheme.setPatientInstruction(dosage.getPatientInstruction());
            if (dosage.hasRoute()) {
                Coding route = dosage.getRoute().getCodingFirstRep();
                dosageScheme.setRoute(route.getSystem(), route.getCode());
            }

            org.hl7.fhir.r4.model.Quantity quantity = dosage.getDoseAndRateFirstRep().getDoseQuantity();
            dosageScheme.setUnit(quantity.getSystem(), quantity.getCode()); // e.g. code 732936001 for "Tablet"
            BigDecimal quantityValue = quantity.getValue();
            if (dosage.getTiming().getRepeat().hasWhen(MORN)) {
                dosageScheme.setMorning(quantityValue);
            }
            if (dosage.getTiming().getRepeat().hasWhen(NOON)) {
                dosageScheme.setNoon(quantityValue);
            }
            if (dosage.getTiming().getRepeat().hasWhen(EVE)) {
                dosageScheme.setEvening(quantityValue);
            }
            if (dosage.getTiming().getRepeat().hasWhen(NIGHT)) {
                dosageScheme.setNight(quantityValue);
            }
        }
        return dosageScheme;
    }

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

    public static Quantity dispenseQuantity(org.hl7.fhir.r4.model.Quantity fhirQuantity) {
        Quantity quantity = new Quantity();
        if (!fhirQuantity.isEmpty()) {
            quantity.setValue(fhirQuantity.getValue());
            quantity.setUnit(fhirQuantity.getSystem(), fhirQuantity.getCode());
        }
        return quantity;
    }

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
}
