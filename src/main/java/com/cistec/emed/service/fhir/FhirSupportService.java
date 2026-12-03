package com.cistec.emed.service.fhir;

import ca.uhn.fhir.context.FhirContext;
import ca.uhn.fhir.parser.IParser;
import jakarta.enterprise.context.ApplicationScoped;
import org.hl7.fhir.instance.model.api.IBaseResource;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.utilities.MimeType;

import java.io.InputStream;

@ApplicationScoped
public class FhirSupportService {
    private final FhirContext fhirContext;

    public FhirSupportService() {
        this.fhirContext = FhirContext.forR4();
    }

    public String getBundleJson(Bundle bundle) {
        IParser parser = fhirContext.newJsonParser().setPrettyPrint(true);
        return parser.encodeResourceToString(bundle);
    }

    public <T extends IBaseResource> T parseResource(String contentType, InputStream inputStream, Class<T> resourceClass) {
        IParser parser = getParser(contentType);
        return parser.parseResource(resourceClass, inputStream);
    }

    public <T extends IBaseResource> T parseJsonResource(String resourceString, Class<T> resourceClass) {
        IParser parser = fhirContext.newJsonParser();
        return parser.parseResource(resourceClass, resourceString);
    }

    private IParser getParser(String contentType) {
        MimeType fhirMimeType = new MimeType(contentType);
        if (!fhirMimeType.isValid()) {
            throw new IllegalArgumentException("invalid content type provided: " + contentType);
        }
        if ("json".equals(fhirMimeType.getExtension())) {
            return fhirContext.newJsonParser();
        } else if ("xml".equals(fhirMimeType.getExtension())) {
            return fhirContext.newXmlParser();
        }
        throw new IllegalArgumentException("no parser available for content type: " + contentType);
    }
}
