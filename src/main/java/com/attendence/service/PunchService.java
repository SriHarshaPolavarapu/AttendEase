package com.attendence.service;

import com.attendence.entity.Punch;
import com.attendence.entity.Worker;
import com.attendence.enums.PunchType;
import com.attendence.repository.PunchRepository;
import com.attendence.repository.WorkerRepository;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.List;

@Service
public class PunchService {

    private final PunchRepository punchRepository;
    private final WorkerRepository workerRepository;

    public PunchService(
            PunchRepository punchRepository,
            WorkerRepository workerRepository) {
        this.punchRepository = punchRepository;
        this.workerRepository = workerRepository;
    }

    public Punch createPunch(
            Long workerId,
            String externalPunchId,
            String punchType,
            OffsetDateTime punchedAt) {

        return createPunch(
                workerId,
                externalPunchId,
                punchType,
                punchedAt,
                null
        );
    }

    public Punch createPunch(
            Long workerId,
            String externalPunchId,
            String punchType,
            OffsetDateTime punchedAt,
            Long importBatchId) {

        if (externalPunchId == null || externalPunchId.isBlank()) {
            throw new RuntimeException("Punch ID is required");
        }

        if (punchedAt == null) {
            throw new RuntimeException("Punch time is required");
        }

        PunchType validatedPunchType;

        try {
            validatedPunchType = PunchType.valueOf(punchType);
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new RuntimeException("Punch type must be IN or OUT");
        }

        if (punchRepository.existsByExternalPunchId(externalPunchId)) {
            throw new RuntimeException("Duplicate punch ID");
        }

        Worker worker = workerRepository.findById(workerId)
                .orElseThrow(() -> new RuntimeException("Worker not found"));

        OffsetDateTime startTime = punchedAt.minusMinutes(2);
        OffsetDateTime endTime = punchedAt.plusMinutes(2);

        boolean duplicate = punchRepository
                .existsByWorkerIdAndPunchTypeAndPunchedAtBetween(
                        workerId,
                        validatedPunchType.name(),
                        startTime,
                        endTime
                );

        if (duplicate) {
            throw new RuntimeException(
                    "Duplicate punch ignored: same punch type within 2 minutes"
            );
        }

        Punch punch = new Punch();
        punch.setWorker(worker);
        punch.setExternalPunchId(externalPunchId);
        punch.setPunchType(validatedPunchType.name());
        punch.setPunchedAt(punchedAt);
        punch.setImportBatchId(importBatchId);

        return punchRepository.save(punch);
    }
@Transactional(readOnly = true)
public List<Punch> getWorkerPunches(Long workerId) {
    return punchRepository.findByWorkerIdOrderByPunchedAtAsc(workerId);
}

@Transactional(readOnly = true)
public List<Punch> getAllPunches() {
    return punchRepository.findAllByOrderByPunchedAtDesc();
}
}
