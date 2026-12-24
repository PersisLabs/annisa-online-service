-- e-Syahadah TAM (PKP 2): pola sama dengan e-Syahadah PKP1. Di aplikasi Laravel tabel ini belum pernah dibuat
-- (ApprovalPkp2Processor merujuk model EsyahadahPKP2 yang tidak ada), jadi dibuat baru di sini.
CREATE TABLE IF NOT EXISTS `t_esyahadah_pkp2` (
  `id` int NOT NULL AUTO_INCREMENT,
  `id_pkp2` varchar(191) COLLATE utf8mb4_unicode_ci NOT NULL,
  `tahun` int NOT NULL,
  `bulan` int NOT NULL,
  `no_urut` varchar(191) COLLATE utf8mb4_unicode_ci NOT NULL,
  `created_at` timestamp NULL DEFAULT NULL,
  `updated_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `t_esyahadah_pkp2_no_urut_unique` (`no_urut`),
  KEY `t_esyahadah_pkp2_id_pkp2_index` (`id_pkp2`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `t_temp_last_no_urut_esyahadah_pkp2` (
  `id` int NOT NULL AUTO_INCREMENT,
  `id_anggota` varchar(191) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `year` int DEFAULT NULL,
  `counter` int DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
