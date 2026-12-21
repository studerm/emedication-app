package com.cistec.emed.model;

import com.cistec.emed.definitions.MutationType;
import org.hl7.fhir.r4.model.DomainResource;
import org.hl7.fhir.r4.model.Extension;
import org.hl7.fhir.r4.model.ResourceType;

public record Mutation(
        MutationType type,
        Extension parentLink,
        ResourceType resourceType,
        DomainResource resource
) {

    // TODO: method to access dateTime (or member var?)
    // TODO: method to get a display name
    // TODO: method to get document/resource identifier from parentLink (externalDocumentId + id)
}
