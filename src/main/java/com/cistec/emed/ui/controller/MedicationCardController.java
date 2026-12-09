package com.cistec.emed.ui.controller;

import com.cistec.emed.model.EmedDocument;
import com.cistec.emed.model.PatientDocPaths;
import com.cistec.emed.service.EMedService;
import com.cistec.emed.service.FileStorageService;
import com.cistec.emed.service.aggregation.MedicationCardAggregator;
import io.quarkiverse.renarde.Controller;
import io.quarkus.logging.Log;
import io.quarkus.qute.CheckedTemplate;
import io.quarkus.qute.TemplateInstance;
import jakarta.inject.Inject;
import jakarta.ws.rs.Path;
import org.hl7.fhir.r4.model.MedicationStatement;
import org.jboss.resteasy.reactive.RestQuery;

import java.io.IOException;
import java.util.List;

public class MedicationCardController extends Controller {
    @Inject
    EMedService eMedService;
    @Inject
    FileStorageService storageService;

    @Inject
    MedicationCardAggregator medicationCardAggregator;

    @CheckedTemplate(basePath = "medication", requireTypeSafeExpressions = false)
    public static class Templates {
        public static native TemplateInstance medicationStatementList(String pid, List<MedicationStatement> medicationStatements);
    }

    @Path("/emed/medication-statements")
    public TemplateInstance medicationStatementList(@RestQuery String pid) throws IOException {
        Log.info("PID=" + pid + ", showing medication card statements");
        PatientDocPaths patientDocPaths = storageService.getPatientDocPaths(pid);
        List<EmedDocument> emedDocuments = eMedService.loadEmedDocuments(pid, patientDocPaths.docPaths());

        List<MedicationStatement> medicationStatements = medicationCardAggregator.aggregateResources(emedDocuments);
        return Templates.medicationStatementList(pid, medicationStatements);
    }

    // TODO: @Path("/emed/medicationcard")
}
