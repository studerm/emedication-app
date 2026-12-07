package com.cistec.emed.ui.controller;

import com.cistec.emed.model.EmedDocument;
import com.cistec.emed.model.PatientDocPaths;
import com.cistec.emed.model.PatientInfo;
import com.cistec.emed.service.EMedService;
import com.cistec.emed.service.FileStorageService;
import com.cistec.emed.service.PatientService;
import io.quarkiverse.renarde.Controller;
import io.quarkus.qute.CheckedTemplate;
import io.quarkus.qute.TemplateInstance;
import jakarta.inject.Inject;
import jakarta.ws.rs.Path;
import org.jboss.resteasy.reactive.RestQuery;

import java.io.IOException;
import java.util.Comparator;
import java.util.List;

public class PatientController extends Controller {
    @Inject
    PatientService patientService;
    @Inject
    EMedService eMedService;
    @Inject
    FileStorageService storageService;

    @CheckedTemplate(basePath = "patient", requireTypeSafeExpressions = false)
    public static class Templates {
        public static native TemplateInstance search(List<PatientInfo> patients);
        public static native TemplateInstance overview(PatientInfo patient, List<EmedDocument> emedDocs);
    }

    @Path("/search")
    public TemplateInstance search() throws IOException {
        List<PatientInfo> patients = patientService.listPatients();
        return Templates.search(patients);
    }

    @Path("/patient/overview")
    public TemplateInstance overview(@RestQuery String pid) throws IOException {
        // TODO: validation of param

        PatientDocPaths patientDocPaths = storageService.getPatientDocPaths(pid);
        List<EmedDocument> emedDocuments = eMedService.loadEmedDocuments(pid, patientDocPaths.docPaths());
        emedDocuments.sort(Comparator.comparing(EmedDocument::dateTime));
        return Templates.overview(patientDocPaths.patient(), emedDocuments);
    }

}
