package com.cistec.emed.ui.controller;

import com.cistec.emed.model.EmedDocument;
import com.cistec.emed.model.PatientDocPaths;
import com.cistec.emed.service.EMedService;
import com.cistec.emed.service.FileStorageService;
import com.cistec.emed.service.aggregation.MedicationCardAggregator;
import com.cistec.emed.service.bundle.MedicationCard;
import com.cistec.emed.service.fhir.FhirSupportService;
import com.google.common.collect.Lists;
import io.quarkiverse.renarde.Controller;
import io.quarkus.logging.Log;
import io.quarkus.qute.CheckedTemplate;
import io.quarkus.qute.TemplateInstance;
import jakarta.inject.Inject;
import jakarta.ws.rs.Path;
import org.hl7.fhir.r4.model.*;
import org.jboss.resteasy.reactive.RestQuery;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

import static com.cistec.emed.definitions.ChEmedConst.*;

public class MedicationCardController extends Controller {
    @Inject
    EMedService eMedService;
    @Inject
    FileStorageService storageService;
    @Inject
    FhirSupportService fhirSupportService;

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

        Bundle medicationCard = new MedicationCard()
                .setSubject((Patient) medicationStatements.getFirst().getSubject().getResource())
                .setAuthor(buildDemoAuthor())
                .setMedicationStatements(medicationStatements)
                .build();

        Log.info("*** MEDICATION CARD:\n" + fhirSupportService.getBundleJson(medicationCard));

        return Templates.medicationStatementList(pid, medicationStatements);
    }

    // TODO: support MedicationCard download (or presentation in UI)
    //  @Path("/emed/medicationcard")

    // TODO: move to Repository
    private PractitionerRole buildDemoAuthor() {
        Practitioner practitioner = new Practitioner();
        practitioner.getMeta().addProfile(PROFILE_PRACTITIONER);
        practitioner.getIdentifier().add(new Identifier().setSystem(IDENTIFIER_SYSTEM_GLN).setValue("7601003961638"));
        practitioner.setId("7601003961638"); // set to get a complete fullUrl
        practitioner.getNameFirstRep().setFamily("Studer").setGiven(Lists.newArrayList(new StringType("Marco")));

        Organization organization = new Organization();
        organization.getMeta().addProfile(PROFILE_ORGANIZATION);
        organization.getIdentifier().add(new Identifier().setSystem(IDENTIFIER_SYSTEM_GLN).setValue("7601001405059"));
        organization.setId("7601001405059"); // set to get a complete fullUrl
        organization.setName("COM Spital");

        PractitionerRole practitionerRole = new PractitionerRole()
                .setPractitioner(new Reference(practitioner))
                .setOrganization(new Reference(organization));
        practitionerRole.setId(UUID.randomUUID().toString());
        return practitionerRole;
    }
}
