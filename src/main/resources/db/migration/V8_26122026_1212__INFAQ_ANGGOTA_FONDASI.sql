-- Infaq anggota (Rp20.000/bulan) tahap 1: tarif, tanggal mulai kewajiban, masa jeda, role bendahara & izin.

-- 1. Tarif dengan tanggal berlaku: perubahan tarif kelak tidak mengubah kewajiban bulan-bulan sebelumnya.
CREATE TABLE IF NOT EXISTS `t_infaq_tarif` (
  `id` int unsigned NOT NULL AUTO_INCREMENT,
  `nominal` int unsigned NOT NULL,
  `berlaku_mulai` date NOT NULL COMMENT 'selalu tanggal 1',
  `keterangan` varchar(191) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `created_by` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `t_infaq_tarif_berlaku_mulai_unique` (`berlaku_mulai`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT IGNORE INTO `t_infaq_tarif` (`nominal`, `berlaku_mulai`, `keterangan`, `created_by`)
VALUES (20000, '2027-01-01', 'Infaq anggota bulanan', 'flyway');

-- 2. Bulan pertama kewajiban = MAX(1 Januari 2027, tanggal 1 bulan reg_date). Disimpan, bukan dihitung ulang,
--    agar koreksi reg_date tidak mengubah riwayat kewajiban.
ALTER TABLE `t_anggota` ADD COLUMN `tanggal_mulai_infaq` date DEFAULT NULL AFTER `reg_date`;

UPDATE `t_anggota`
SET `tanggal_mulai_infaq` = GREATEST(DATE '2027-01-01',
        COALESCE(CAST(DATE_FORMAT(`reg_date`, '%Y-%m-01') AS DATE), DATE '2027-01-01'))
WHERE `tanggal_mulai_infaq` IS NULL;

-- 3. Masa jeda: bulan [mulai, selesai) tidak wajib infaq (status selain ACTIVE/kosong). selesai NULL = masih berjalan.
CREATE TABLE IF NOT EXISTS `t_infaq_jeda` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `id_anggota` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL,
  `mulai` date NOT NULL COMMENT 'bulan pertama tidak wajib (tanggal 1)',
  `selesai` date DEFAULT NULL COMMENT 'bulan pertama wajib lagi (tanggal 1)',
  `alasan` varchar(191) COLLATE utf8mb4_unicode_ci NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `created_by` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `updated_at` timestamp NULL DEFAULT NULL,
  `updated_by` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `t_infaq_jeda_id_anggota_index` (`id_anggota`),
  CONSTRAINT `t_infaq_jeda_id_anggota_foreign` FOREIGN KEY (`id_anggota`) REFERENCES `t_anggota` (`id_anggota`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO `t_infaq_jeda` (`id_anggota`, `mulai`, `alasan`, `created_by`)
SELECT a.`id_anggota`, a.`tanggal_mulai_infaq`, CONCAT('Status ', a.`status_aktif`, ' saat fitur infaq dipasang'), 'flyway'
FROM `t_anggota` a
WHERE a.`status_aktif` IS NOT NULL AND a.`status_aktif` <> '' AND a.`status_aktif` <> 'ACTIVE'
  AND NOT EXISTS (SELECT 1 FROM `t_infaq_jeda` j WHERE j.`id_anggota` = a.`id_anggota`);

-- 4. Role bendahara per tingkat; cakupan wilayah mengikuti akhiran nama role (_pp/_pw/_pd/_pc).
INSERT INTO `t_role` (`name`, `display_name`, `description`, `status_aktif`, `created_at`, `created_by`, `deleted`)
SELECT b.`name`, b.`display_name`, b.`description`, 1, NOW(), 'flyway', 0
FROM (SELECT 'bendahara_pp' AS `name`, 'Bendahara PP' AS `display_name`, 'Mencatat & memverifikasi infaq anggota se-Indonesia' AS `description`
      UNION ALL SELECT 'bendahara_pw', 'Bendahara PW', 'Mencatat & memverifikasi infaq anggota se-PW'
      UNION ALL SELECT 'bendahara_pd', 'Bendahara PD', 'Mencatat & memverifikasi infaq anggota se-PD'
      UNION ALL SELECT 'bendahara_pc', 'Bendahara PC', 'Mencatat & memverifikasi infaq anggota se-PC') b
WHERE NOT EXISTS (SELECT 1 FROM `t_role` r WHERE r.`name` = b.`name`);

-- 5. Izin. superadmin selalu lolos. INSERT IGNORE: tidak menimpa izin yang sudah ada.
INSERT IGNORE INTO `t_permission_role` (`role_id`, `module`, `permission`, `created_at`, `created_by`, `deleted`)
SELECT r.`id_role`, p.`module`, p.`permission`, NOW(), 'flyway', 0
FROM `t_role` r
JOIN (SELECT 'dashboard' AS `module`, 'read' AS `permission`
      UNION ALL SELECT 'infaq', 'read'
      UNION ALL SELECT 'infaq', 'create'
      UNION ALL SELECT 'infaq', 'verify'
      UNION ALL SELECT 'infaq', 'cancel'
      UNION ALL SELECT 'infaq', 'report') p
WHERE r.`name` IN ('bendahara_pp', 'bendahara_pw', 'bendahara_pd', 'bendahara_pc');

INSERT IGNORE INTO `t_permission_role` (`role_id`, `module`, `permission`, `created_at`, `created_by`, `deleted`)
SELECT r.`id_role`, 'infaq', p.`permission`, NOW(), 'flyway', 0
FROM `t_role` r
JOIN (SELECT 'read' AS `permission` UNION ALL SELECT 'create' UNION ALL SELECT 'verify'
      UNION ALL SELECT 'cancel' UNION ALL SELECT 'report' UNION ALL SELECT 'tarif') p
WHERE r.`name` = 'admin_pp';
