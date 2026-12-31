package com.cistec.emed.ui.controller;

import com.cistec.emed.service.EMedService;
import io.quarkiverse.renarde.Controller;
import io.quarkus.logging.Log;
import io.quarkus.qute.CheckedTemplate;
import io.quarkus.qute.TemplateInstance;
import jakarta.inject.Inject;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import org.hl7.fhir.r4.model.*;
import org.jboss.resteasy.reactive.RestForm;
import org.jboss.resteasy.reactive.RestQuery;

import java.io.IOException;
import java.nio.file.Paths;
import java.util.List;

import static com.cistec.emed.definitions.ChEmedConst.DOC_SECTION_MTP;
import static com.cistec.emed.service.fhir.EMedFhirHelper.getComposition;
import static com.cistec.emed.service.fhir.EMedFhirHelper.getResources;

// TODO: rename to "DocumentViewController" if still needed, add additional document types
public class MedicationDetailController extends Controller {
    @Inject
    EMedService eMedService;

    @CheckedTemplate(basePath = "medication", requireTypeSafeExpressions = false)
    public static class Templates {
        public static native TemplateInstance treatmentPlan(String pid, Composition composition, List<MedicationStatement> medicationStatements);
    }

    @POST
    @Path("/emed/treatmentplan")
    public TemplateInstance treatmentPlan(@RestQuery String pid, @RestForm("path") String path) throws IOException {
        Log.info("PID=" + pid + ", showing MTP details for path=" + path);
        Bundle bundle = eMedService.loadBundle(Paths.get(path), "application/json"); // TODO: verify if/how contentType should be retrieved
        Composition composition = getComposition(bundle);
        List<MedicationStatement> medicationStatements = getResources(List.of(composition), DOC_SECTION_MTP, MedicationStatement.class);
        return Templates.treatmentPlan(pid, composition, medicationStatements);
    }
}