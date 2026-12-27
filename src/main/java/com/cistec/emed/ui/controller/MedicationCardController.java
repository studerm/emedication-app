package com.cistec.emed.ui.controller;

import com.cistec.emed.config.FhirConfig;
import com.cistec.emed.model.EmedDocument;
import com.cistec.emed.model.PatientDocPaths;
import com.cistec.emed.service.EMedService;
import com.cistec.emed.service.FileStorageService;
import com.cistec.emed.service.aggregation.MedicationCardAggregator;
import com.cistec.emed.service.bundle.MedicationCard;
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
import java.util.Comparator;
import java.util.List;

import static com.cistec.emed.definitions.ChEmedConst.AGGREGATOR_SYSTEM_NAME;

public class MedicationCardController extends Controller {
    @Inject
    EMedService eMedService;
    @Inject
    FileStorageService storageService;
    @Inject
    FhirSupportService fhirSupportService;
    @Inject
    FhirConfig fhirConfig;

    @Inject
    MedicationCardAggregator medicationCardAggregator;

    @CheckedTemplate(basePath = "medication", requireTypeSafeExpressions = false)
    public static class Templates {
        public static native TemplateInstance medicationCardView(String pid, List<MedicationStatement> medicationStatements);
        public static native TemplateInstance medicationCardView2(String pid, List<MedicationStatement> medicationStatements);
    }

    @Path("/emed/medication-card-view")
    public TemplateInstance medicationCardView(@NotBlank @RestQuery String pid) throws IOException {
        Log.infov("PID={0}: showing medication card statements", pid);
        List<MedicationStatement> medicationStatements = getMedicationStatementsFor(pid);
        medicationStatements.sort(Comparator.comparing(this::getMedicationName));
        return Templates.medicationCardView(pid, medicationStatements);
    }

    @Path("/emed/medication-card-view-2")
    public TemplateInstance medicationCardView2(@NotBlank @RestQuery String pid) throws IOException {
        Log.infov("PID={0}: showing medication card statements", pid);
        List<MedicationStatement> medicationStatements = getMedicationStatementsFor(pid);
        medicationStatements.sort(Comparator.comparing(this::getMedicationName));
        return Templates.medicationCardView2(pid, medicationStatements);
    }

    @Path("/emed/medicationcard")
    @Produces(value = "application/fhir+json")
    public Response createMedicationCard(@NotBlank @RestQuery String pid, @RestQuery boolean download) throws IOException {
        Log.infov("PID={0}: Downloading medication card (FHIR Json)", pid);
        List<MedicationStatement> medicationStatements = getMedicationStatementsFor(pid);
        Bundle medicationCard = new MedicationCard(fhirConfig)
                .setSubject((Patient) medicationStatements.getFirst().getSubject().getResource())
                .setAuthor(AGGREGATOR_SYSTEM_NAME)
                .setMedicationStatements(medicationStatements)
                .build();
        String bundleJson = fhirSupportService.getBundleJson(medicationCard);
        if (download) {
            String contentDispositionValue = "attachment; filename=\"medication-card_" + pid + "_" + System.currentTimeMillis() + ".json\"";
            return Response.ok(bundleJson)
                    .header("Content-Disposition", contentDispositionValue)
                    .build();
        }
        return Response.ok(bundleJson).build();
    }

    private List<MedicationStatement> getMedicationStatementsFor(String pid) throws IOException {
        PatientDocPaths patientDocPaths = storageService.getPatientDocPaths(pid);
        List<EmedDocument> emedDocuments = eMedService.loadEmedDocuments(pid, patientDocPaths.docPaths());
        return medicationCardAggregator.aggregateResources(emedDocuments);
    }

    private String getMedicationName(MedicationStatement medicationStatement) {
        CodeableConcept medicationCode = ((Medication) medicationStatement.getMedicationReference().getResource()).getCode();
        return medicationCode.hasText() ? medicationCode.getText() : medicationCode.getCodingFirstRep().getDisplay();
    }
}
