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

import static com.cistec.emed.definitions.ChEmedConst.CODING_SYSTEM_SNOMED;
import static com.cistec.emed.definitions.EmedDocumentType.bySnomedCode;
import static com.cistec.emed.service.fhir.EMedFhirHelper.*;

@ApplicationScoped
public class EMedService {
    @Inject
    FhirSupportService supportService;

    public List<EmedDocument> loadEmedDocuments(String pid, List<Path> documentPaths) throws IOException {
        List<EmedDocument> emedDocuments = new ArrayList<>();
        for (Path path : documentPaths) {
            Bundle bundle = loadBundle(path);
            Composition composition = getComposition(bundle);
            String snomedCode = getTypeBySystem(composition, CODING_SYSTEM_SNOMED);
            EmedDocument emedDoc = new EmedDocument(
                    getFirstIdentifier(composition),
                    bySnomedCode(snomedCode),
                    toLocalDateTime(composition.getDateElement()),
                    composition.getStatus().toCode(),
                    composition,
                    path);
            Log.infov("PID={0}: bundle for path={1} contains composition with type={2}", pid, path.toString(), emedDoc.documentType());
            emedDocuments.add(emedDoc);
        }
        return emedDocuments;
    }

    public Bundle loadBundle(Path path) throws IOException {
        try (InputStream is = Files.newInputStream(path)) {
            return supportService.parseResource("application/fhir+json", is, Bundle.class);
        }
    }

    // TODO: private String contentTypeOf(Path path)
}
