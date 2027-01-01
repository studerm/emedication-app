package com.cistec.emed.service.history;

import com.cistec.emed.model.history.HistoryRealm;
import com.cistec.emed.model.history.Mutation;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Medication;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class HistoryHelper {

    private HistoryHelper() {
        throw new IllegalStateException("Utility class");
    }

    public static String getLatestMedicationName(List<Mutation> mutationList) {
        Medication medication = mutationList.stream()
                .map(Mutation::getMedication)
                .filter(Objects::nonNull)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Failed to find medication info in history list"));

        CodeableConcept medicationCode = medication.getCode();
        return medicationCode.hasText() ? medicationCode.getText() : medicationCode.getCodingFirstRep().getDisplay();
    }

    public static List<List<Mutation>> getForRealmSortedByMedicationName(Map<HistoryRealm, List<List<Mutation>>> historyMap, HistoryRealm realm) {
        List<List<Mutation>> mutationList = historyMap.get(realm);
        mutationList.sort(Comparator.comparing(HistoryHelper::getLatestMedicationName));
        return mutationList;
    }
}
