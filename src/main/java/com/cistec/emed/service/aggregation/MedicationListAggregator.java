package com.cistec.emed.service.aggregation;

import com.cistec.emed.model.EmedDocument;
import com.google.common.collect.Lists;
import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import org.hl7.fhir.r4.model.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static com.cistec.emed.definitions.ChEmedConst.*;
import static com.cistec.emed.service.fhir.EMedFhirHelper.getResources;

@ApplicationScoped
public class MedicationListAggregator {
    // TODO: annotation section for different compositions to be processed (probably not)?

    public Map<ResourceType, List<? extends DomainResource>> aggregateResources(List<EmedDocument> documents) {
        List<MedicationStatement> medicationStatements = new ArrayList<>();
        List<MedicationRequest> medicationRequests = new ArrayList<>();
        List<MedicationDispense> medicationDispenses = new ArrayList<>();
        List<MedicationAdministration> medicationAdministrations = new ArrayList<>();
        List<Observation> observations = new ArrayList<>();

        Log.infov("Start aggregation for medication LIST based on {0} docs", documents.size());
        for (EmedDocument document : documents) {
            switch (document.documentType()) {
                case MEDICATION_TREATMENT_PLAN ->
                    addMedicationStatement(medicationStatements, document);
                case PHARMACEUTICAL_ADVICE ->
                    addObservationsAndChangedResources(observations, medicationStatements, medicationRequests, document);
                case MEDICATION_PRESCRIPTION ->
                    addMedicationRequests(medicationRequests, document);
                case MEDICATION_DISPENSE -> {
                    addMedicationDispenses(medicationDispenses, document);
                    addMedicationAdministrations(medicationAdministrations, document);
                }
                default -> Log.infov("Ignoring {0} document with identifier={1}", document.documentType(), document.identifier().getValue());
            }
        }

        return Map.of(
                ResourceType.MedicationStatement, medicationStatements,
                ResourceType.MedicationRequest, medicationRequests,
                ResourceType.MedicationDispense, medicationDispenses,
                ResourceType.MedicationAdministration, medicationAdministrations,
                ResourceType.Observation, observations
        );
    }

    private void addMedicationStatement(List<MedicationStatement> results, EmedDocument source) {
        getResources(List.of(source.composition()), DOC_SECTION_MTP, MedicationStatement.class)
                .forEach(stat -> {
                    updateForListDoc(stat, PROFILE_MEDICATION_LIST_MED_STATEMENT, EXT_URL_MTP, source.identifier(), stat.getIdentifierFirstRep());
                    results.add(stat);
                });
    }

    private void addMedicationRequests(List<MedicationRequest> results, EmedDocument source) {
        getResources(List.of(source.composition()), DOC_SECTION_PRE, MedicationRequest.class)
                .forEach(req -> {
                    updateForListDoc(req, PROFILE_MEDICATION_LIST_MED_REQUEST, EXT_URL_PRE, source.identifier(), req.getIdentifierFirstRep());
                    results.add(req);
                });
    }

    private void addMedicationDispenses(List<MedicationDispense> results, EmedDocument source) {
        getResources(List.of(source.composition()), DOC_SECTION_DIS, MedicationDispense.class)
                .forEach(dis -> {
                    updateForListDoc(dis, PROFILE_MEDICATION_LIST_MED_DISPENSE, EXT_URL_DIS, source.identifier(), dis.getIdentifierFirstRep());
                    results.add(dis);
                });
    }

    private void addMedicationAdministrations(List<MedicationAdministration> results, EmedDocument source) {
        getResources(List.of(source.composition()), DOC_SECTION_DIS, MedicationAdministration.class)
                .forEach(adm -> {
                    updateForListDoc(adm, PROFILE_MEDICATION_LIST_MED_ADMINISTRATION, EXT_URL_DIS, source.identifier(), adm.getIdentifierFirstRep());
                    results.add(adm);
                });
    }

    // TODO: generic method to update profile and parent link

    private void addObservationsAndChangedResources(List<Observation> observations, List<MedicationStatement> statements,
                                                    List<MedicationRequest> requests, EmedDocument source) {
        getResources(List.of(source.composition()), DOC_SECTION_PADV, Observation.class)
                .forEach(obs -> {
                    updateForListDoc(obs, PROFILE_MEDICATION_LIST_OBSERVATION, EXT_URL_PADV, source.identifier(), obs.getIdentifierFirstRep());
                    observations.add(obs);

                    // add referenced (changed) medication statement
                    Extension changedMedStatExt = obs.getExtensionByUrl(EXT_URL_CHANGED_MED_STATEMENT);
                    if (changedMedStatExt != null) {
                        MedicationStatement changedMedicationStatement = (MedicationStatement) changedMedStatExt.castToReference(changedMedStatExt.getValue()).getResource();
                        updateForListDoc(changedMedicationStatement, PROFILE_MEDICATION_LIST_MED_STATEMENT_CHANGED, EXT_URL_PADV, source.identifier(), changedMedicationStatement.getIdentifierFirstRep());
                        statements.add(changedMedicationStatement);
                    }

                    // add referenced (changed) medication request
                    Extension changedMedReqExt = obs.getExtensionByUrl(EXT_URL_CHANGED_MED_REQUEST);
                    if (changedMedReqExt != null) {
                        MedicationRequest changedMedicationRequest = (MedicationRequest) changedMedReqExt.castToReference(changedMedReqExt.getValue()).getResource();
                        updateForListDoc(changedMedicationRequest, PROFILE_MEDICATION_LIST_MED_REQUEST_CHANGED, EXT_URL_PADV, source.identifier(), changedMedicationRequest.getIdentifierFirstRep());
                        requests.add(changedMedicationRequest);
                    }
                });
    }

    private void updateForListDoc(DomainResource resource, String profile, String targetResourceUrl, Identifier resourceId, Identifier documentId) {
        // set profile for usage in LIST
        resource.getMeta().setProfile(Lists.newArrayList(new CanonicalType(profile)));

        // add extension referencing the parent (source) document
        Extension parentDocumentLink = new Extension(targetResourceUrl);
        parentDocumentLink.addExtension("id", resourceId);
        parentDocumentLink.addExtension("externalDocumentId", documentId);
        resource.getExtension().add(parentDocumentLink);
    }
}
