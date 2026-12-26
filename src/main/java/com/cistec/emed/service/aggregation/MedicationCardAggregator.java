package com.cistec.emed.service.aggregation;

import com.cistec.emed.definitions.EmedDocumentType;
import com.cistec.emed.model.EmedDocument;
import com.cistec.emed.model.fhir.PADVCode;
import com.google.common.collect.Lists;
import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import org.hl7.fhir.r4.model.*;

import java.util.*;
import java.util.stream.Collectors;

import static com.cistec.emed.definitions.ChEmedConst.*;
import static com.cistec.emed.service.fhir.EMedFhirHelper.*;

@ApplicationScoped
public class MedicationCardAggregator {

    public List<MedicationStatement> aggregateResources(List<EmedDocument> documents) {
        List<Composition> mtpDocs = filterAndSortByDate(documents, EmedDocumentType.MEDICATION_TREATMENT_PLAN);
        List<Composition> padvDocs = filterAndSortByDate(documents, EmedDocumentType.PHARMACEUTICAL_ADVICE);
        Log.infov("Start aggregation: {0} MTP docs, {1} PADV docs", mtpDocs.size(), padvDocs.size());

        List<MedicationStatement> medicationStatements = new ArrayList<>();
        for (Composition padv : padvDocs) {
            String padvIdentifierValue = Objects.requireNonNull(getFirstIdentifier(padv)).getValue();
            Observation observation = getSingleResource(padv, DOC_SECTION_PADV, Observation.class);
            PADVCode code = PADVCode.valueOf(observation.getCode().getCodingFirstRep().getCode());
            Log.infov("PADV document {0}: {1} in observation {2}", padvIdentifierValue, code, Objects.requireNonNull(getFirstIdentifier(observation)).getValue());

            Extension relatedMtp = observation.getExtensionByUrl(EXT_URL_MTP);
            if (relatedMtp == null) {
                Log.info("MTP extension missing, ignoring PADV with identifier=" + padvIdentifierValue);
                continue;
            }

            // remove original composition
            Composition referencedResource = findReferencedResource(mtpDocs, relatedMtp);
            mtpDocs.remove(referencedResource);

            switch (code) {
                case OK -> {
                    // MedicationStatement is valid (re-add)
                    MedicationStatement ms = getSingleResource(referencedResource, DOC_SECTION_MTP, MedicationStatement.class);
                    ms.setStatus(MedicationStatement.MedicationStatementStatus.ACTIVE);
                    medicationStatements.add(ms);
                }
                case CHANGE -> {
                    // MedicationStatement replaced by PADV
                    Extension changedMS = observation.getExtensionByUrl(EXT_URL_CHANGED_MED_STATEMENT);
                    MedicationStatement medicalStatement = (MedicationStatement) changedMS.castToReference(changedMS.getValue()).getResource();
                    medicationStatements.add(medicalStatement);
                }
                case CANCEL -> {
                    // noop: MedicationStatement no longer valid
                }
                case SUSPEND -> {
                    // noop: MedicationStatement not part of current medication
                }
                case REFUSE -> {
                    MedicationStatement ms = getSingleResource(referencedResource, DOC_SECTION_MTP, MedicationStatement.class);
                    ms.setStatus(MedicationStatement.MedicationStatementStatus.ONHOLD); // unclear if correct
                    copyNotes(observation, ms);
                    medicationStatements.add(ms);
                }
                case COMMENT -> {
                    MedicationStatement ms = getSingleResource(referencedResource, DOC_SECTION_MTP, MedicationStatement.class);
                    copyNotes(observation, ms);
                    medicationStatements.add(ms);
                }
                default -> throw new IllegalArgumentException("PADV code " + code + " not (yet) supported");
            }
        }

        // add remaining, unchanged medical statements of MTP documents
        List<MedicationStatement> unchangedMedicalStatements = mtpDocs.stream()
                .map(c -> getSingleResource(c, DOC_SECTION_MTP, MedicationStatement.class))
                .toList();
        medicationStatements.addAll(unchangedMedicalStatements);

        // update profile, maybe apply sorting
        List<CanonicalType> updatedProfile = Lists.newArrayList(new CanonicalType(PROFILE_MEDICATION_CARD_MED_STATEMENT));
        medicationStatements.forEach(ms -> ms.getMeta().setProfile(updatedProfile));

        Log.infov("End of aggregation: {0} medical statements", medicationStatements.size());
        return medicationStatements;
    }

    private List<Composition> filterAndSortByDate(List<EmedDocument> documents, EmedDocumentType expectedType) {
        return documents.stream()
                .filter(doc -> doc.documentType() == expectedType)
                .sorted(Comparator.comparing(EmedDocument::dateTime))
                .map(EmedDocument::composition)
                .collect(Collectors.toList()); // important: modifiable list
    }

    private Composition findReferencedResource(List<Composition> resources, Extension extension) {
        Identifier documentIdentifier = extension.castToIdentifier(extension.getExtensionByUrl("externalDocumentId").getValue());
        Identifier resourceIdentifier = extension.castToIdentifier(extension.getExtensionByUrl("id").getValue());

        Log.debugv("*** trying to remove resource: document={0}, resource={1}", documentIdentifier.getValue(), resourceIdentifier.getValue());
        return resources.stream()
                .filter(c -> {
                    boolean match = documentIdentifier.equalsDeep(c.getIdentifier());
                    Log.debug("* COMPOSITION check for identifier=" + c.getIdentifier().getValue() + " -> " + match);
                    return match;
                })
                .filter(c -> {
                    MedicationStatement ms = getSingleResource(c, DOC_SECTION_MTP, MedicationStatement.class);
                    boolean match = ms.getIdentifier().stream().anyMatch(resourceIdentifier::equalsDeep);
                    Log.debug("* RESOURCE check for identifier=" + resourceIdentifier.getValue() + " -> " + match);
                    return match;
                })
                .findFirst().orElseThrow(() -> new IllegalStateException("Expected resource with identifier " + resourceIdentifier.getValue() + " not found"));
    }

    private void copyNotes(Observation from, MedicationStatement to) {
        if (from.hasNote()) {
            to.getNote().addAll(from.getNote());
        }
    }
}
