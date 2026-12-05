package com.cistec.emed.ui.controller;

import com.cistec.emed.model.EmedDocument;
import com.cistec.emed.model.MedicationSpec;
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
import static com.cistec.emed.service.fhir.EMedFhirHelper.getResources;
import static com.cistec.emed.service.mapper.FhirToDomainMapper.mapMedicationStatements;

public class MedicationDetailController extends Controller {
    @Inject
    EMedService eMedService;

    @CheckedTemplate(basePath = "medication")
    public static class Templates {
        public static native TemplateInstance treatmentPlan(String pid, EmedDocument doc, List<MedicationSpec> meds);
    }

    @POST
    @Path("/emed/treatmentplan")
    public TemplateInstance treatmentPlan(@RestQuery String pid, @RestForm("path") String path) throws IOException {
        Log.info("PID=" + pid + ", showing MTP details for path=" + path);
        EmedDocument emedDocument = eMedService.loadEmedDocument(pid, Paths.get(path));
        List<MedicationStatement> medicationStatements = getResources(List.of(emedDocument.composition()), DOC_SECTION_MTP, MedicationStatement.class);
        List<MedicationSpec> medicationSpecs = mapMedicationStatements(medicationStatements);
        return Templates.treatmentPlan(pid, emedDocument, medicationSpecs);
    }

}
