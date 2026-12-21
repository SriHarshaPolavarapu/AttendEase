
package com.attendence.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;

@Entity
@Table(
    name = "punches",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "punches_external_punch_id_key",
            columnNames = {"external_punch_id"}
        ),
        @UniqueConstraint(
            name = "punches_worker_id_punch_type_punched_at_key",
            columnNames = {"worker_id", "punch_type", "punched_at"}
        )
    },
    indexes = {
        @Index(name = "idx_punch_worker_time", columnList = "worker_id, punched_at"),
        @Index(name = "idx_punch_time", columnList = "punched_at"),
        @Index(name = "idx_punch_import_batch", columnList = "import_batch_id")
    }
)
public class Punch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "external_punch_id", nullable = false, unique = true, length = 100)
    private String externalPunchId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "worker_id", nullable = false)
    private Worker worker;

    @Column(name = "punch_type", nullable = false, length = 10)
    private String punchType;

    @Column(name = "punched_at", nullable = false)
    private OffsetDateTime punchedAt;

    @Column(name = "received_at", nullable = false)
    private OffsetDateTime receivedAt;

    @Column(name = "import_batch_id")
    private Long importBatchId;

    public Punch() {
    }

    @PrePersist
    protected void onCreate() {
        if (receivedAt == null) {
            receivedAt = OffsetDateTime.now();
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getExternalPunchId() {
        return externalPunchId;
    }

    public void setExternalPunchId(String externalPunchId) {
        this.externalPunchId = externalPunchId;
    }

    public Worker getWorker() {
        return worker;
    }

    public void setWorker(Worker worker) {
        this.worker = worker;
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

    public OffsetDateTime getReceivedAt() {
        return receivedAt;
    }

    public void setReceivedAt(OffsetDateTime receivedAt) {
        this.receivedAt = receivedAt;
    }

    public Long getImportBatchId() {
        return importBatchId;
    }

    public void setImportBatchId(Long importBatchId) {
        this.importBatchId = importBatchId;
    }
}
