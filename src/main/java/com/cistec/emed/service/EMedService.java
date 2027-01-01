package com.cistec.emed.service;

import com.cistec.emed.model.EmedDocument;
import com.cistec.emed.service.fhir.FhirSupportService;
import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Composition;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static com.cistec.emed.definitions.ChEmedConst.*;
import static com.cistec.emed.definitions.EmedDocumentType.bySnomedCode;
import static com.cistec.emed.service.fhir.EMedFhirHelper.*;

@ApplicationScoped
public class EMedService {
    @Inject
    FhirSupportService supportService;

    public List<EmedDocument> loadEmedDocuments(String pid, List<Path> documentPaths) throws IOException {
        List<EmedDocument> emedDocuments = new ArrayList<>();
        for (Path path : documentPaths) {
            emedDocuments.add(loadEmedDocument(pid, path, null));
        }
        return emedDocuments;
    }

    public EmedDocument loadEmedDocument(String pid, Path path, String contentType) throws IOException {
        if (contentType == null) {
            contentType = getContentTypeFromFilename(path);
        }
        Bundle bundle = loadBundle(path, contentType);

        Composition composition = getComposition(bundle);
        String snomedCode = getTypeBySystem(composition, CODING_SYSTEM_SNOMED);
        EmedDocument emedDoc = new EmedDocument(
                getFirstIdentifier(composition),
                bySnomedCode(snomedCode),
                toLocalDateTime(composition.getDateElement()),
                composition.getStatus().toCode(),
                composition,
                path);
        Log.debugv("PID={0}: bundle for path={1} contains composition with type={2}", pid, path.toString(), emedDoc.documentType());
        return emedDoc;
    }

    public Bundle loadBundle(Path path, String contentType) throws IOException {
        if (contentType == null) {
            contentType = getContentTypeFromFilename(path);
        }
        try (InputStream is = Files.newInputStream(path)) {
            return supportService.parseResource(contentType, is, Bundle.class);
        }
    }

    public String loadBundleAsJson(Path path, String contentType) throws IOException {
        Bundle bundle = loadBundle(path, contentType);
        return supportService.getBundleJson(bundle);
    }

    private String getContentTypeFromFilename(Path path) {
        String fileName = path.getFileName().toString().toLowerCase();
        if (fileName.endsWith(".json")) {
            return CONTENT_TYPE_FHIR_JSON;
        } else if (fileName.endsWith(".xml")) {
            return CONTENT_TYPE_FHIR_XML;
        }
        throw new IllegalArgumentException("Can't determine content type based on filename: " + fileName);
    }
}
