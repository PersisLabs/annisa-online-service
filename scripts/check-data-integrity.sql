-- Data Integrity Check Script for Annisa Service
-- This script identifies orphaned foreign key references in t_anggota table

-- Check for orphaned Kabupaten references
SELECT 'Orphaned Kabupaten' AS issue_type,
       COUNT(*) AS COUNT,
    GROUP_CONCAT(DISTINCT a.kota SEPARATOR ', ') AS orphaned_ids
FROM t_anggota a
    LEFT JOIN t_kabupaten k
ON a.kota = k.id
WHERE a.kota IS NOT NULL
  AND k.id IS NULL
  AND a.deleted_at IS NULL;

-- List specific anggota with orphaned Kabupaten references
SELECT a.id_anggota,
       a.npa,
       a.nama_lengkap,
       a.kota              AS missing_kabupaten_id,
       'Missing Kabupaten' AS issue
FROM t_anggota a
         LEFT JOIN t_kabupaten k ON a.kota = k.id
WHERE a.kota IS NOT NULL
  AND k.id IS NULL
  AND a.deleted_at IS NULL LIMIT 10;

-- Check for orphaned Provinsi references
SELECT 'Orphaned Provinsi' AS issue_type,
       COUNT(*) AS COUNT,
    GROUP_CONCAT(DISTINCT a.provinsi SEPARATOR ', ') AS orphaned_ids
FROM t_anggota a
    LEFT JOIN t_provinsi p
ON a.provinsi = p.id
WHERE a.provinsi IS NOT NULL
  AND p.id IS NULL
  AND a.deleted_at IS NULL;

-- Check for orphaned Kecamatan references
SELECT 'Orphaned Kecamatan' AS issue_type,
       COUNT(*) AS COUNT,
    GROUP_CONCAT(DISTINCT a.kecamatan SEPARATOR ', ') AS orphaned_ids
FROM t_anggota a
    LEFT JOIN t_kecamatan k
ON a.kecamatan = k.id
WHERE a.kecamatan IS NOT NULL
  AND k.id IS NULL
  AND a.deleted_at IS NULL;

-- Check for orphaned Desa references
SELECT 'Orphaned Desa' AS issue_type,
       COUNT(*) AS COUNT,
    GROUP_CONCAT(DISTINCT a.desa SEPARATOR ', ') AS orphaned_ids
FROM t_anggota a
    LEFT JOIN t_desa d
ON a.desa = d.id
WHERE a.desa IS NOT NULL
  AND d.id IS NULL
  AND a.deleted_at IS NULL;

-- Check for orphaned PW (Wilayah) references
SELECT 'Orphaned PW' AS issue_type,
       COUNT(*) AS COUNT,
    GROUP_CONCAT(DISTINCT a.pw SEPARATOR ', ') AS orphaned_ids
FROM t_anggota a
    LEFT JOIN t_pw w
ON a.pw = w.kd_pw
WHERE a.pw IS NOT NULL
  AND w.kd_pw IS NULL
  AND a.deleted_at IS NULL;

-- Check for orphaned PD (Daerah) references
SELECT 'Orphaned PD' AS issue_type,
       COUNT(*) AS COUNT,
    GROUP_CONCAT(DISTINCT a.pd SEPARATOR ', ') AS orphaned_ids
FROM t_anggota a
    LEFT JOIN t_pd d
ON a.pd = d.kd_pd
WHERE a.pd IS NOT NULL
  AND d.kd_pd IS NULL
  AND a.deleted_at IS NULL;

-- Check for orphaned PC (Cabang) references
SELECT 'Orphaned PC' AS issue_type,
       COUNT(*) AS COUNT,
    GROUP_CONCAT(DISTINCT a.pc SEPARATOR ', ') AS orphaned_ids
FROM t_anggota a
    LEFT JOIN t_pc C
ON a.pc = C.kd_pc
WHERE a.pc IS NOT NULL
  AND C.kd_pc IS NULL
  AND a.deleted_at IS NULL;

-- Check for orphaned Pendidikan references
SELECT 'Orphaned Pendidikan' AS issue_type,
       COUNT(*) AS COUNT,
    GROUP_CONCAT(DISTINCT a.pendidikan_terakhir SEPARATOR ', ') AS orphaned_ids
FROM t_anggota a
    LEFT JOIN t_master_pendidikan p
ON a.pendidikan_terakhir = p.id
WHERE a.pendidikan_terakhir IS NOT NULL
  AND p.id IS NULL
  AND a.deleted_at IS NULL;

-- Summary: Total anggota with any orphaned references
SELECT 'Total Anggota with Issues' AS summary,
       COUNT(DISTINCT a.id_anggota) AS COUNT
FROM t_anggota a
    LEFT JOIN t_kabupaten k
ON a.kota = k.id
    LEFT JOIN t_provinsi p ON a.provinsi = p.id
    LEFT JOIN t_kecamatan kec ON a.kecamatan = kec.id
    LEFT JOIN t_desa d ON a.desa = d.id
    LEFT JOIN t_pw w ON a.pw = w.kd_pw
    LEFT JOIN t_pd pd ON a.pd = pd.kd_pd
    LEFT JOIN t_pc pc ON a.pc = pc.kd_pc
    LEFT JOIN t_master_pendidikan jp ON a.pendidikan_terakhir = jp.id
WHERE a.deleted_at IS NULL
  AND (
    (a.kota IS NOT NULL
  AND k.id IS NULL)
   OR
    (a.provinsi IS NOT NULL
  AND p.id IS NULL)
   OR
    (a.kecamatan IS NOT NULL
  AND kec.id IS NULL)
   OR
    (a.desa IS NOT NULL
  AND d.id IS NULL)
   OR
    (a.pw IS NOT NULL
  AND w.kd_pw IS NULL)
   OR
    (a.pd IS NOT NULL
  AND pd.kd_pd IS NULL)
   OR
    (a.pc IS NOT NULL
  AND pc.kd_pc IS NULL)
   OR
    (a.pendidikan_terakhir IS NOT NULL
  AND jp.id IS NULL)
    );
