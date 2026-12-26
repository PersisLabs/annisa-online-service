-- Catatan pengingat tunggakan infaq yang sudah terkirim: satu baris per anggota per bulan pengingat,
-- agar pengiriman terjadwal yang diulang (mis. aplikasi restart) tidak mengirim dua kali.
CREATE TABLE IF NOT EXISTS `t_infaq_pengingat` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `id_anggota` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL,
  `periode` date NOT NULL COMMENT 'Bulan pengingat (tanggal 1)',
  `bulan_tunggak` int NOT NULL,
  `nominal_tunggak` bigint NOT NULL,
  `kanal` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'WA, EMAIL atau WA,EMAIL',
  `dikirim_pada` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `t_infaq_pengingat_anggota_periode_unique` (`id_anggota`, `periode`),
  KEY `t_infaq_pengingat_periode_index` (`periode`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
