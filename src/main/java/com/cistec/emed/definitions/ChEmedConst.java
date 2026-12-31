package com.cistec.emed.definitions;

import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.Device;

public interface ChEmedConst {
    String CODING_SYSTEM_LOINC = "http://loinc.org";
    String CODING_SYSTEM_SNOMED = "http://snomed.info/sct";

    String IDENTIFIER_SYSTEM_UUID = "urn:ietf:rfc:3986";
    String IDENTIFIER_SYSTEM_GLN = "urn:oid:2.51.1.3";

    // content types
    String CONTENT_TYPE_FHIR_JSON = "application/fhir+json";
    String CONTENT_TYPE_FHIR_XML = "application/fhir+xml";
    String CONTENT_TYPE_JSON = "application/json";
    String CONTENT_TYPE_XML = "application/xml";

    // codings of document sections
    Coding DOC_SECTION_MTP = new Coding(CODING_SYSTEM_LOINC, "77604-7", "Medication treatment plan.brief Document");
    Coding DOC_SECTION_PADV = new Coding(CODING_SYSTEM_LOINC, "61357-0", "Medication pharmaceutical advice.brief Document");
    Coding DOC_SECTION_PRE = new Coding(CODING_SYSTEM_LOINC, "57828-6", "Prescription list");
    Coding DOC_SECTION_DIS = new Coding(CODING_SYSTEM_LOINC, "60590-7", "Medication dispensed.brief Document");

    Coding DOC_SECTION_MEDICATION_STATEMENTS = new Coding(CODING_SYSTEM_LOINC, "10160-0", "History of Medication use Narrative");
    Coding DOC_SECTION_ANNOTATIONS = new Coding(CODING_SYSTEM_LOINC, "48767-8", "Annotation comment [Interpretation] Narrative");

    // extension urls
    String EXT_URL_MTP = "http://fhir.ch/ig/ch-emed/StructureDefinition/ch-emed-ext-treatmentplan";
    String EXT_URL_PRE = "http://fhir.ch/ig/ch-emed/StructureDefinition/ch-emed-ext-prescription";
    String EXT_URL_DIS = "http://fhir.ch/ig/ch-emed/StructureDefinition/ch-emed-ext-dispense";
    String EXT_URL_PADV = "http://fhir.ch/ig/ch-emed/StructureDefinition/ch-emed-ext-pharmaceuticaladvice";

    String EXT_URL_CHANGED_MED_STATEMENT = "http://fhir.ch/ig/ch-emed/StructureDefinition/ch-emed-ext-medicationstatement-changed";
    String EXT_URL_CHANGED_MED_REQUEST = "http://fhir.ch/ig/ch-emed/StructureDefinition/ch-emed-ext-medicationrequest-changed";

    String EXT_URL_CONFIDENTIALITY_CODE = "http://fhir.ch/ig/ch-core/StructureDefinition/ch-ext-epr-confidentialitycode";

    // profiles
    String PROFILE_MEDICATION_CARD_BUNDLE = "http://fhir.ch/ig/ch-emed/StructureDefinition/ch-emed-document-medicationcard";
    String PROFILE_MEDICATION_CARD_COMPOSITION = "http://fhir.ch/ig/ch-emed/StructureDefinition/ch-emed-composition-medicationcard";

    String PROFILE_MEDICATION_CARD_MED_STATEMENT = "http://fhir.ch/ig/ch-emed/StructureDefinition/ch-emed-medicationstatement-card";


    String PROFILE_MEDICATION_LIST_BUNDLE = "http://fhir.ch/ig/ch-emed/StructureDefinition/ch-emed-document-medicationlist";
    String PROFILE_MEDICATION_LIST_COMPOSITION = "http://fhir.ch/ig/ch-emed/StructureDefinition/ch-emed-composition-medicationlist";

    String PROFILE_MEDICATION_LIST_MED_STATEMENT = "http://fhir.ch/ig/ch-emed/StructureDefinition/ch-emed-medicationstatement-list";
    String PROFILE_MEDICATION_LIST_MED_STATEMENT_CHANGED = "http://fhir.ch/ig/ch-emed/StructureDefinition/ch-emed-medicationstatement-changed-list";
    String PROFILE_MEDICATION_LIST_MED_REQUEST = "http://fhir.ch/ig/ch-emed/StructureDefinition/ch-emed-medicationrequest-list";
    String PROFILE_MEDICATION_LIST_MED_REQUEST_CHANGED = "http://fhir.ch/ig/ch-emed/StructureDefinition/ch-emed-medicationrequest-changed-list";
    String PROFILE_MEDICATION_LIST_MED_DISPENSE = "http://fhir.ch/ig/ch-emed/StructureDefinition/ch-emed-medicationdispense-list";
    String PROFILE_MEDICATION_LIST_MED_ADMINISTRATION = "http://fhir.ch/ig/ch-emed/StructureDefinition/ch-emed-medicationadministration-list";
    String PROFILE_MEDICATION_LIST_OBSERVATION = "http://fhir.ch/ig/ch-emed/StructureDefinition/ch-emed-observation-list";

    String PROFILE_PRACTITIONER = "http://fhir.ch/ig/ch-emed/StructureDefinition/ch-emed-practitioner";
    String PROFILE_ORGANIZATION = "http://fhir.ch/ig/ch-emed/StructureDefinition/ch-emed-organization";

    // composition codings
    Coding CODING_MEDICATION_CARD_COMPOSITION_LOINC = new Coding(CODING_SYSTEM_LOINC, "56445-0", "Medication summary Document");
    Coding CODING_MEDICATION_CARD_COMPOSITION_SNOMED = new Coding(CODING_SYSTEM_SNOMED, "736378000", "Medication management plan (record artifact)");

    Coding CODING_MEDICATION_LIST_COMPOSITION_LOINC = new Coding(CODING_SYSTEM_LOINC, "56445-0", "Medication summary Document");
    Coding CODING_MEDICATION_LIST_COMPOSITION_SNOMED = new Coding(CODING_SYSTEM_SNOMED, "721912009", "Medication summary document (record artifact)");

    // various codings
    Coding CODING_CONFIDENTIALITY_NORMAL = new Coding(CODING_SYSTEM_SNOMED, "17621005", "Normal (qualifier value)");

    // device name
    Device AGGREGATOR_SYSTEM_NAME = (Device) new Device()
            .addDeviceName(new Device.DeviceDeviceNameComponent()
                    .setName("DEMO EMED aggregator")
                    .setType(Device.DeviceNameType.MANUFACTURERNAME))
            .setId("EmedAggregator");
}
