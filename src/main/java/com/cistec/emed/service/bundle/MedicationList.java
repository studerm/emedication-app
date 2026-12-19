package com.cistec.emed.service.bundle;

import com.cistec.emed.config.FhirConfig;
import org.hl7.fhir.r4.model.*;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.cistec.emed.definitions.ChEmedConst.*;

public class MedicationList extends BundleBuilder {
    private Patient subject;
    private Device author; // simplification: Device used to represent a system as author
    private Map<ResourceType, List<? extends DomainResource>> resourceMap;

    private static final List<ResourceType> COMP_RESOURCE_ORDER = List.of(
            ResourceType.MedicationStatement,
            ResourceType.MedicationRequest,
            ResourceType.MedicationDispense,
            ResourceType.MedicationAdministration,
            ResourceType.Observation
    );

    public MedicationList(FhirConfig config) {
        super(config);
    }

    @SuppressWarnings("unchecked")
    @Override
    public Bundle build() {
        Identifier identifier = new Identifier()
                .setSystem(IDENTIFIER_SYSTEM_UUID)
                .setValue(UUID.randomUUID().toString());

        // bundle with attributes
        bundle.setId("medication-list_" + System.currentTimeMillis());
        bundle.setType(Bundle.BundleType.DOCUMENT);
        bundle.getMeta().addProfile(PROFILE_MEDICATION_LIST_BUNDLE);
        bundle.setIdentifier(identifier);

        // composition with sections for comments, medication statements and PDF
        composition = initializeComposition(identifier);

        // TODO: add PDF representation section

        // medication statement, request etc section
        Composition.SectionComponent resourceSection = new Composition.SectionComponent();
        resourceSection.setTitle("Medikamentenliste");
        resourceSection.setCode(new CodeableConcept(DOC_SECTION_MEDICATION_STATEMENTS));
        for (ResourceType resourceType : COMP_RESOURCE_ORDER) {
            resourceMap.get(resourceType)
                    //.forEach(res -> resourceSection.addEntry(new Reference(res)));
                    .forEach(res -> resourceSection.addEntry(toReference(res)));
        }
        composition.addSection(resourceSection);

        // annotation section: not supported

        addAsBundleComponent(composition);
        addToBundle(subject);
        addToBundle(author);
        addMedicationStatementsToBundle((List<MedicationStatement>) resourceMap.get(ResourceType.MedicationStatement), subject);
        addMedicationRequestsToBundle((List<MedicationRequest>) resourceMap.get(ResourceType.MedicationRequest), subject);
        addMedicationDispensesToBundle((List<MedicationDispense>) resourceMap.get(ResourceType.MedicationDispense), subject);
        addMedicationAdministrationsToBundle((List<MedicationAdministration>) resourceMap.get(ResourceType.MedicationAdministration), subject);
        addObservationsToBundle((List<Observation>) resourceMap.get(ResourceType.Observation), subject);
        return bundle;
    }

    private Composition initializeComposition(Identifier identifier) {
        Composition composition = new Composition();
        composition.setIdentifier(identifier);
        composition.setId(identifier.getValue());

        composition.getMeta().addProfile(PROFILE_MEDICATION_LIST_COMPOSITION);
        composition.setLanguage("de-CH");
        composition.setStatus(Composition.CompositionStatus.FINAL);
        composition.setType(new CodeableConcept()
                .addCoding(CODING_MEDICATION_LIST_COMPOSITION_LOINC)
                .addCoding(CODING_MEDICATION_LIST_COMPOSITION_SNOMED));
        composition.setSubject(new Reference(subject.getResourceType().name() + "/" + subject.getIdPart())); // "new Reference(subject)" results in a reference using the fullUrl!?
        composition.setDate(new Date());
        composition.addAuthor().setResource(author);
        composition.setTitle("Medikationsliste");
        composition.setConfidentiality(Composition.DocumentConfidentiality.N);
        composition.getConfidentialityElement().addExtension(
                new Extension(EXT_URL_CONFIDENTIALITY_CODE).setValue(new CodeableConcept(CODING_CONFIDENTIALITY_NORMAL)));
        return composition;
    }

    public MedicationList setSubject(Patient patient) {
        this.subject = patient;
        return this;
    }

    public MedicationList setAuthor(Device device) {
        this.author = device;
        return this;
    }

    public MedicationList setResourceMap(Map<ResourceType, List<? extends DomainResource>> resourceMap) {
        this.resourceMap = resourceMap;
        return this;
    }
}