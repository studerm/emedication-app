package com.cistec.emed.service.history;

import com.cistec.emed.model.EmedDocument;
import com.cistec.emed.model.fhir.PADVCode;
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
import static com.cistec.emed.definitions.EmedDocumentType.MEDICATION_LIST;
import static com.cistec.emed.service.fhir.EMedFhirHelper.getResources;

@ApplicationScoped
public class HistoryCalculator {

    // Calculate the history based on a Medication LIST document (Composition)
    public Map<HistoryRealm, List<List<Mutation>>> calculateForMedicationList(EmedDocument document) {
        if (document.documentType() != MEDICATION_LIST) {
            throw new IllegalArgumentException("Cannot calculate medication history for document with type=" + document.documentType());
        }

        // extract resource map (lists of resources, grouped by resource type)
        Map<ResourceType, List<? extends DomainResource>> resourcesByType = new HashMap<>(
                getResources(List.of(document.composition()), DOC_SECTION_MEDICATION_STATEMENTS, DomainResource.class)
                        .stream()
                    .collect(Collectors.groupingBy(DomainResource::getResourceType)));
        return calculateForResourcesMap(resourcesByType);
    }

    // Calculate the history based on the resourceMap returned by MedicationListAggregator
    public Map<HistoryRealm, List<List<Mutation>>> calculateForResourcesMap(Map<ResourceType, List<? extends DomainResource>> resourceMap) {
        List<? extends DomainResource> newContextResources = getNewContextResources(resourceMap);
        List<Observation> pharmaceuticalAdvices = getPharmaceuticalAdvicesSorted(resourceMap.get(ResourceType.Observation));

        // initialize history map with "new" statements/requests/dispenses (new "context")
        Map<String, List<Mutation>> historyMap = new HashMap<>(); // key = parentDocument link (URL depending on doc type)
        newContextResources.forEach(res -> {
            Extension resourceLink = res.getExtensionByUrl(getExtensionUrl(res));
            /* Log.infov("* ADDING NEW RESOURCE: docId={0}, resId={1}",
                    ((Identifier) resourceLink.getExtensionByUrl("externalDocumentId").getValue()).getValue(),
                    ((Identifier) resourceLink.getExtensionByUrl("id").getValue()).getValue()); */
            List<Mutation> contextHistory = new ArrayList<>();
            contextHistory.add(new Mutation(getRealm(res), MutationType.NEW, resourceLink, res, null));
            historyMap.put(toMapKey(resourceLink), contextHistory);
        });

        // update history map according to PADV resource
        pharmaceuticalAdvices.forEach(obs -> {
            Extension resourceLink = getReferencedResourceLink(obs);
            /* Log.infov("* PROCESSING PADV RESOURCE: referencing docId={0}, resId={1}",
                    ((Identifier) resourceLink.getExtensionByUrl("externalDocumentId").getValue()).getValue(),
                    ((Identifier) resourceLink.getExtensionByUrl("id").getValue()).getValue()); */
            if (resourceLink == null) {
                Log.infov("Skipping PADV observation without link to previous resource, identifier={0}", obs.getIdentifierFirstRep().getValue());
                return;
            }

            // retrieve context history referenced by PADV
            List<Mutation> contextHistory = historyMap.get(toMapKey(resourceLink));
            if (contextHistory == null) {
                Identifier docId = (Identifier) resourceLink.getExtensionByUrl("externalDocumentId").getValue();
                Identifier resId = (Identifier) resourceLink.getExtensionByUrl("id").getValue();
                throw new IllegalStateException("Mutation history not found, previous document=" + docId.getValue() + " / resource=" + resId.getValue());
            }

            // compute mutation, add to context history and re-add list to map with key (= PADV reference)
            DomainResource changedResource = getChangedResource(obs);
            Mutation previousMutation = contextHistory.getFirst();
            MutationType mutationType = switch (PADVCode.valueOf(obs.getCode().getCodingFirstRep().getCode())) {
                case OK -> MutationType.CONFIRMED;
                case CANCEL -> MutationType.CANCELLED;
                case SUSPEND -> MutationType.SUSPENDED;
                case REFUSE -> MutationType.REFUSED;
                case COMMENT -> MutationType.COMMENTED;
                default -> MutationType.CHANGED;
            };

            Mutation mutation = new Mutation(previousMutation.realm(), mutationType, resourceLink, obs, changedResource);
            contextHistory.addFirst(mutation);
        });

        return groupByRealm(historyMap);
    }

    private Map<HistoryRealm, List<List<Mutation>>> groupByRealm(Map<String, List<Mutation>> historyMap) {
        Map<HistoryRealm, List<List<Mutation>>> groupedHistoryLists = new HashMap<>();
        groupedHistoryLists.put(HistoryRealm.MEDICATION, new ArrayList<>());
        groupedHistoryLists.put(HistoryRealm.PRESCRIPTION, new ArrayList<>());
        groupedHistoryLists.put(HistoryRealm.DISPENSE, new ArrayList<>());

        historyMap.values().forEach(l ->
            groupedHistoryLists.get(l.getFirst().realm()).add(l)
        );
        return groupedHistoryLists;
    }

    private List<? extends DomainResource> getNewContextResources(Map<ResourceType, List<? extends DomainResource>> resourceMap) {
        List<DomainResource> resourceList = new ArrayList<>();
        resourceList.addAll(resourceMap.getOrDefault(ResourceType.MedicationStatement, new ArrayList<>()));
        resourceList.addAll(resourceMap.getOrDefault(ResourceType.MedicationRequest, new ArrayList<>()));
        resourceList.addAll(resourceMap.getOrDefault(ResourceType.MedicationDispense, new ArrayList<>()));
        resourceList.addAll(resourceMap.getOrDefault(ResourceType.MedicationAdministration, new ArrayList<>()));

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
        return resources.stream()
                .filter(Observation.class::isInstance)
                .map(Observation.class::cast)
                .sorted(Comparator.comparing(Observation::getIssued))
                .collect(Collectors.toList());
    }

    private String getExtensionUrl(DomainResource resource) {
        return switch (resource.getResourceType()) {
            case MedicationStatement -> EXT_URL_MTP;
            case MedicationRequest -> EXT_URL_PRE;
            case MedicationDispense, MedicationAdministration -> EXT_URL_DIS;
            default -> throw new IllegalArgumentException("Cannot determine extension URL for resourceType=" + resource.getResourceType().name());
        };
    }

    private Extension getReferencedResourceLink(Observation observation) {
        if (observation.hasExtension(EXT_URL_MTP)) {
            return observation.getExtensionByUrl(EXT_URL_MTP);
        } else if (observation.hasExtension(EXT_URL_PRE)) {
            return observation.getExtensionByUrl(EXT_URL_PRE);
        } else if (observation.hasExtension(EXT_URL_DIS)) {
            return observation.getExtensionByUrl(EXT_URL_DIS);
        }
        return null;
    }

    private HistoryRealm getRealm(DomainResource resource) {
        return switch (resource.getResourceType()) {
            case MedicationStatement -> HistoryRealm.MEDICATION;
            case MedicationRequest -> HistoryRealm.PRESCRIPTION;
            case MedicationDispense, MedicationAdministration -> HistoryRealm.DISPENSE;
            default -> throw new IllegalArgumentException("Cannot determine history realm fhirType=" + resource.getResourceType().name());
        };
    }

    private DomainResource getChangedResource(Observation padv) {
        if (padv.hasExtension(EXT_URL_CHANGED_MED_STATEMENT)) {
            Extension changedResourceLink = padv.getExtensionByUrl(EXT_URL_CHANGED_MED_STATEMENT);
            return (DomainResource) ((Reference) changedResourceLink.getValue()).getResource();
        } else if (padv.hasExtension(EXT_URL_CHANGED_MED_REQUEST)) {
            Extension changedResourceLink = padv.getExtensionByUrl(EXT_URL_CHANGED_MED_REQUEST);
            return (DomainResource) ((Reference) changedResourceLink.getValue()).getResource();
        }
        return null;
    }

    private String toMapKey(Extension parentLink) {
        return parentLink.getUrl() + ">>" +
                ((Identifier) parentLink.getExtensionByUrl("externalDocumentId").getValue()).getValue() + ">>" +
                ((Identifier) parentLink.getExtensionByUrl("id").getValue()).getValue();
    }

}
