package com.cistec.emed.service.history;

import com.cistec.emed.model.history.HistoryRealm;
import com.cistec.emed.model.history.MutationType;
import com.cistec.emed.model.history.Mutation;
import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import org.hl7.fhir.r4.model.*;

import java.util.*;
import java.util.stream.Collectors;

import static com.cistec.emed.definitions.ChEmedConst.*;
import static com.cistec.emed.definitions.ChEmedConst.EXT_URL_DIS;

@ApplicationScoped
public class HistoryCalculator {

    // TODO: return more specific structure (e.g. Doc-Type > List<List<Mutation>>)

    // Calculate the history based on the resourceMap returned by MedicationListAggregator
    public Map<String, List<Mutation>> buildHistoryMap(Map<ResourceType, List<? extends DomainResource>> resourceMap) {
        List<? extends DomainResource> newContextResources = getNewContextResources(resourceMap);
        List<Observation> pharmaceuticalAdvices = getPharmaceuticalAdvicesSorted(resourceMap.get(ResourceType.Observation));

        // 1. initialize history map with "new" statements/requests/dispenses (new "context")
        Map<String, List<Mutation>> historyMap = new HashMap<>(); // key = parentDocument link (URL depending on doc type)
        newContextResources.forEach(res -> {
            Extension resourceLink = res.getExtensionByUrl(getExtensionUrl(res));
            List<Mutation> contextHistory = new ArrayList<>();
            contextHistory.add(new Mutation(getRealm(res), MutationType.NEW, resourceLink, res));
            historyMap.put(toMapKey(resourceLink), contextHistory);
        });

        // 2. update history map according to PADV resource
        pharmaceuticalAdvices.forEach(obs -> {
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
            // TODO: implement logic to determine mutation type
            Mutation previousMutation = contextHistory.getFirst();

            Extension resourceLink = obs.getExtensionByUrl(EXT_URL_PADV);
            Mutation mutation = new Mutation(previousMutation.realm(), MutationType.CHANGED, resourceLink, obs);
            contextHistory.addFirst(mutation);
            historyMap.put(toMapKey(resourceLink), contextHistory);
        });

        return historyMap;
    }
    private List<? extends DomainResource> getNewContextResources(Map<ResourceType, List<? extends DomainResource>> resourceMap) {
        List<DomainResource> resourceList = new ArrayList<>();
        resourceList.addAll(resourceMap.get(ResourceType.MedicationStatement));
        resourceList.addAll(resourceMap.get(ResourceType.MedicationRequest));
        resourceList.addAll(resourceMap.get(ResourceType.MedicationDispense));
        resourceList.addAll(resourceMap.get(ResourceType.MedicationAdministration));

        // remove resources with profiles marking them as changed (PADV related)
        List<String> profilesToFilter = List.of(PROFILE_MEDICATION_LIST_MED_STATEMENT_CHANGED, PROFILE_MEDICATION_LIST_MED_REQUEST_CHANGED);
        return resourceList.stream()
                .filter(r -> {
                    List<String> resourceProfiles = r.getMeta().getProfile().stream().map(CanonicalType::getValue).toList();
                    return Collections.disjoint(profilesToFilter, resourceProfiles);
                })
                .toList();
    }

    private List<Observation> getPharmaceuticalAdvicesSorted(List<? extends DomainResource> resources) {
        List<Observation> observations = (List<Observation>) resources.stream()
                .filter(Observation.class::isInstance)
                .map(Observation.class::cast)
                .collect(Collectors.toList());
        observations.sort(Comparator.comparing(Observation::getIssued));
        return observations;
    }

    private String getExtensionUrl(DomainResource resource) {
        return switch (resource.getResourceType()) {
            case MedicationStatement -> EXT_URL_MTP;
            case MedicationRequest -> EXT_URL_PRE;
            case MedicationDispense, MedicationAdministration -> EXT_URL_DIS;
            default -> throw new IllegalArgumentException("Cannot determine extension URL for resourceType=" + resource.getResourceType().name());
        };
    }

    private HistoryRealm getRealm(DomainResource resource) {
        return switch (resource.getResourceType()) {
            case MedicationStatement -> HistoryRealm.MEDICATION;
            case MedicationRequest -> HistoryRealm.PRESCRIPTION;
            case MedicationDispense, MedicationAdministration -> HistoryRealm.DISPENSE;
            default -> throw new IllegalArgumentException("Cannot determine history realm fhirType=" + resource.getResourceType().name());
        };
    }

    private String toMapKey(Extension parentLink) {
        return parentLink.getUrl() + ">>" +
                ((Identifier) parentLink.getExtensionByUrl("externalDocumentId").getValue()).getValue() + ">>" +
                ((Identifier) parentLink.getExtensionByUrl("id").getValue()).getValue();
    }

}
