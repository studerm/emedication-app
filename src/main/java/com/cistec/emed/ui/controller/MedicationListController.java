package com.cistec.emed.ui.controller;

import com.cistec.emed.config.FhirConfig;
import com.cistec.emed.model.EmedDocument;
import com.cistec.emed.model.history.HistoryRealm;
import com.cistec.emed.model.history.Mutation;
import com.cistec.emed.model.PatientDocPaths;
import com.cistec.emed.service.EMedService;
import com.cistec.emed.service.FileStorageService;
import com.cistec.emed.service.aggregation.MedicationListAggregator;
import com.cistec.emed.service.bundle.MedicationList;
import com.cistec.emed.service.fhir.FhirSupportService;
import com.cistec.emed.service.history.HistoryCalculator;
import io.quarkiverse.renarde.Controller;
import io.quarkus.logging.Log;
import io.quarkus.qute.CheckedTemplate;
import io.quarkus.qute.TemplateInstance;
import jakarta.inject.Inject;
import jakarta.validation.constraints.NotBlank;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Response;
import org.hl7.fhir.r4.model.*;
import org.jboss.resteasy.reactive.RestQuery;

import java.io.IOException;
import java.util.*;

import static com.cistec.emed.definitions.ChEmedConst.*;

public class MedicationListController extends Controller {
    @Inject
    EMedService eMedService;
    @Inject
    FileStorageService storageService;
    @Inject
    FhirSupportService fhirSupportService;
    @Inject
    FhirConfig fhirConfig;
    @Inject
    MedicationListAggregator medicationListAggregator;
    @Inject
    HistoryCalculator historyCalculator;

    @CheckedTemplate(basePath = "medication", requireTypeSafeExpressions = false)
    public static class Templates {
        public static native TemplateInstance medicationHistoryView(String pid,
                                                                 List<List<Mutation>> medications,
                                                                 List<List<Mutation>> prescriptions,
                                                                 List<List<Mutation>> dispenses);
    }

    @Path("/emed/medication-history-view")
    public TemplateInstance medicationHistoryView(@NotBlank @RestQuery String pid) throws IOException {
        Log.infov("PID={0}: showing medication list entries", pid);

        Map<ResourceType, List<? extends DomainResource>> resourceMap = getAggregatedResources(pid);
        Map<HistoryRealm, List<List<Mutation>>> historyMap = historyCalculator.buildHistoryMap(resourceMap);
        return Templates.medicationHistoryView(pid,
                sortedLists(historyMap, HistoryRealm.MEDICATION),
                sortedLists(historyMap, HistoryRealm.PRESCRIPTION),
                sortedLists(historyMap, HistoryRealm.DISPENSE));

    }

    @Path("/emed/medicationlist")
    @Produces(value = "application/fhir+json")
    public Response createMedicationList(@NotBlank @RestQuery String pid, @RestQuery boolean download) throws IOException {
        Log.infov("PID={0}: Downloading medication LIST (FHIR Json)", pid);
        Map<ResourceType, List<? extends DomainResource>> resourceMap = getAggregatedResources(pid);
        Patient patient = (Patient) ((MedicationStatement) resourceMap.get(ResourceType.MedicationStatement).getFirst()).getSubject().getResource();
        Bundle medicationList = new MedicationList(fhirConfig)
                .setSubject(patient)
                .setAuthor(AGGREGATOR_SYSTEM_NAME)
                .setResourceMap(resourceMap)
                .build();
        String bundleJson = fhirSupportService.getBundleJson(medicationList);
        if (download) {
            String contentDispositionValue = "attachment; filename=\"medication-list_" + pid + "_" + System.currentTimeMillis() + ".json\"";
            return Response.ok(bundleJson)
                    .header("Content-Disposition", contentDispositionValue)
                    .build();
        }
        return Response.ok(bundleJson).build();
    }

    private Map<ResourceType, List<? extends DomainResource>> getAggregatedResources(String pid) throws IOException {
        PatientDocPaths patientDocPaths = storageService.getPatientDocPaths(pid);
        List<EmedDocument> emedDocuments = eMedService.loadEmedDocuments(pid, patientDocPaths.docPaths());
        return medicationListAggregator.aggregateResources(emedDocuments);
    }

    private List<List<Mutation>> sortedLists(Map<HistoryRealm, List<List<Mutation>>> historyMap, HistoryRealm realm) {
        List<List<Mutation>> mutationList = historyMap.get(realm);
        mutationList.sort(Comparator.comparing(this::getLatestMedicationName));
        return mutationList;
    }

    private String getLatestMedicationName(List<Mutation> mutationList) {
        Medication medication = mutationList.stream()
                .map(Mutation::getMedication)
                .filter(Objects::nonNull)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Failed to find medication info in history list"));

        CodeableConcept medicationCode = medication.getCode();
        return medicationCode.hasText() ? medicationCode.getText() : medicationCode.getCodingFirstRep().getDisplay();
    }
}