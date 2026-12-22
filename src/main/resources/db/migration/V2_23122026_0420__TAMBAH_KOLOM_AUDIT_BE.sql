-- Kolom audit yang dipakai annisa-online-service (entity Auditable, riwayat anggota, role/permission,
-- master, index performa). Semua aditif: data & kolom produksi tidak berubah.

ALTER TABLE t_anggota
    ADD COLUMN deleted    tinyint(1)  NOT NULL DEFAULT 0,
    ADD COLUMN deleted_by varchar(50) NULL;

ALTER TABLE t_anggota_keluarga
    ADD COLUMN created_at timestamp   NULL,
    ADD COLUMN created_by varchar(50) NULL,
    ADD COLUMN updated_at timestamp   NULL,
    ADD COLUMN updated_by varchar(50) NULL,
    ADD COLUMN deleted    tinyint(1)  NOT NULL DEFAULT 0,
    ADD COLUMN deleted_by varchar(50) NULL;

ALTER TABLE t_anggota_keterampilan
    ADD COLUMN created_at timestamp   NULL,
    ADD COLUMN created_by varchar(50) NULL,
    ADD COLUMN updated_at timestamp   NULL,
    ADD COLUMN updated_by varchar(50) NULL,
    ADD COLUMN deleted    tinyint(1)  NOT NULL DEFAULT 0,
    ADD COLUMN deleted_by varchar(50) NULL;

ALTER TABLE t_anggota_organisasi
    ADD COLUMN created_at timestamp   NULL,
    ADD COLUMN created_by varchar(50) NULL,
    ADD COLUMN updated_at timestamp   NULL,
    ADD COLUMN updated_by varchar(50) NULL,
    ADD COLUMN deleted    tinyint(1)  NOT NULL DEFAULT 0,
    ADD COLUMN deleted_by varchar(50) NULL;

ALTER TABLE t_anggota_pekerjaan
    ADD COLUMN created_at timestamp   NULL,
    ADD COLUMN created_by varchar(50) NULL,
    ADD COLUMN updated_at timestamp   NULL,
    ADD COLUMN updated_by varchar(50) NULL,
    ADD COLUMN deleted    tinyint(1)  NOT NULL DEFAULT 0,
    ADD COLUMN deleted_by varchar(50) NULL;

ALTER TABLE t_anggota_pendidikan
    ADD COLUMN created_at timestamp   NULL,
    ADD COLUMN created_by varchar(50) NULL,
    ADD COLUMN updated_at timestamp   NULL,
    ADD COLUMN updated_by varchar(50) NULL,
    ADD COLUMN deleted    tinyint(1)  NOT NULL DEFAULT 0,
    ADD COLUMN deleted_by varchar(50) NULL;

ALTER TABLE t_anggota_training
    ADD COLUMN created_at timestamp   NULL,
    ADD COLUMN created_by varchar(50) NULL,
    ADD COLUMN updated_at timestamp   NULL,
    ADD COLUMN updated_by varchar(50) NULL,
    ADD COLUMN deleted    tinyint(1)  NOT NULL DEFAULT 0,
    ADD COLUMN deleted_by varchar(50) NULL;

ALTER TABLE t_master_pendidikan
    ADD COLUMN created_at timestamp   NULL,
    ADD COLUMN created_by varchar(50) NULL,
    ADD COLUMN updated_at timestamp   NULL,
    ADD COLUMN updated_by varchar(50) NULL,
    ADD COLUMN deleted    tinyint(1)  NOT NULL DEFAULT 0,
    ADD COLUMN deleted_by varchar(50) NULL;

ALTER TABLE t_master_otonom
    ADD COLUMN created_at timestamp   NULL,
    ADD COLUMN created_by varchar(50) NULL,
    ADD COLUMN updated_at timestamp   NULL,
    ADD COLUMN updated_by varchar(50) NULL,
    ADD COLUMN deleted    tinyint(1)  NOT NULL DEFAULT 0,
    ADD COLUMN deleted_at timestamp   NULL,
    ADD COLUMN deleted_by varchar(50) NULL;

ALTER TABLE t_role
    ADD COLUMN created_at timestamp   NULL,
    ADD COLUMN created_by varchar(50) NULL,
    ADD COLUMN updated_at timestamp   NULL,
    ADD COLUMN updated_by varchar(50) NULL,
    ADD COLUMN deleted    tinyint(1)  NOT NULL DEFAULT 0,
    ADD COLUMN deleted_at timestamp   NULL,
    ADD COLUMN deleted_by varchar(50) NULL;

ALTER TABLE t_permission_role
    ADD COLUMN created_at timestamp   NULL,
    ADD COLUMN created_by varchar(50) NULL,
    ADD COLUMN updated_at timestamp   NULL,
    ADD COLUMN updated_by varchar(50) NULL,
    ADD COLUMN deleted    tinyint(1)  NOT NULL DEFAULT 0,
    ADD COLUMN deleted_at timestamp   NULL,
    ADD COLUMN deleted_by varchar(50) NULL;

ALTER TABLE t_permission_user
    ADD COLUMN created_at timestamp   NULL,
    ADD COLUMN created_by varchar(50) NULL,
    ADD COLUMN updated_at timestamp   NULL,
    ADD COLUMN updated_by varchar(50) NULL,
    ADD COLUMN deleted    tinyint(1)  NOT NULL DEFAULT 0,
    ADD COLUMN deleted_at timestamp   NULL,
    ADD COLUMN deleted_by varchar(50) NULL;

ALTER TABLE t_performa_pw
    ADD COLUMN deleted    tinyint(1)  NOT NULL DEFAULT 0,
    ADD COLUMN deleted_by varchar(50) NULL;
ALTER TABLE t_performa_pd
    ADD COLUMN deleted    tinyint(1)  NOT NULL DEFAULT 0,
    ADD COLUMN deleted_by varchar(50) NULL;
ALTER TABLE t_performa_pc
    ADD COLUMN deleted    tinyint(1)  NOT NULL DEFAULT 0,
    ADD COLUMN deleted_by varchar(50) NULL;
ALTER TABLE t_performa_pj
    ADD COLUMN deleted    tinyint(1)  NOT NULL DEFAULT 0,
    ADD COLUMN deleted_by varchar(50) NULL;

-- Data lama yang sudah dihapus (deleted_at terisi) ikut ditandai deleted = 1.
UPDATE t_anggota SET deleted = 1 WHERE deleted_at IS NOT NULL;
UPDATE t_anggota_keluarga SET deleted = 1 WHERE deleted_at IS NOT NULL;
UPDATE t_anggota_keterampilan SET deleted = 1 WHERE deleted_at IS NOT NULL;
UPDATE t_anggota_organisasi SET deleted = 1 WHERE deleted_at IS NOT NULL;
UPDATE t_anggota_pekerjaan SET deleted = 1 WHERE deleted_at IS NOT NULL;
UPDATE t_anggota_pendidikan SET deleted = 1 WHERE deleted_at IS NOT NULL;
UPDATE t_anggota_training SET deleted = 1 WHERE deleted_at IS NOT NULL;
UPDATE t_master_pendidikan SET deleted = 1 WHERE deleted_at IS NOT NULL;
UPDATE t_performa_pw SET deleted = 1 WHERE deleted_at IS NOT NULL;
UPDATE t_performa_pd SET deleted = 1 WHERE deleted_at IS NOT NULL;
UPDATE t_performa_pc SET deleted = 1 WHERE deleted_at IS NOT NULL;
UPDATE t_performa_pj SET deleted = 1 WHERE deleted_at IS NOT NULL;
