package com.cistec.emed.definitions;

import org.hl7.fhir.r4.model.Coding;

public interface ChEmedConst {
    String CODING_SYSTEM_LOINC = "http://loinc.org";
    String CODING_SYSTEM_SNOMED = "http://snomed.info/sct";

    // content types
    String CONTENT_TYPE_FHIR_JSON = "application/fhir+json";
    String CONTENT_TYPE_FHIR_XML = "application/fhir+xml";

    // codings of document sections
    Coding DOC_SECTION_MTP = new Coding(CODING_SYSTEM_LOINC, "77604-7", "Medication treatment plan.brief Document");

}
