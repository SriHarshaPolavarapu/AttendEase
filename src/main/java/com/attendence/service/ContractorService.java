
package com.attendence.service;

import com.attendence.entity.Contractor;
import com.attendence.repository.ContractorRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ContractorService {

    private final ContractorRepository contractorRepository;

    public ContractorService(ContractorRepository contractorRepository) {
        this.contractorRepository = contractorRepository;
    }

    public Contractor createContractor(Contractor contractor) {
        return contractorRepository.save(contractor);
    }

    public List<Contractor> getAllContractors() {
        return contractorRepository.findAll();
    }

    public Contractor getContractorById(Long id) {
        return contractorRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Contractor not found"));
    }
}
