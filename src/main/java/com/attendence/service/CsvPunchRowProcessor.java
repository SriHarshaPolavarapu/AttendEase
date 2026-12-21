
package com.attendence.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

@Service
public class CsvPunchRowProcessor {

    private final PunchService punchService;

    public CsvPunchRowProcessor(PunchService punchService) {
        this.punchService = punchService;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void processPunch(
            Long workerId,
            String externalPunchId,
            String punchType,
            OffsetDateTime punchedAt,
            Long importBatchId) {

        punchService.createPunch(
                workerId,
                externalPunchId,
                punchType,
                punchedAt,
                importBatchId
        );
    }
}
