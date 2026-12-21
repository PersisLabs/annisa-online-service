-- Fix Orphaned References Script for Annisa Service
-- This script sets orphaned foreign key references to NULL in t_anggota table
-- Run check-data-integrity.sql first to identify issues before running this script

-- IMPORTANT: Backup your database before running these updates!

-- Fix orphaned Kabupaten references
UPDATE t_anggota a
    LEFT JOIN t_kabupaten k
ON a.kota = k.id
    SET a.kota = NULL
WHERE a.kota IS NOT NULL
  AND k.id IS NULL
  AND a.deleted_at IS NULL;

-- Show affected records
SELECT concat('Fixed ', row_count(), ' orphaned Kabupaten references') AS result;

-- Fix orphaned Provinsi references
UPDATE t_anggota a
    LEFT JOIN t_provinsi p
ON a.provinsi = p.id
    SET a.provinsi = NULL
WHERE a.provinsi IS NOT NULL
  AND p.id IS NULL
  AND a.deleted_at IS NULL;

SELECT concat('Fixed ', row_count(), ' orphaned Provinsi references') AS result;

-- Fix orphaned Kecamatan references
UPDATE t_anggota a
    LEFT JOIN t_kecamatan k
ON a.kecamatan = k.id
    SET a.kecamatan = NULL
WHERE a.kecamatan IS NOT NULL
  AND k.id IS NULL
  AND a.deleted_at IS NULL;

SELECT concat('Fixed ', row_count(), ' orphaned Kecamatan references') AS result;

-- Fix orphaned Desa references
UPDATE t_anggota a
    LEFT JOIN t_desa d
ON a.desa = d.id
    SET a.desa = NULL
WHERE a.desa IS NOT NULL
  AND d.id IS NULL
  AND a.deleted_at IS NULL;

SELECT concat('Fixed ', row_count(), ' orphaned Desa references') AS result;

-- Fix orphaned PW (Wilayah) references
UPDATE t_anggota a
    LEFT JOIN t_pw w
ON a.pw = w.kd_pw
    SET a.pw = NULL
WHERE a.pw IS NOT NULL
  AND w.kd_pw IS NULL
  AND a.deleted_at IS NULL;

SELECT concat('Fixed ', row_count(), ' orphaned PW references') AS result;

-- Fix orphaned PD (Daerah) references
UPDATE t_anggota a
    LEFT JOIN t_pd d
ON a.pd = d.kd_pd
    SET a.pd = NULL
WHERE a.pd IS NOT NULL
  AND d.kd_pd IS NULL
  AND a.deleted_at IS NULL;

SELECT concat('Fixed ', row_count(), ' orphaned PD references') AS result;

-- Fix orphaned PC (Cabang) references
UPDATE t_anggota a
    LEFT JOIN t_pc C
ON a.pc = C.kd_pc
    SET a.pc = NULL
WHERE a.pc IS NOT NULL
  AND C.kd_pc IS NULL
  AND a.deleted_at IS NULL;

SELECT concat('Fixed ', row_count(), ' orphaned PC references') AS result;

-- Fix orphaned Pendidikan references
UPDATE t_anggota a
    LEFT JOIN t_master_pendidikan p
ON a.pendidikan_terakhir = p.id
    SET a.pendidikan_terakhir = NULL
WHERE a.pendidikan_terakhir IS NOT NULL
  AND p.id IS NULL
  AND a.deleted_at IS NULL;

SELECT concat('Fixed ', row_count(), ' orphaned Pendidikan references') AS result;

-- Final verification
SELECT 'Data integrity fix completed. Run check-data-integrity.sql to verify.' AS message;
