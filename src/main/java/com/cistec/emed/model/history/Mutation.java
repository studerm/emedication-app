package com.cistec.emed.model.history;

import org.hl7.fhir.r4.model.DomainResource;
import org.hl7.fhir.r4.model.Extension;
import org.hl7.fhir.r4.model.ResourceType;

public record Mutation(
        HistoryRealm realm,
        MutationType type,
        Extension parentLink,
        DomainResource resource
) {

    public ResourceType getResourceType() {
        return resource.getResourceType();
    }

    // TODO: method to access dateTime (or member var?)
    // TODO: method to get a display name
    // TODO: method to get document/resource identifier from parentLink (externalDocumentId + id)
}
