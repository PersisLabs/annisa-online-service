-- Add audit columns to all tables for JPA Auditing support (Fixed version)
-- Note: deleted_at already exists in anggota-related tables from initial creation

-- t_anggota_keluarga (deleted_at already exists)
ALTER TABLE t_anggota_keluarga
    ADD COLUMN created_at TIMESTAMP NULL,
    ADD COLUMN created_by VARCHAR(50) NULL,
    ADD COLUMN updated_at TIMESTAMP NULL,
    ADD COLUMN updated_by VARCHAR(50) NULL,
    ADD COLUMN deleted_by VARCHAR(50) NULL,
    ADD COLUMN deleted BOOLEAN NOT NULL DEFAULT FALSE;

-- t_anggota_keterampilan (deleted_at already exists)
ALTER TABLE t_anggota_keterampilan
    ADD COLUMN created_at TIMESTAMP NULL,
    ADD COLUMN created_by VARCHAR(50) NULL,
    ADD COLUMN updated_at TIMESTAMP NULL,
    ADD COLUMN updated_by VARCHAR(50) NULL,
    ADD COLUMN deleted_by VARCHAR(50) NULL,
    ADD COLUMN deleted BOOLEAN NOT NULL DEFAULT FALSE;

-- t_anggota_organisasi (deleted_at already exists)
ALTER TABLE t_anggota_organisasi
    ADD COLUMN created_at TIMESTAMP NULL,
    ADD COLUMN created_by VARCHAR(50) NULL,
    ADD COLUMN updated_at TIMESTAMP NULL,
    ADD COLUMN updated_by VARCHAR(50) NULL,
    ADD COLUMN deleted_by VARCHAR(50) NULL,
    ADD COLUMN deleted BOOLEAN NOT NULL DEFAULT FALSE;

-- t_anggota_pekerjaan (deleted_at already exists)
ALTER TABLE t_anggota_pekerjaan
    ADD COLUMN created_at TIMESTAMP NULL,
    ADD COLUMN created_by VARCHAR(50) NULL,
    ADD COLUMN updated_at TIMESTAMP NULL,
    ADD COLUMN updated_by VARCHAR(50) NULL,
    ADD COLUMN deleted_by VARCHAR(50) NULL,
    ADD COLUMN deleted BOOLEAN NOT NULL DEFAULT FALSE;

-- t_anggota_pendidikan (deleted_at already exists)
ALTER TABLE t_anggota_pendidikan
    ADD COLUMN created_at TIMESTAMP NULL,
    ADD COLUMN created_by VARCHAR(50) NULL,
    ADD COLUMN updated_at TIMESTAMP NULL,
    ADD COLUMN updated_by VARCHAR(50) NULL,
    ADD COLUMN deleted_by VARCHAR(50) NULL,
    ADD COLUMN deleted BOOLEAN NOT NULL DEFAULT FALSE;

-- t_anggota_pkp (deleted_at already exists)
ALTER TABLE t_anggota_pkp
    ADD COLUMN created_at TIMESTAMP NULL,
    ADD COLUMN created_by VARCHAR(50) NULL,
    ADD COLUMN updated_at TIMESTAMP NULL,
    ADD COLUMN updated_by VARCHAR(50) NULL,
    ADD COLUMN deleted_by VARCHAR(50) NULL,
    ADD COLUMN deleted BOOLEAN NOT NULL DEFAULT FALSE;

-- t_anggota_training (deleted_at already exists)
ALTER TABLE t_anggota_training
    ADD COLUMN created_at TIMESTAMP NULL,
    ADD COLUMN created_by VARCHAR(50) NULL,
    ADD COLUMN updated_at TIMESTAMP NULL,
    ADD COLUMN updated_by VARCHAR(50) NULL,
    ADD COLUMN deleted_by VARCHAR(50) NULL,
    ADD COLUMN deleted BOOLEAN NOT NULL DEFAULT FALSE;

-- t_master_pendidikan (deleted_at already exists)
ALTER TABLE t_master_pendidikan
    ADD COLUMN created_at TIMESTAMP NULL,
    ADD COLUMN created_by VARCHAR(50) NULL,
    ADD COLUMN updated_at TIMESTAMP NULL,
    ADD COLUMN updated_by VARCHAR(50) NULL,
    ADD COLUMN deleted_by VARCHAR(50) NULL,
    ADD COLUMN deleted BOOLEAN NOT NULL DEFAULT FALSE;

-- t_role
ALTER TABLE t_role
    ADD COLUMN created_at TIMESTAMP NULL AFTER status_aktif,
    ADD COLUMN created_by VARCHAR(50) NULL AFTER created_at,
    ADD COLUMN updated_at TIMESTAMP NULL AFTER created_by,
    ADD COLUMN updated_by VARCHAR(50) NULL AFTER updated_at,
    ADD COLUMN deleted_at TIMESTAMP NULL AFTER updated_by,
    ADD COLUMN deleted_by VARCHAR(50) NULL AFTER deleted_at,
    ADD COLUMN deleted BOOLEAN NOT NULL DEFAULT FALSE AFTER deleted_by;

-- t_master_otonom (note: table is named t_master_otonom, not t_otonom)
ALTER TABLE t_master_otonom
    ADD COLUMN created_at TIMESTAMP NULL AFTER nama_otonom,
    ADD COLUMN created_by VARCHAR(50) NULL AFTER created_at,
    ADD COLUMN updated_at TIMESTAMP NULL AFTER created_by,
    ADD COLUMN updated_by VARCHAR(50) NULL AFTER updated_at,
    ADD COLUMN deleted_at TIMESTAMP NULL AFTER updated_by,
    ADD COLUMN deleted_by VARCHAR(50) NULL AFTER deleted_at,
    ADD COLUMN deleted BOOLEAN NOT NULL DEFAULT FALSE AFTER deleted_by;

-- t_performa_pj (already has created_at, updated_at, deleted_at, created_by, updated_by - only needs deleted_by and deleted)
ALTER TABLE t_performa_pj
    ADD COLUMN deleted_by VARCHAR(50) NULL,
    ADD COLUMN deleted BOOLEAN NOT NULL DEFAULT FALSE;

-- t_performa_pc (already has timestamps and by columns - only needs deleted_by and deleted)
ALTER TABLE t_performa_pc
    ADD COLUMN deleted_by VARCHAR(50) NULL,
    ADD COLUMN deleted BOOLEAN NOT NULL DEFAULT FALSE;

-- t_performa_pd (already has timestamps and by columns - only needs deleted_by and deleted)
ALTER TABLE t_performa_pd
    ADD COLUMN deleted_by VARCHAR(50) NULL,
    ADD COLUMN deleted BOOLEAN NOT NULL DEFAULT FALSE;

-- t_performa_pw (already has timestamps and by columns - only needs deleted_by and deleted)
ALTER TABLE t_performa_pw
    ADD COLUMN deleted_by VARCHAR(50) NULL,
    ADD COLUMN deleted BOOLEAN NOT NULL DEFAULT FALSE;
