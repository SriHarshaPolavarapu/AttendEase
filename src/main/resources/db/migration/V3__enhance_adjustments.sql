
-- ==========================================
-- ATTENDEASE
-- Migration V3: Enhanced Payroll Adjustments
-- ==========================================
-- 1. Optional worker-level assignment.
-- NULL means contractor-level adjustment.
ALTER TABLE adjustments
ADD COLUMN worker_id BIGINT REFERENCES workers(id);

-- 2. Adjustment type.
-- LEGACY preserves the classification of existing records.
ALTER TABLE adjustments
ADD COLUMN adjustment_type VARCHAR(20) NOT NULL DEFAULT 'LEGACY';

-- 3. Explicit adjustment status.
ALTER TABLE adjustments
ADD COLUMN status VARCHAR(20) NOT NULL DEFAULT 'PENDING';

-- Preserve existing applied adjustment history.
UPDATE adjustments
SET status = 'APPLIED'
WHERE applied_at IS NOT NULL
   OR target_paysheet_id IS NOT NULL;

-- 4. Cancellation audit information.
ALTER TABLE adjustments
ADD COLUMN cancelled_at TIMESTAMPTZ;

ALTER TABLE adjustments
ADD COLUMN cancelled_by VARCHAR(100);

ALTER TABLE adjustments
ADD COLUMN cancellation_reason TEXT;

-- 5. Validate adjustment types.
ALTER TABLE adjustments
ADD CONSTRAINT chk_adjustments_type
CHECK (
    adjustment_type IN (
        'BONUS',
        'ALLOWANCE',
        'DEDUCTION',
        'ADVANCE',
        'LEGACY'
    )
);

-- 6. Validate adjustment statuses.
ALTER TABLE adjustments
ADD CONSTRAINT chk_adjustments_status
CHECK (
    status IN (
        'PENDING',
        'APPLIED',
        'CANCELLED'
    )
);

-- 7. Indexes for faster adjustment searches.
CREATE INDEX idx_adjustments_worker
ON adjustments(worker_id);

CREATE INDEX idx_adjustments_status
ON adjustments(contractor_id, status);

CREATE INDEX idx_adjustments_target_paysheet
ON adjustments(target_paysheet_id);
