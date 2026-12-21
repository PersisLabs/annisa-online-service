-- Bersihkan referensi t_anggota yang tidak valid agar foreign key dari skema produksi bisa dipasang (issue #16).
-- Data dummy V38 memakai kode wilayah bertitik (mis. 32.01.01) dan nama jalan di kolom desa; sebagian baris lain
-- memakai kode PC/PD/PW yang tidak ada (mis. PD-XYZ, PW-1). Aturan di bawah HANYA menyentuh baris yang melanggar:
--   * Nilai asli disalin dulu ke t_anggota_fk_cleanup_backup.
--   * Wilayah: bila desa valid, kecamatan/kota/provinsi diturunkan dari desa. Bila desa tidak valid, dipilih desa
--     secara deterministik (CRC32 id_anggota) di dalam kecamatan, kota, atau provinsi lama yang masih valid,
--     dengan cadangan Jawa Barat (32); kecamatan/kota/provinsi lalu diturunkan dari desa itu.
--   * Organisasi: PC tidak valid diganti PC di dalam PD atau PW lama yang valid (cadangan: semua PC); PD/PW
--     diturunkan dari PC. Tanpa PC: PD tidak valid menjadi NULL, PW diturunkan dari PD, PW tidak valid menjadi NULL.
--   * pendidikan_terakhir tidak valid diganti nilai default 11.

-- 1. Cadangan nilai asli baris yang akan diubah
CREATE TABLE IF NOT EXISTS t_anggota_fk_cleanup_backup AS
SELECT a.id_anggota, a.provinsi, a.kota, a.kecamatan, a.desa, a.pc, a.pd, a.pw, a.pendidikan_terakhir,
       CURRENT_TIMESTAMP AS cleaned_at
FROM t_anggota a
WHERE NOT EXISTS (SELECT 1 FROM t_desa x WHERE x.id = a.desa)
   OR NOT EXISTS (SELECT 1 FROM t_kecamatan x WHERE x.id = a.kecamatan)
   OR NOT EXISTS (SELECT 1 FROM t_kabupaten x WHERE x.id = a.kota)
   OR NOT EXISTS (SELECT 1 FROM t_provinsi x WHERE x.id = a.provinsi)
   OR (a.pc IS NOT NULL AND NOT EXISTS (SELECT 1 FROM t_pc x WHERE x.kd_pc = a.pc))
   OR (a.pd IS NOT NULL AND NOT EXISTS (SELECT 1 FROM t_pd x WHERE x.kd_pd = a.pd))
   OR (a.pw IS NOT NULL AND NOT EXISTS (SELECT 1 FROM t_pw x WHERE x.kd_pw = a.pw))
   OR NOT EXISTS (SELECT 1 FROM t_master_pendidikan x WHERE x.id_tingkat_pendidikan = a.pendidikan_terakhir);

-- 2. Wilayah (tabel bantu biasa, bukan TEMPORARY, karena dirujuk lebih dari sekali per query): desa dengan rantai induk lengkap, diberi nomor per kecamatan (1), kota (2) dan provinsi (3)
DROP TABLE IF EXISTS tmp_fk_desa_valid;
CREATE TABLE tmp_fk_desa_valid AS
SELECT d.id AS desa, k.id AS kecamatan, b.id AS kota, p.id AS provinsi
FROM t_desa d
         JOIN t_kecamatan k ON k.id = d.kecamatan_id
         JOIN t_kabupaten b ON b.id = k.kabupaten_id
         JOIN t_provinsi p ON p.id = b.provinsi_id;
ALTER TABLE tmp_fk_desa_valid ADD PRIMARY KEY (desa);

DROP TABLE IF EXISTS tmp_fk_desa_pilihan;
CREATE TABLE tmp_fk_desa_pilihan AS
SELECT 1 AS lvl, kecamatan AS induk, desa, kecamatan, kota, provinsi,
       ROW_NUMBER() OVER (PARTITION BY kecamatan ORDER BY desa) AS rn, COUNT(*) OVER (PARTITION BY kecamatan) AS cnt
FROM tmp_fk_desa_valid
UNION ALL
SELECT 2, kota, desa, kecamatan, kota, provinsi,
       ROW_NUMBER() OVER (PARTITION BY kota ORDER BY desa), COUNT(*) OVER (PARTITION BY kota)
FROM tmp_fk_desa_valid
UNION ALL
SELECT 3, provinsi, desa, kecamatan, kota, provinsi,
       ROW_NUMBER() OVER (PARTITION BY provinsi ORDER BY desa), COUNT(*) OVER (PARTITION BY provinsi)
FROM tmp_fk_desa_valid;
ALTER TABLE tmp_fk_desa_pilihan ADD INDEX idx_pilihan (lvl, induk, rn);

-- 2a. Desa valid: turunkan kecamatan/kota/provinsi
UPDATE t_anggota a
    JOIN tmp_fk_desa_valid v ON v.desa = a.desa
SET a.kecamatan = v.kecamatan, a.kota = v.kota, a.provinsi = v.provinsi
WHERE a.kecamatan <> v.kecamatan AND NOT EXISTS (SELECT 1 FROM t_kecamatan x WHERE x.id = a.kecamatan)
   OR a.kota <> v.kota AND NOT EXISTS (SELECT 1 FROM t_kabupaten x WHERE x.id = a.kota)
   OR a.provinsi <> v.provinsi AND NOT EXISTS (SELECT 1 FROM t_provinsi x WHERE x.id = a.provinsi);

-- 2b. Desa tidak valid: pilih desa di kecamatan, lalu kota, lalu provinsi lama yang valid
UPDATE t_anggota a
    JOIN tmp_fk_desa_pilihan p ON p.lvl = 1 AND p.induk = a.kecamatan
SET a.desa = p.desa, a.kecamatan = p.kecamatan, a.kota = p.kota, a.provinsi = p.provinsi
WHERE p.rn = 1 + MOD(CRC32(a.id_anggota), p.cnt)
  AND NOT EXISTS (SELECT 1 FROM t_desa x WHERE x.id = a.desa);

UPDATE t_anggota a
    JOIN tmp_fk_desa_pilihan p ON p.lvl = 2 AND p.induk = a.kota
SET a.desa = p.desa, a.kecamatan = p.kecamatan, a.kota = p.kota, a.provinsi = p.provinsi
WHERE p.rn = 1 + MOD(CRC32(a.id_anggota), p.cnt)
  AND NOT EXISTS (SELECT 1 FROM t_desa x WHERE x.id = a.desa);

UPDATE t_anggota a
    JOIN tmp_fk_desa_pilihan p ON p.lvl = 3 AND p.induk = a.provinsi
SET a.desa = p.desa, a.kecamatan = p.kecamatan, a.kota = p.kota, a.provinsi = p.provinsi
WHERE p.rn = 1 + MOD(CRC32(a.id_anggota), p.cnt)
  AND NOT EXISTS (SELECT 1 FROM t_desa x WHERE x.id = a.desa);

UPDATE t_anggota a
    JOIN tmp_fk_desa_pilihan p ON p.lvl = 3 AND p.induk = '32'
SET a.desa = p.desa, a.kecamatan = p.kecamatan, a.kota = p.kota, a.provinsi = p.provinsi
WHERE p.rn = 1 + MOD(CRC32(a.id_anggota), p.cnt)
  AND NOT EXISTS (SELECT 1 FROM t_desa x WHERE x.id = a.desa);

-- 3. Organisasi: PC dengan rantai PD dan PW lengkap, diberi nomor per PD (1), PW (2) dan semua (3)
DROP TABLE IF EXISTS tmp_fk_pc_valid;
CREATE TABLE tmp_fk_pc_valid AS
SELECT c.kd_pc, d.kd_pd, w.kd_pw
FROM t_pc c
         JOIN t_pd d ON d.kd_pd = c.kd_pd
         JOIN t_pw w ON w.kd_pw = d.kd_pw;
ALTER TABLE tmp_fk_pc_valid ADD PRIMARY KEY (kd_pc);

DROP TABLE IF EXISTS tmp_fk_pc_pilihan;
CREATE TABLE tmp_fk_pc_pilihan AS
SELECT 1 AS lvl, kd_pd AS induk, kd_pc, kd_pd, kd_pw,
       ROW_NUMBER() OVER (PARTITION BY kd_pd ORDER BY kd_pc) AS rn, COUNT(*) OVER (PARTITION BY kd_pd) AS cnt
FROM tmp_fk_pc_valid
UNION ALL
SELECT 2, kd_pw, kd_pc, kd_pd, kd_pw, ROW_NUMBER() OVER (PARTITION BY kd_pw ORDER BY kd_pc), COUNT(*) OVER (PARTITION BY kd_pw)
FROM tmp_fk_pc_valid
UNION ALL
SELECT 3, '*', kd_pc, kd_pd, kd_pw, ROW_NUMBER() OVER (ORDER BY kd_pc), COUNT(*) OVER ()
FROM tmp_fk_pc_valid;
ALTER TABLE tmp_fk_pc_pilihan ADD INDEX idx_pilihan (lvl, induk, rn);

-- 3a. PC tidak valid: pilih PC di PD, lalu PW lama yang valid, lalu semua PC
UPDATE t_anggota a
    JOIN tmp_fk_pc_pilihan p ON p.lvl = 1 AND p.induk = a.pd
SET a.pc = p.kd_pc, a.pd = p.kd_pd, a.pw = p.kd_pw
WHERE p.rn = 1 + MOD(CRC32(a.id_anggota), p.cnt)
  AND a.pc IS NOT NULL AND NOT EXISTS (SELECT 1 FROM t_pc x WHERE x.kd_pc = a.pc);

UPDATE t_anggota a
    JOIN tmp_fk_pc_pilihan p ON p.lvl = 2 AND p.induk = a.pw
SET a.pc = p.kd_pc, a.pd = p.kd_pd, a.pw = p.kd_pw
WHERE p.rn = 1 + MOD(CRC32(a.id_anggota), p.cnt)
  AND a.pc IS NOT NULL AND NOT EXISTS (SELECT 1 FROM t_pc x WHERE x.kd_pc = a.pc);

UPDATE t_anggota a
    JOIN tmp_fk_pc_pilihan p ON p.lvl = 3 AND p.induk = '*'
SET a.pc = p.kd_pc, a.pd = p.kd_pd, a.pw = p.kd_pw
WHERE p.rn = 1 + MOD(CRC32(a.id_anggota), p.cnt)
  AND a.pc IS NOT NULL AND NOT EXISTS (SELECT 1 FROM t_pc x WHERE x.kd_pc = a.pc);

-- 3b. PC valid tetapi PD/PW tidak valid: turunkan dari PC
UPDATE t_anggota a
    JOIN tmp_fk_pc_valid v ON v.kd_pc = a.pc
SET a.pd = v.kd_pd, a.pw = v.kd_pw
WHERE (a.pd IS NOT NULL AND NOT EXISTS (SELECT 1 FROM t_pd x WHERE x.kd_pd = a.pd))
   OR (a.pw IS NOT NULL AND NOT EXISTS (SELECT 1 FROM t_pw x WHERE x.kd_pw = a.pw));

-- 3c. Tanpa PC: PD tidak valid dikosongkan, PW diturunkan dari PD, PW tidak valid dikosongkan
UPDATE t_anggota a
SET a.pd = NULL
WHERE a.pd IS NOT NULL AND NOT EXISTS (SELECT 1 FROM t_pd x WHERE x.kd_pd = a.pd);

UPDATE t_anggota a
    JOIN t_pd d ON d.kd_pd = a.pd
SET a.pw = d.kd_pw
WHERE a.pw IS NOT NULL AND NOT EXISTS (SELECT 1 FROM t_pw x WHERE x.kd_pw = a.pw)
  AND EXISTS (SELECT 1 FROM t_pw x WHERE x.kd_pw = d.kd_pw);

UPDATE t_anggota a
SET a.pw = NULL
WHERE a.pw IS NOT NULL AND NOT EXISTS (SELECT 1 FROM t_pw x WHERE x.kd_pw = a.pw);

-- 4. Pendidikan terakhir tidak valid: nilai default kolom
UPDATE t_anggota a
SET a.pendidikan_terakhir = 11
WHERE NOT EXISTS (SELECT 1 FROM t_master_pendidikan x WHERE x.id_tingkat_pendidikan = a.pendidikan_terakhir);

DROP TABLE IF EXISTS tmp_fk_desa_pilihan;
DROP TABLE IF EXISTS tmp_fk_desa_valid;
DROP TABLE IF EXISTS tmp_fk_pc_pilihan;
DROP TABLE IF EXISTS tmp_fk_pc_valid;
