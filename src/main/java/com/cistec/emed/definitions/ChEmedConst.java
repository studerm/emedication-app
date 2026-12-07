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
    Coding DOC_SECTION_PADV = new Coding(CODING_SYSTEM_LOINC, "61357-0", "Medication pharmaceutical advice.brief Document");

    // extension urls
    String EXT_URL_MTP = "http://fhir.ch/ig/ch-emed/StructureDefinition/ch-emed-ext-treatmentplan";
    String EXT_URL_PRE = "http://fhir.ch/ig/ch-emed/StructureDefinition/ch-emed-ext-prescription";
    String EXT_URL_DIS = "http://fhir.ch/ig/ch-emed/StructureDefinition/ch-emed-ext-dispense";

    String EXT_URL_CHANGED_MED_STATEMENT = "http://fhir.ch/ig/ch-emed/StructureDefinition/ch-emed-ext-medicationstatement-changed";
    String EXT_URL_CHANGED_MED_REQUEST = "http://fhir.ch/ig/ch-emed/StructureDefinition/ch-emed-ext-medicationrequest-changed";

}
