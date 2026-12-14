package com.cistec.emed.ui.controller;

import com.cistec.emed.config.FhirConfig;
import com.cistec.emed.model.EmedDocument;
import com.cistec.emed.model.PatientDocPaths;
import com.cistec.emed.repository.HealthcareProviderRepository;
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
import java.util.List;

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
    HealthcareProviderRepository healthcareProviderRepository;

    @Inject
    MedicationCardAggregator medicationCardAggregator;

    @CheckedTemplate(basePath = "medication", requireTypeSafeExpressions = false)
    public static class Templates {
        public static native TemplateInstance medicationStatementList(String pid, List<MedicationStatement> medicationStatements);
    }

    @Path("/emed/medication-statements")
    public TemplateInstance medicationStatementList(@NotBlank @RestQuery String pid) throws IOException {
        Log.infov("PID={0}: showing medication card statements", pid);
        List<MedicationStatement> medicationStatements = getMedicationStatementsFor(pid);
        return Templates.medicationStatementList(pid, medicationStatements);
    }

    @Path("/emed/medicationcard")
    @Produces(value = "application/fhir+json")
    public Response createMedicationCard(@NotBlank @RestQuery String pid, @RestQuery boolean download) throws IOException {
        Log.infov("PID={0}: Downloading medication card (FHIR Json)", pid);
        List<MedicationStatement> medicationStatements = getMedicationStatementsFor(pid);
        Bundle medicationCard = new MedicationCard(fhirConfig)
                .setSubject((Patient) medicationStatements.getFirst().getSubject().getResource())
                .setAuthor(healthcareProviderRepository.getActivePractitioner())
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
}
