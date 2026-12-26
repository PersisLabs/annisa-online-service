-- Infaq anggota tahap 2: pembayaran, alokasi ke bulan, dan jejak audit. Data keuangan tidak diedit/dihapus;
-- koreksi lewat status DIBATALKAN (alokasi dinonaktifkan) dengan alasan.

CREATE TABLE IF NOT EXISTS `t_infaq_pembayaran` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `no_transaksi` varchar(30) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `id_anggota` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL,
  `npa` varchar(10) COLLATE utf8mb4_unicode_ci NOT NULL,
  `tanggal_bayar` date NOT NULL,
  `jumlah` int unsigned NOT NULL,
  `jumlah_bulan` smallint unsigned NOT NULL,
  `metode` enum('TUNAI','TRANSFER') COLLATE utf8mb4_unicode_ci NOT NULL,
  `catatan` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `status` enum('MENUNGGU','TERVERIFIKASI','DITOLAK','DIBATALKAN') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'MENUNGGU',
  `sumber` enum('BENDAHARA','ANGGOTA') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'BENDAHARA',
  `bukti` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT 'kunci objek S3 bukti transfer',
  `kd_pw` varchar(10) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT 'wilayah saat transaksi',
  `kd_pd` varchar(10) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `kd_pc` varchar(10) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `dicatat_oleh` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `dicatat_pada` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `diverifikasi_oleh` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `diverifikasi_pada` timestamp NULL DEFAULT NULL,
  `dibatalkan_oleh` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `dibatalkan_pada` timestamp NULL DEFAULT NULL,
  `alasan` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT 'alasan tolak/batal',
  PRIMARY KEY (`id`),
  UNIQUE KEY `t_infaq_pembayaran_no_transaksi_unique` (`no_transaksi`),
  KEY `t_infaq_pembayaran_id_anggota_index` (`id_anggota`),
  KEY `t_infaq_pembayaran_status_index` (`status`),
  KEY `t_infaq_pembayaran_tanggal_bayar_index` (`tanggal_bayar`),
  CONSTRAINT `t_infaq_pembayaran_id_anggota_foreign` FOREIGN KEY (`id_anggota`) REFERENCES `t_anggota` (`id_anggota`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Satu baris per bulan yang dilunasi. kunci_aktif unik: satu bulan hanya bisa terikat ke satu pembayaran aktif.
CREATE TABLE IF NOT EXISTS `t_infaq_alokasi` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `id_pembayaran` bigint unsigned NOT NULL,
  `id_anggota` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL,
  `periode` date NOT NULL COMMENT 'tanggal 1 bulan yang dibayar',
  `nominal` int unsigned NOT NULL,
  `aktif` tinyint(1) NOT NULL DEFAULT '1',
  `kunci_aktif` varchar(60) COLLATE utf8mb4_unicode_ci
      GENERATED ALWAYS AS (CASE WHEN `aktif` = 1 THEN CONCAT(`id_anggota`, '|', `periode`) END) STORED,
  PRIMARY KEY (`id`),
  UNIQUE KEY `t_infaq_alokasi_kunci_aktif_unique` (`kunci_aktif`),
  KEY `t_infaq_alokasi_anggota_periode_index` (`id_anggota`, `periode`),
  CONSTRAINT `t_infaq_alokasi_id_pembayaran_foreign` FOREIGN KEY (`id_pembayaran`) REFERENCES `t_infaq_pembayaran` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `t_infaq_audit` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `entitas` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL,
  `id_entitas` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `aksi` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL,
  `data_lama` json DEFAULT NULL,
  `data_baru` json DEFAULT NULL,
  `oleh` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `ip` varchar(45) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `waktu` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `t_infaq_audit_entitas_index` (`entitas`, `id_entitas`),
  KEY `t_infaq_audit_waktu_index` (`waktu`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
