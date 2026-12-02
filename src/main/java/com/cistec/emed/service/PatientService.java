package com.cistec.emed.service;

import com.cistec.emed.model.PatientInfo;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.io.IOException;
import java.util.List;

// TODO: load and cache patient list; add refresh functionality (nice-to-have)

@ApplicationScoped
public class PatientService {
    @Inject FileStorageService fileStorageService;

    public List<PatientInfo> listPatients() throws IOException {
        return fileStorageService.getPatientInfoList();
    }

}
