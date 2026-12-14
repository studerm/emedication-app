package com.cistec.emed.repository;

import com.cistec.emed.config.PractitionerConfig;
import com.google.common.collect.Lists;
import jakarta.enterprise.context.ApplicationScoped;
import org.hl7.fhir.r4.model.*;

import java.util.HashMap;
import java.util.Map;

import static com.cistec.emed.definitions.ChEmedConst.*;
import static com.cistec.emed.definitions.ChEmedConst.IDENTIFIER_SYSTEM_GLN;

@ApplicationScoped
public class HealthcareProviderRepository {
    private final PractitionerConfig practitionerConfig;

    private Map<String, PractitionerRole> practitionerRoleMap = new HashMap<>(); // key = practitioner LGN

    public HealthcareProviderRepository(PractitionerConfig practitionerConfig) {
        this.practitionerConfig = practitionerConfig;
        initializeRepository();
    }

    public PractitionerRole getActivePractitioner() {
        // simplification for initial version
        return practitionerRoleMap.get("7601003961638");
    }

    private void initializeRepository() {
        practitionerConfig.getPractitionerList().forEach(pInfo -> {
            Practitioner practitioner = createPractitioner(
                    pInfo.getPractionerGLN(), pInfo.getPractitionerLastname(), pInfo.getPractitionerFirstname());
            Organization organization = createOrganization(pInfo.getOrganisationGLN(), pInfo.getOrganisationName());

            PractitionerRole practitionerRole = new PractitionerRole()
                    .setPractitioner(new Reference(practitioner))
                    .setOrganization(new Reference(organization));
            practitionerRole.setId(pInfo.getRelationUuid());
            practitionerRoleMap.put(pInfo.getPractionerGLN(), practitionerRole);
        });
    }

    private Practitioner createPractitioner(String gln, String lastName, String firstName) {
        Practitioner practitioner = new Practitioner();
        practitioner.getMeta().addProfile(PROFILE_PRACTITIONER);
        practitioner.getIdentifier().add(new Identifier().setSystem(IDENTIFIER_SYSTEM_GLN).setValue(gln));
        practitioner.setId(gln); // set to get a complete fullUrl
        practitioner.getNameFirstRep().setFamily(lastName).setGiven(Lists.newArrayList(new StringType(firstName)));
        return practitioner;
    }

    private Organization createOrganization(String gln, String name) {
        Organization organization = new Organization();
        organization.getMeta().addProfile(PROFILE_ORGANIZATION);
        organization.getIdentifier().add(new Identifier().setSystem(IDENTIFIER_SYSTEM_GLN).setValue(gln));
        organization.setId(gln); // set to get a complete fullUrl
        organization.setName(name);
        return organization;
    }
}
