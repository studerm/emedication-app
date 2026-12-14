package com.cistec.emed.service.bundle;

import com.cistec.emed.config.FhirConfig;
import org.hl7.fhir.r4.model.*;

import java.util.Date;
import java.util.List;
import java.util.UUID;

import static com.cistec.emed.definitions.ChEmedConst.*;

public class MedicationCard extends BundleBuilder {
    private Patient subject;
    private PractitionerRole author; // simplification: Device, Patient, RelatedPerson not supported
    private List<MedicationStatement> medicationStatements;

    public MedicationCard(FhirConfig config) {
        super(config);
    }

    @Override
    public Bundle build() {
        Identifier identifier = new Identifier()
                .setSystem(IDENTIFIER_SYSTEM_UUID)
                .setValue(UUID.randomUUID().toString());

        // bundle with attributes
        bundle.setId("medication-card_" + System.currentTimeMillis());
        bundle.setType(Bundle.BundleType.DOCUMENT);
        bundle.getMeta().addProfile(PROFILE_MEDICATION_CARD_BUNDLE);
        bundle.setIdentifier(identifier);

        // composition with sections for comments, medication statements and PDF
        composition = initializeComposition(identifier);

        // TODO: add PDF representation section

        Composition.SectionComponent medicationStatementSection = new Composition.SectionComponent();
        medicationStatementSection.setTitle("Medikamentenliste");
        medicationStatementSection.setCode(new CodeableConcept(DOC_SECTION_MEDICATION_STATEMENTS));
        for (MedicationStatement medicationStatement : medicationStatements) {
            medicationStatementSection.addEntry(new Reference(medicationStatement));
        }
        composition.addSection(medicationStatementSection);

        // TODO: annotation section - not sure what to add ...
        Composition.SectionComponent annotationSection = new Composition.SectionComponent();
        annotationSection.setTitle("Kommentar");
        annotationSection.setCode(new CodeableConcept(DOC_SECTION_ANNOTATIONS));
        composition.addSection(annotationSection);

        addAsBundleComponent(composition);
        addToBundle(subject);
        addToBundle(author);
        addMedicationStatementsToBundle(medicationStatements, subject);
        return bundle;
    }

    private Composition initializeComposition(Identifier identifier) {
        Composition composition = new Composition();
        composition.setIdentifier(identifier);
        composition.setId(identifier.getValue());
        composition.getMeta().addProfile(PROFILE_MEDICATION_CARD_COMPOSITION);
        composition.setLanguage("de-CH");
        composition.setStatus(Composition.CompositionStatus.FINAL);
        composition.setType(new CodeableConcept()
                .addCoding(CODING_MEDICATION_CARD_COMPOSITION_LOINC)
                .addCoding(CODING_MEDICATION_CARD_COMPOSITION_SNOMED));
        composition.setSubject(new Reference(subject.getResourceType().name() + "/" + subject.getIdPart())); // "new Reference(subject)" results in a reference using the fullUrl!?
        composition.setDate(new Date());
        composition.addAuthor().setResource(author);
        composition.setTitle("Medikationsplan");
        composition.setConfidentiality(Composition.DocumentConfidentiality.N);
        composition.getConfidentialityElement().addExtension(
                new Extension(EXT_URL_CONFIDENTIALITY_CODE).setValue(new CodeableConcept(CODING_CONFIDENTIALITY_NORMAL)));
        return composition;
    }

    public MedicationCard setSubject(Patient patient) {
        this.subject = patient;
        return this;
    }

    public MedicationCard setAuthor(PractitionerRole practitionerRole) {
        this.author = practitionerRole;
        return this;
    }

    public MedicationCard setMedicationStatements(List<MedicationStatement> medicationStatements) {
        this.medicationStatements = medicationStatements;
        return this;
    }
}
