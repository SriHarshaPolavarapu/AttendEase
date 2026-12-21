-- ATTENDEASE Migration V4: Allow draft paysheet cancellation

ALTER TABLE paysheets
DROP CONSTRAINT paysheets_status_check;

ALTER TABLE paysheets
ADD CONSTRAINT paysheets_status_check
CHECK (status IN ('DRAFT', 'APPROVED', 'PAID', 'CANCELLED'));