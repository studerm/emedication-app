package com.cistec.emed.ui.controller;

import com.cistec.emed.definitions.EmedDocumentType;
import com.cistec.emed.model.EmedDocument;
import com.cistec.emed.service.EMedService;
import io.quarkiverse.renarde.Controller;
import io.quarkus.logging.Log;
import io.quarkus.qute.CheckedTemplate;
import io.quarkus.qute.TemplateInstance;
import jakarta.inject.Inject;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import org.hl7.fhir.r4.model.MedicationStatement;
import org.hl7.fhir.r4.model.Patient;
import org.jboss.resteasy.reactive.RestForm;
import org.jboss.resteasy.reactive.multipart.FileUpload;

import java.io.IOException;
import java.util.List;
import java.util.Objects;

import static com.cistec.emed.definitions.ChEmedConst.*;
import static com.cistec.emed.service.fhir.EMedFhirHelper.getResources;

// TODO: fix redirect after post (form submit)
public class DocumentViewController extends Controller {
    @Inject
    EMedService eMedService;

    private static final List<String> VIEWER_SUPPORTED_CONTENT_TYPES = List.of(
            CONTENT_TYPE_FHIR_JSON,
            CONTENT_TYPE_JSON,
            CONTENT_TYPE_FHIR_XML,
            CONTENT_TYPE_XML);
    private static final List<EmedDocumentType> VIEWER_SUPPORTED_DOC_TYPES = List.of(
            EmedDocumentType.MEDICATION_CARD,
            EmedDocumentType.MEDICATION_LIST);

    @CheckedTemplate(basePath = "viewer"/*, requireTypeSafeExpressions = false*/)
    public static class Templates {
        public static native TemplateInstance uploadFormView();
        public static native TemplateInstance medicationCard(String fileName, Patient patient, List<MedicationStatement> medicationStatements);
    }

    @Path("/viewer/upload-form")
    public TemplateInstance documentUploadForm() {
        return Templates.uploadFormView();
    }


    @POST
    @Path("/viewer/upload-document")
    public TemplateInstance uploadDocument(@RestForm FileUpload file) throws IOException {
        Log.info("Uploaded file (name): " + (file != null ? file.fileName() : "?"));

        if (file == null) {
            validation.addError("file", "Keine Datei ausgewählt");
        } else if (!VIEWER_SUPPORTED_CONTENT_TYPES.contains(file.contentType())) {
            validation.addError("file", "Nicht unterstützter Content Type: " + file.contentType());
        }
        if (validationFailed()) {
            return Templates.uploadFormView();
        }

        // load document and validate its type
        EmedDocument document = eMedService.loadEmedDocument("n/a", Objects.requireNonNull(file).filePath(), file.contentType());
        Log.infov("{0} document found, identifier: {1}", document.documentType(), document.identifier().getValue());
        if (!VIEWER_SUPPORTED_DOC_TYPES.contains(document.documentType())) {
            validation.addError("file", "Dokumententyp " + document.documentType() + " nicht unterstützt");
            return Templates.uploadFormView();
        }

        if (document.documentType() == EmedDocumentType.MEDICATION_CARD) {
            Patient patient = (Patient) document.composition().getSubject().getResource();
            List<MedicationStatement> medicationStatements = getResources(List.of(document.composition()), DOC_SECTION_MEDICATION_STATEMENTS, MedicationStatement.class);
            Log.infov("Loaded CARD document with {0} medication statements", medicationStatements.size());
            return Templates.medicationCard(file.fileName(), patient, medicationStatements);
        } else {
            // TODO: support LIST (patient + medications + prescriptions + dispenses - same as for history view)
            throw new IllegalArgumentException("Document type " + document.documentType() + " not yet implemented");
        }
    }
}
