package com.cistec.emed.service.aggregation;

import com.cistec.emed.definitions.EmedDocumentType;
import com.cistec.emed.model.EmedDocument;
import com.cistec.emed.model.current.MedicationStatementWrapper;
import com.cistec.emed.model.current.StatementStatus;
import com.cistec.emed.model.fhir.PADVCode;
import com.google.common.collect.Lists;
import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import org.hl7.fhir.r4.model.*;

import java.util.*;
import java.util.stream.Collectors;

import static com.cistec.emed.definitions.ChEmedConst.*;
import static com.cistec.emed.model.current.MedicationStatementWrapper.getKey;
import static com.cistec.emed.service.fhir.EMedFhirHelper.*;

@ApplicationScoped
public class MedicationCardAggregator {

    public List<MedicationStatement> aggregateResources(List<EmedDocument> documents) {
        List<Composition> mtpDocs = filterAndSortByDate(documents, EmedDocumentType.MEDICATION_TREATMENT_PLAN);
        List<Composition> padvDocs = filterAndSortByDate(documents, EmedDocumentType.PHARMACEUTICAL_ADVICE);
        Log.infov("Start aggregation: {0} MTP docs, {1} PADV docs", mtpDocs.size(), padvDocs.size());

        // cache latest medication statement status, map key based on document and resource identifier
        Map<String, MedicationStatementWrapper> medicationStatementMap = new HashMap<>();
        mtpDocs.stream()
                .map(comp -> {
                    MedicationStatement ms = getSingleResource(comp, DOC_SECTION_MTP, MedicationStatement.class);
                    return new MedicationStatementWrapper(StatementStatus.ACTIVE, comp.getIdentifier(), ms);
                })
                .forEach(msw -> medicationStatementMap.put(msw.getKey(), msw));

        for (Composition padv : padvDocs) {
            String padvIdentifierValue = Objects.requireNonNull(getFirstIdentifier(padv)).getValue();
            Observation observation = getSingleResource(padv, DOC_SECTION_PADV, Observation.class);
            PADVCode code = PADVCode.valueOf(observation.getCode().getCodingFirstRep().getCode());
            Log.infov("PADV document {0}: {1} in observation {2}", padvIdentifierValue, code, Objects.requireNonNull(getFirstIdentifier(observation)).getValue());

            Extension relatedMtp = observation.getExtensionByUrl(EXT_URL_MTP);
            if (relatedMtp == null) {
                Log.info("PADV without MTP link (extension), ignoring PADV with identifier=" + padvIdentifierValue);
                continue;
            }

            // lookup current medication statement status
            String statementMapKey = getKey(relatedMtp);
            MedicationStatementWrapper currentStatement = medicationStatementMap.get(statementMapKey);
            if (currentStatement == null) {
                throw new IllegalStateException("Expected resource not found, map key: " + statementMapKey);
            }

            switch (code) {
                case OK ->
                        currentStatement.update(StatementStatus.ACTIVE, observation.hasNote(), observation.getNote());
                case CHANGE -> {
                    Extension changedMS = observation.getExtensionByUrl(EXT_URL_CHANGED_MED_STATEMENT);
                    MedicationStatement medicationStatement = (MedicationStatement) changedMS.castToReference(changedMS.getValue()).getResource();
                    currentStatement.update(medicationStatement);
                }
                case CANCEL ->
                        currentStatement.update(StatementStatus.CANCELLED, observation.hasNote(), observation.getNote());
                case SUSPEND ->
                        currentStatement.update(StatementStatus.SUSPENDED, observation.hasNote(), observation.getNote());
                case REFUSE ->
                        currentStatement.update(StatementStatus.REFUSED, observation.hasNote(), observation.getNote());
                case COMMENT ->
                        currentStatement.updateNotes(observation.hasNote(), observation.getNote());
                default ->
                        throw new IllegalArgumentException("PADV code " + code + " not (yet) supported");
            }
        }

        // keep only active statements, update profile, maybe apply sorting
        List<CanonicalType> updatedProfile = Lists.newArrayList(new CanonicalType(PROFILE_MEDICATION_CARD_MED_STATEMENT));
        List<MedicationStatement> medicationStatements = medicationStatementMap.values().stream()
                .filter(msw -> msw.getStatus() == StatementStatus.ACTIVE)
                .map(msw -> {
                    MedicationStatement ms = msw.getResource();
                    ms.getMeta().setProfile(updatedProfile);
                    return ms;
                })
                .collect(Collectors.toList());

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
}
