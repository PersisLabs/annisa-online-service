-- Add deleted and deleted_by columns to t_anggota table for Auditable support

ALTER TABLE t_anggota
    ADD COLUMN deleted BOOLEAN NOT NULL DEFAULT FALSE AFTER deleted_at;

ALTER TABLE t_anggota
    ADD COLUMN deleted_by VARCHAR(50) NULL AFTER deleted;
