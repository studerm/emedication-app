package com.cistec.emed.ui.controller;

import com.cistec.emed.config.FhirConfig;
import com.cistec.emed.definitions.MutationType;
import com.cistec.emed.model.EmedDocument;
import com.cistec.emed.model.Mutation;
import com.cistec.emed.model.PatientDocPaths;
import com.cistec.emed.service.EMedService;
import com.cistec.emed.service.FileStorageService;
import com.cistec.emed.service.aggregation.MedicationListAggregator;
import com.cistec.emed.service.bundle.MedicationList;
import com.cistec.emed.service.fhir.FhirSupportService;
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
import java.util.stream.Collectors;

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

    @CheckedTemplate(basePath = "medication", requireTypeSafeExpressions = false)
    public static class Templates {
        public static native TemplateInstance medicationListView(String pid);
    }

    @Path("/emed/medication-list-view")
    public TemplateInstance medicationListView(@NotBlank @RestQuery String pid) throws IOException {
        Log.infov("PID={0}: showing medication list entries", pid);

        // TODO: use aggregated resources or med-list? helpers needed to build history view/s?
        Map<ResourceType, List<? extends DomainResource>> resourceMap = getAggregatedResources(pid);
        Map<String, List<Mutation>> historyMap = buildHistory(resourceMap);
        return Templates.medicationListView(pid);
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

    // TODO: move to separate component
    // NOTE - option 1: iterate aggregated resources ("flat" list, sorted by dateTime would be sufficient)
    private Map<String, List<Mutation>> buildHistory(Map<ResourceType, List<? extends DomainResource>> resourceMap) {
        // TODO: flat list (not map) needed, sorted by dateTime asc => handle all resources (types) in the same loop!!!
        // TODO - variant: aggregator returns resource lists already sorted (easy solution...)
        List<MedicationStatement> medicationStatements = filteredResources(
                resourceMap.get(ResourceType.MedicationStatement), MedicationStatement.class, PROFILE_MEDICATION_LIST_MED_STATEMENT_CHANGED);
        List<MedicationRequest> medicationRequests = filteredResources(
                resourceMap.get(ResourceType.MedicationRequest), MedicationRequest.class, PROFILE_MEDICATION_LIST_MED_REQUEST_CHANGED);
        // TODO: similar for MedicationDispense / MedicationAdministration
        List<Observation> observations = filteredResources(
                resourceMap.get(ResourceType.Observation), Observation.class, "n/a");
        observations.sort(Comparator.comparing(Observation::getIssued));

        // 1. initialize history map with "new" statements etc
        Map<String, List<Mutation>> historyMap = new HashMap<>(); // key = parentDocument link (URL depending on doc type)
        medicationStatements.forEach(ms -> {
            Extension resourceLink = ms.getExtensionByUrl(EXT_URL_MTP);
            List<Mutation> contextHistory = new ArrayList<>();
            contextHistory.add(new Mutation(MutationType.NEW, resourceLink, ms.getResourceType(), ms));
            historyMap.put(toMapKey(resourceLink), contextHistory);
        });
        medicationRequests.forEach(mr -> {
            Extension resourceLink = mr.getExtensionByUrl(EXT_URL_PRE);
            List<Mutation> contextHistory = new ArrayList<>();
            contextHistory.add(new Mutation(MutationType.NEW, resourceLink, mr.getResourceType(), mr));
            historyMap.put(toMapKey(resourceLink), contextHistory);
        });

        // 2. update history map according to PADV resource
        observations.forEach(obs -> {
            if (!obs.hasExtension(EXT_URL_MTP)) {
                Log.infov("Skipping PADV observation without MTP link, identifier={0}", obs.getIdentifierFirstRep().getValue());
                return;
            }
            Extension previousResourceLink = obs.getExtensionByUrl(EXT_URL_MTP);
            List<Mutation> contextHistory = historyMap.remove(toMapKey(previousResourceLink));
            if (contextHistory == null) {
                Identifier docId = (Identifier) previousResourceLink.getExtensionByUrl("externalDocumentId").getValue();
                Identifier resId = (Identifier) previousResourceLink.getExtensionByUrl("id").getValue();
                throw new IllegalStateException("Mutation history not found, previous document=" + docId.getValue() + " / resource=" + resId.getValue());
            }

            // compute mutation, add to list and re-add list to map with updated key
            Extension resourceLink = obs.getExtensionByUrl(EXT_URL_PADV);
            // TODO: implement logic to determine mutation type
            Mutation mutation = new Mutation(MutationType.CHANGED, resourceLink, ResourceType.Observation, obs);
            contextHistory.addFirst(mutation);
            historyMap.put(toMapKey(resourceLink), contextHistory);
        });

        return historyMap;
    }

    private <T> List<T> filteredResources(List<? extends DomainResource> resources, Class<T> type, String ignoredProfile) {
        return resources.stream()
                .filter(res -> !res.getMeta().hasProfile(ignoredProfile))
                .filter(type::isInstance)
                .map(type::cast)
                .collect(Collectors.toList());
    }

    private String toMapKey(Extension parentLink) {
        return parentLink.getUrl() + ">>" +
                ((Identifier) parentLink.getExtensionByUrl("externalDocumentId").getValue()).getValue() + ">>" +
                ((Identifier) parentLink.getExtensionByUrl("id").getValue()).getValue();
    }
}