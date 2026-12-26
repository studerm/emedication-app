package com.cistec.emed.model.current;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.hl7.fhir.r4.model.Annotation;
import org.hl7.fhir.r4.model.Extension;
import org.hl7.fhir.r4.model.Identifier;
import org.hl7.fhir.r4.model.MedicationStatement;

import java.util.List;

@AllArgsConstructor
@Getter
public class MedicationStatementWrapper {
    private StatementStatus status;
    private Identifier documentIdentifier;
    private MedicationStatement resource;

    public String getKey() {
        return getKey(documentIdentifier, resource.getIdentifierFirstRep());
    }

    public static String getKey(Identifier documentIdentifier, Identifier resourceIdentifier) {
        return documentIdentifier.getValue() + ">>" + resourceIdentifier.getValue();
    }

    public static String getKey(Extension mtpLink) {
        return getKey(
                (Identifier) mtpLink.getExtensionByUrl("externalDocumentId").getValue(),
                (Identifier) mtpLink.getExtensionByUrl("id").getValue());
    }

    public void update(MedicationStatement newMedicationStatement) {
        this.resource = newMedicationStatement;
    }

    public void update(StatementStatus newStatus, boolean addNotes, List<Annotation> notes) {
        this.status = newStatus;
        updateNotes(addNotes, notes);
    }

    public void updateNotes(boolean addNotes, List<Annotation> notes) {
        if (addNotes) {
            resource.getNote().addAll(notes);
        }
    }
}
