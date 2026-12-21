-- Add audit columns to permission tables for JPA Auditing support

-- t_permission_role
ALTER TABLE t_permission_role
    ADD COLUMN created_at TIMESTAMP NULL,
    ADD COLUMN created_by VARCHAR(50) NULL,
    ADD COLUMN updated_at TIMESTAMP NULL,
    ADD COLUMN updated_by VARCHAR(50) NULL,
    ADD COLUMN deleted_at TIMESTAMP NULL,
    ADD COLUMN deleted_by VARCHAR(50) NULL,
    ADD COLUMN deleted BOOLEAN NOT NULL DEFAULT FALSE;

-- t_permission_user
ALTER TABLE t_permission_user
    ADD COLUMN created_at TIMESTAMP NULL,
    ADD COLUMN created_by VARCHAR(50) NULL,
    ADD COLUMN updated_at TIMESTAMP NULL,
    ADD COLUMN updated_by VARCHAR(50) NULL,
    ADD COLUMN deleted_at TIMESTAMP NULL,
    ADD COLUMN deleted_by VARCHAR(50) NULL,
    ADD COLUMN deleted BOOLEAN NOT NULL DEFAULT FALSE;
