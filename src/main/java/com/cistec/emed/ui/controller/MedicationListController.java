package com.cistec.emed.ui.controller;

import com.cistec.emed.model.EmedDocument;
import com.cistec.emed.model.PatientDocPaths;
import com.cistec.emed.service.EMedService;
import com.cistec.emed.service.FileStorageService;
import com.cistec.emed.service.aggregation.MedicationListAggregator;
import io.quarkiverse.renarde.Controller;
import io.quarkus.logging.Log;
import io.quarkus.qute.CheckedTemplate;
import io.quarkus.qute.TemplateInstance;
import jakarta.inject.Inject;
import jakarta.validation.constraints.NotBlank;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Response;
import org.hl7.fhir.r4.model.DomainResource;
import org.hl7.fhir.r4.model.ResourceType;
import org.jboss.resteasy.reactive.RestQuery;

import java.io.IOException;
import java.util.List;
import java.util.Map;

public class MedicationListController extends Controller {
    @Inject
    EMedService eMedService;
    @Inject
    FileStorageService storageService;
    @Inject
    MedicationListAggregator medicationListAggregator;

    @CheckedTemplate(basePath = "medication", requireTypeSafeExpressions = false)
    public static class Templates {
        public static native TemplateInstance medicationListView(String pid);
    }

    @Path("/emed/medication-list-view")
    public TemplateInstance medicationListView(@NotBlank @RestQuery String pid) throws IOException {
        Log.infov("PID={0}: showing medication list entries", pid);
        // List<MedicationStatement> medicationStatements = getMedicationStatementsFor(pid);

        Map<ResourceType, List<? extends DomainResource>> resourceMap = getAggregatedResources(pid);

        return Templates.medicationListView(pid);
    }

    // TODO: use aggregator to build resource lists

    // TODO: add method/endpoint to view/download the FHIR document

    @Path("/emed/medicationlist")
    @Produces(value = "application/fhir+json")
    public Response createMedicationList(@NotBlank @RestQuery String pid, @RestQuery boolean download) throws IOException {
        Log.infov("PID={0}: Downloading medication LIST (FHIR Json)", pid);
        return Response.ok("TEST").build();
    }

    private Map<ResourceType, List<? extends DomainResource>> getAggregatedResources(String pid) throws IOException {
        PatientDocPaths patientDocPaths = storageService.getPatientDocPaths(pid);
        List<EmedDocument> emedDocuments = eMedService.loadEmedDocuments(pid, patientDocPaths.docPaths());
        return medicationListAggregator.aggregateResources(emedDocuments);
    }

}