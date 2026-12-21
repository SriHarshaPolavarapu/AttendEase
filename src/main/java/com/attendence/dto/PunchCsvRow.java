
package com.attendence.dto;

import java.time.OffsetDateTime;

public class PunchCsvRow {

    private String externalPunchId;
    private Long workerId;
    private String punchType;
    private OffsetDateTime punchedAt;

    public String getExternalPunchId() {
        return externalPunchId;
    }

    public void setExternalPunchId(String externalPunchId) {
        this.externalPunchId = externalPunchId;
    }

    public Long getWorkerId() {
        return workerId;
    }

    public void setWorkerId(Long workerId) {
        this.workerId = workerId;
    }

    public String getPunchType() {
        return punchType;
    }

    public void setPunchType(String punchType) {
        this.punchType = punchType;
    }

    public OffsetDateTime getPunchedAt() {
        return punchedAt;
    }

    public void setPunchedAt(OffsetDateTime punchedAt) {
        this.punchedAt = punchedAt;
    }
}
