package com.cistec.emed.service.bundle;

import com.cistec.emed.config.FhirConfig;
import io.quarkus.logging.Log;
import org.hl7.fhir.r4.model.*;

import java.util.*;

import static com.cistec.emed.service.bundle.BundleNarrativeHandling.CLEAR;
import static com.cistec.emed.service.bundle.BundleNarrativeHandling.UPDATE;
import static com.cistec.emed.service.fhir.EMedFhirHelper.getFirstIdentifier;

public abstract class BundleBuilder {

    // protected final NarrativeGenerator narrativeGenerator;
    protected final FhirConfig config;

    // input data
    protected Composition composition;
    // protected VaccinationCompositionModel model;

    // config data
    protected boolean replaceIds = false;
    protected final List<String> replaceIdBlacklist = new ArrayList<>();
    protected BundleNarrativeHandling bundleNarrativeHandling = CLEAR;

    // state
    protected final Map<String, String> addedResourceKeys = new HashMap<>();
    protected final Bundle bundle = new Bundle();

    protected BundleBuilder(/*NarrativeGenerator narrativeGenerator,*/ FhirConfig config) {
        //this.narrativeGenerator = narrativeGenerator;
        this.config = config;
    }

    public abstract Bundle build();

    protected String getResourceKey(Resource resource) {
        Identifier identifier = getFirstIdentifier(resource);
        if (identifier == null || identifier.isEmpty()) {
            return resource.getId();
        }
        return identifier.getSystem() + "|" + identifier.getValue();
    }

    protected Reference toReference(DomainResource resource) {
        return new Reference(resource.getResourceType().name() + "/" + resource.getIdPart());
    }

    protected void addToBundle(Reference reference) {
        Resource referencedResource = (Resource) reference.getResource();
        if (referencedResource == null) {
            // ref.resource missing (possibly optional for certain resources)
            Log.infov("ignoring reference {0} because referenced resource is null", reference);
            return;
        }
        addToBundle(referencedResource);
        reference.setReferenceElement(referencedResource.getIdElement());
    }

    protected void addToBundle(Resource resource) {
        String resourceKey = getResourceKey(resource);

        // handle resource types referencing 0..n other resources
        if (ResourceType.PractitionerRole.equals(resource.getResourceType())) {
            addReferencesResourcesToBundle((PractitionerRole) resource);
        }

        // add resource only if it hasn't been added already
        if (resourceKey != null && addedResourceKeys.containsKey(resourceKey)) {
            Log.debugv("{0} with key={1} ignored as already in bundle", resource.getResourceType().name(), resourceKey);
            // ID overwritten with previously used value to use correct reference
            resource.setId(addedResourceKeys.get(resourceKey));
            return;
        }

        // fix resource ID unless the resource type is blacklisted
        if (replaceIds && !replaceIdBlacklist.contains(resource.getId())) {
            resource.setId(UUID.randomUUID().toString());
        }

        // keep track of already added resource identifiers
        if (resourceKey != null) {
            addedResourceKeys.put(resourceKey, resource.getIdElement().getIdPart());
        }

        // update, clear or ignore existing narratives
        handleNarrative(resource);

        // map resource to BundleEntryComponent and add to bundle
        addAsBundleComponent(resource);
    }

    protected void addReferencesResourcesToBundle(PractitionerRole practitionerRole) {
        addToBundle((Resource) practitionerRole.getPractitioner().getResource());
        addToBundle((Resource) practitionerRole.getOrganization().getResource());
    }

    protected void addAsBundleComponent(Resource resource) {
        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
        bundleEntryComponent.setResource(resource);
        bundleEntryComponent.setFullUrl(config.getResourceBasePath() + resource.getResourceType().name() + "/" + resource.getIdElement().getIdPart());
        bundle.getEntry().add(bundleEntryComponent);
    }

    protected void addMedicationStatementsToBundle(List<MedicationStatement> medicationStatements, Patient patient) {
        for (MedicationStatement medicationStatement : medicationStatements) {
            // subject - update reference
            medicationStatement.setSubject(new Reference("Patient/" + patient.getIdElement().getIdPart()));
            // informationSource
            if (!ResourceType.Patient.equals(((DomainResource) medicationStatement.getInformationSource().getResource()).getResourceType())) {
                addToBundle(medicationStatement.getInformationSource());
            }
            // notes
            // TODO ???: medicationStatement.getNote().forEach(n -> addToBundle(n.getAuthorReference()));

            // update, clear or ignore existing narratives
            handleNarrative(medicationStatement);

            // add immunization resource itself
            addAsBundleComponent(medicationStatement);
        }
    }

    protected void addMedicationRequestsToBundle(List<MedicationRequest> medicationRequests, Patient patient) {
        for (MedicationRequest medicationRequest : medicationRequests) {
            // subject - update reference
            medicationRequest.setSubject(new Reference("Patient/" + patient.getIdElement().getIdPart()));

            // requester
            addToBundle(medicationRequest.getRequester());

            // update, clear or ignore existing narratives
            handleNarrative(medicationRequest);

            // add immunization resource itself
            addAsBundleComponent(medicationRequest);
        }
    }

    protected void addMedicationDispensesToBundle(List<MedicationDispense> medicationDispenses, Patient patient) {
        for (MedicationDispense medicationDispense : medicationDispenses) {
            // subject - update reference
            medicationDispense.setSubject(new Reference("Patient/" + patient.getIdElement().getIdPart()));

            // performer
            addToBundle(medicationDispense.getPerformerFirstRep().getActor());

            // update, clear or ignore existing narratives
            handleNarrative(medicationDispense);

            // add immunization resource itself
            addAsBundleComponent(medicationDispense);
        }
    }

    protected void addMedicationAdministrationsToBundle(List<MedicationAdministration> medicationAdministrations, Patient patient) {
        for (MedicationAdministration medicationAdministration : medicationAdministrations) {
            // subject - update reference
            medicationAdministration.setSubject(new Reference("Patient/" + patient.getIdElement().getIdPart()));

            // performer
            addToBundle(medicationAdministration.getPerformerFirstRep().getActor());

            // update, clear or ignore existing narratives
            handleNarrative(medicationAdministration);

            // add immunization resource itself
            addAsBundleComponent(medicationAdministration);
        }
    }

    protected void addObservationsToBundle(List<Observation> observations, Patient patient) {
        for (Observation observation : observations) {
            // subject - update reference
            observation.setSubject(new Reference("Patient/" + patient.getIdElement().getIdPart()));

            // performer
            if (!ResourceType.Patient.equals(((DomainResource) observation.getPerformerFirstRep().getResource()).getResourceType())) {
                addToBundle(observation.getPerformerFirstRep());
            }

            // update, clear or ignore existing narratives
            handleNarrative(observation);

            // add immunization resource itself
            addAsBundleComponent(observation);
        }
    }

    private void handleNarrative(Resource resource) {
        if (!(resource instanceof DomainResource domainResource)) return;

        if (CLEAR.equals(bundleNarrativeHandling)) {
            domainResource.setText(null);
        } else if (UPDATE.equals(bundleNarrativeHandling)) {
            // TODO - later: domainResource.setText(narrativeGenerator.generateNarrative(domainResource));
        }
    }

}
