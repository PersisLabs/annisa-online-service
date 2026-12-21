-- Disusun dari skema produksi `annisaOnline` (struktur saja, tanpa data) sebagai acuan database dev.
-- Lihat issue #16. Jangan diubah setelah dijalankan; buat migrasi baru untuk perubahan berikutnya.

SET FOREIGN_KEY_CHECKS = 0;

CREATE TABLE IF NOT EXISTS `t_anggota_mutasi` (
  `id_mutasi` int NOT NULL AUTO_INCREMENT,
  `id_anggota` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL,
  `asal` varchar(10) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `tujuan` varchar(10) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `tanggal_mutasi` datetime DEFAULT NULL,
  `path_s3` varchar(191) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `deleted_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`id_mutasi`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `t_anggota_tafiq` (
  `id_tafiq` int NOT NULL AUTO_INCREMENT,
  `id_anggota` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL,
  `tanggal_masuk` date NOT NULL,
  `tanggal_selesai` date NOT NULL,
  `lokasi` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `deleted_at` timestamp NULL DEFAULT NULL,
  `id_esyahadah` int DEFAULT NULL,
  `level_tafiq` enum('MARUF','PKP','TAM','PRAMARUF') COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  PRIMARY KEY (`id_tafiq`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `t_caang` (
  `id_caang` int NOT NULL AUTO_INCREMENT,
  `created_date` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `last_updated` datetime NOT NULL,
  `nama_lengkap` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `tempat_lahir` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `gol_darah` varchar(3) COLLATE utf8mb4_unicode_ci NOT NULL,
  `tanggal_lahir` date NOT NULL,
  `status_merital` enum('SINGLE','MENIKAH','DUDA') COLLATE utf8mb4_unicode_ci NOT NULL,
  `pekerjaan` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `foto` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `alamat` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `provinsi` varchar(10) COLLATE utf8mb4_unicode_ci NOT NULL,
  `kota` varchar(10) COLLATE utf8mb4_unicode_ci NOT NULL,
  `kecamatan` varchar(10) COLLATE utf8mb4_unicode_ci NOT NULL,
  `desa` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `no_telpon` varchar(15) COLLATE utf8mb4_unicode_ci NOT NULL,
  `no_telpon2` varchar(15) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `email` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `pendidikan_terakhir` int DEFAULT NULL,
  `reg_date` datetime NOT NULL,
  `deleted_at` timestamp NULL DEFAULT NULL,
  `pw` varchar(10) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `pd` varchar(10) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `pc` varchar(10) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `pj` varchar(10) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `nama_pj` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `status` enum('INIT','APPROVED_BY_PC','APPROVED_BY_PD','APPROVED_BY_PW','APPROVED_BY_PP') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'INIT',
  `status_kelulusan` enum('BELUM_DITENTUKAN','LULUS','TIDAK_LULUS') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'BELUM_DITENTUKAN',
  `tempat_maruf` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `tanggal_maruf_start` date NOT NULL,
  `tanggal_maruf_end` date NOT NULL,
  PRIMARY KEY (`id_caang`),
  KEY `t_caang_provinsi_foreign` (`provinsi`),
  KEY `t_caang_kota_foreign` (`kota`),
  KEY `t_caang_kecamatan_foreign` (`kecamatan`),
  KEY `t_caang_desa_foreign` (`desa`),
  CONSTRAINT `t_caang_desa_foreign` FOREIGN KEY (`desa`) REFERENCES `t_desa` (`id`) ON DELETE CASCADE,
  CONSTRAINT `t_caang_kecamatan_foreign` FOREIGN KEY (`kecamatan`) REFERENCES `t_kecamatan` (`id`) ON DELETE CASCADE,
  CONSTRAINT `t_caang_kota_foreign` FOREIGN KEY (`kota`) REFERENCES `t_kabupaten` (`id`) ON DELETE CASCADE,
  CONSTRAINT `t_caang_provinsi_foreign` FOREIGN KEY (`provinsi`) REFERENCES `t_provinsi` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `t_caang_keluarga` (
  `id_keluarga` int NOT NULL AUTO_INCREMENT,
  `id_caang` int NOT NULL,
  `nama_keluarga` varchar(70) COLLATE utf8mb4_unicode_ci NOT NULL,
  `hubungan` enum('Ayah','Ibu','Istri','Suami','Anak') COLLATE utf8mb4_unicode_ci NOT NULL,
  `jumlah_anak` int DEFAULT NULL,
  `alamat` text COLLATE utf8mb4_unicode_ci,
  `deleted_at` timestamp NULL DEFAULT NULL,
  `keterangan` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `status_anggota` enum('Anggota','Bukan Anggota') COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id_keluarga`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `t_caang_organisasi` (
  `id_organisasi` int NOT NULL AUTO_INCREMENT,
  `id_caang` int NOT NULL,
  `nama_organisasi` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `jabatan` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `tingkat` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `tahun_mulai` int DEFAULT NULL,
  `tahun_selesai` int DEFAULT NULL,
  `deleted_at` timestamp NULL DEFAULT NULL,
  `lokasi` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id_organisasi`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `t_caang_pendidikan` (
  `id_pendidikan` int NOT NULL AUTO_INCREMENT,
  `id_caang` int NOT NULL,
  `id_master_pendidikan` smallint NOT NULL,
  `instansi` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `jurusan` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `tahun_masuk` int NOT NULL,
  `tahun_keluar` int NOT NULL,
  `jenis_pendidikan` enum('Formal','Non Formal') COLLATE utf8mb4_unicode_ci DEFAULT 'Formal',
  PRIMARY KEY (`id_pendidikan`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `t_document` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `id_anggota` varchar(191) COLLATE utf8mb4_unicode_ci NOT NULL,
  `path_folder` text COLLATE utf8mb4_unicode_ci,
  `path` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `filetype` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `created_at` timestamp NULL DEFAULT NULL,
  `updated_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `t_esyahadah_maruf` (
  `id` int NOT NULL AUTO_INCREMENT,
  `id_anggota` varchar(191) COLLATE utf8mb4_unicode_ci NOT NULL,
  `tahun` int NOT NULL,
  `bulan` int NOT NULL,
  `no_urut` varchar(191) COLLATE utf8mb4_unicode_ci NOT NULL,
  `tempat_maruf` varchar(191) COLLATE utf8mb4_unicode_ci NOT NULL,
  `tanggal_maruf` datetime NOT NULL,
  `created_at` timestamp NULL DEFAULT NULL,
  `updated_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `t_esyahadah_muhadloroh` (
  `id` int NOT NULL AUTO_INCREMENT,
  `id_muhadloroh` varchar(191) COLLATE utf8mb4_unicode_ci NOT NULL,
  `tahun` int NOT NULL,
  `bulan` int NOT NULL,
  `tempat_maruf` varchar(191) COLLATE utf8mb4_unicode_ci NOT NULL,
  `tanggal_maruf` datetime NOT NULL,
  `no_urut` varchar(191) COLLATE utf8mb4_unicode_ci NOT NULL,
  `created_at` timestamp NULL DEFAULT NULL,
  `updated_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `t_esyahadah_muhadloroh_no_urut_unique` (`no_urut`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `t_esyahadah_pkp1` (
  `id` int NOT NULL AUTO_INCREMENT,
  `id_pkp1` varchar(191) COLLATE utf8mb4_unicode_ci NOT NULL,
  `tahun` int NOT NULL,
  `bulan` int NOT NULL,
  `no_urut` varchar(191) COLLATE utf8mb4_unicode_ci NOT NULL,
  `created_at` timestamp NULL DEFAULT NULL,
  `updated_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `t_esyahadah_pkp1_no_urut_unique` (`no_urut`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `t_esyahadah_pramaruf` (
  `id` int NOT NULL AUTO_INCREMENT,
  `id_muhadloroh` varchar(191) COLLATE utf8mb4_unicode_ci NOT NULL,
  `tahun` int NOT NULL,
  `bulan` int NOT NULL,
  `tempat_maruf` varchar(191) COLLATE utf8mb4_unicode_ci NOT NULL,
  `tanggal_maruf` datetime NOT NULL,
  `no_urut` varchar(191) COLLATE utf8mb4_unicode_ci NOT NULL,
  `created_at` timestamp NULL DEFAULT NULL,
  `updated_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `t_esyahadah_pramaruf_no_urut_unique` (`no_urut`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `t_funwalk_registrasi` (
  `id` int unsigned NOT NULL AUTO_INCREMENT,
  `registration_id` varchar(4) COLLATE utf8mb4_unicode_ci NOT NULL,
  `status_anggota` enum('anggota','bukan_anggota','simpatisan','otonom','umum') COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `npa` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `nama_lengkap` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `no_hp` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `email` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `jenis_kelamin` enum('L','P') COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `usia` tinyint unsigned DEFAULT NULL,
  `checked_in_at` timestamp NULL DEFAULT NULL,
  `nama_pc` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `nama_pendamping` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `no_kontak_pendamping` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `created_at` timestamp NULL DEFAULT NULL,
  `updated_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `t_funwalk_registrasi_registration_id_unique` (`registration_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `t_her_registration` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `name` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `email` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `npa` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `phone_number` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `path_folder` text COLLATE utf8mb4_unicode_ci,
  `path_excel` text COLLATE utf8mb4_unicode_ci,
  `path_image` text COLLATE utf8mb4_unicode_ci,
  `deleted_at` timestamp NULL DEFAULT NULL,
  `created_at` timestamp NULL DEFAULT NULL,
  `updated_at` timestamp NULL DEFAULT NULL,
  `status` enum('SUBMITTED','APPROVED','REJECTED') COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `t_her_registration_file` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `her_registration_id` int NOT NULL,
  `path_folder` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `path` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `filetype` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `created_at` timestamp NULL DEFAULT NULL,
  `updated_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `t_master_training` (
  `id_training` int NOT NULL AUTO_INCREMENT,
  `nama_training` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL,
  `id_otonom` smallint NOT NULL,
  PRIMARY KEY (`id_training`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `t_muhadloroh` (
  `id_muhadloroh` int NOT NULL AUTO_INCREMENT,
  `created_date` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `last_updated` datetime NOT NULL,
  `nama_lengkap` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `tempat_lahir` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `gol_darah` varchar(3) COLLATE utf8mb4_unicode_ci NOT NULL,
  `tanggal_lahir` date NOT NULL,
  `status_merital` enum('SINGLE','MENIKAH','JANDA') COLLATE utf8mb4_unicode_ci NOT NULL,
  `pekerjaan` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `foto` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `alamat` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `provinsi` varchar(10) COLLATE utf8mb4_unicode_ci NOT NULL,
  `kota` varchar(10) COLLATE utf8mb4_unicode_ci NOT NULL,
  `kecamatan` varchar(10) COLLATE utf8mb4_unicode_ci NOT NULL,
  `desa` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `no_telpon` varchar(15) COLLATE utf8mb4_unicode_ci NOT NULL,
  `no_telpon2` varchar(15) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `email` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `pendidikan_terakhir` int DEFAULT NULL,
  `reg_date` datetime NOT NULL,
  `pw` varchar(10) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `pd` varchar(10) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `pc` varchar(10) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `pj` varchar(10) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `nama_pj` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `tempat_maruf` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `tanggal_maruf_start` date NOT NULL,
  `tanggal_maruf_end` date NOT NULL,
  `status` enum('INIT','APPROVED_BY_PC','APPROVED_BY_PD','APPROVED_BY_PW','APPROVED_BY_PP') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'INIT',
  `path_s3` varchar(191) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `deleted_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`id_muhadloroh`),
  KEY `t_muhadloroh_provinsi_foreign` (`provinsi`),
  KEY `t_muhadloroh_kota_foreign` (`kota`),
  KEY `t_muhadloroh_kecamatan_foreign` (`kecamatan`),
  KEY `t_muhadloroh_desa_foreign` (`desa`),
  CONSTRAINT `t_muhadloroh_desa_foreign` FOREIGN KEY (`desa`) REFERENCES `t_desa` (`id`) ON DELETE CASCADE,
  CONSTRAINT `t_muhadloroh_kecamatan_foreign` FOREIGN KEY (`kecamatan`) REFERENCES `t_kecamatan` (`id`) ON DELETE CASCADE,
  CONSTRAINT `t_muhadloroh_kota_foreign` FOREIGN KEY (`kota`) REFERENCES `t_kabupaten` (`id`) ON DELETE CASCADE,
  CONSTRAINT `t_muhadloroh_provinsi_foreign` FOREIGN KEY (`provinsi`) REFERENCES `t_provinsi` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `t_muhadloroh_keluarga` (
  `id_keluarga` int NOT NULL AUTO_INCREMENT,
  `id_muhadloroh` int NOT NULL,
  `nama_keluarga` varchar(70) COLLATE utf8mb4_unicode_ci NOT NULL,
  `hubungan` enum('Ayah','Ibu','Istri','Suami','Anak') COLLATE utf8mb4_unicode_ci NOT NULL,
  `jumlah_anak` int DEFAULT NULL,
  `alamat` text COLLATE utf8mb4_unicode_ci,
  `deleted_at` timestamp NULL DEFAULT NULL,
  `keterangan` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `status_anggota` enum('Anggota','Bukan Anggota') COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id_keluarga`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `t_muhadloroh_organisasi` (
  `id_organisasi` int NOT NULL AUTO_INCREMENT,
  `id_muhadloroh` int NOT NULL,
  `nama_organisasi` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `jabatan` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `tingkat` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `tahun_mulai` int DEFAULT NULL,
  `tahun_selesai` int DEFAULT NULL,
  `deleted_at` timestamp NULL DEFAULT NULL,
  `lokasi` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id_organisasi`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `t_muhadloroh_pendidikan` (
  `id_pendidikan` int NOT NULL AUTO_INCREMENT,
  `id_muhadloroh` int NOT NULL,
  `id_master_pendidikan` smallint NOT NULL,
  `instansi` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `jurusan` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `tahun_masuk` int NOT NULL,
  `tahun_keluar` int NOT NULL,
  `jenis_pendidikan` enum('Formal','Non Formal') COLLATE utf8mb4_unicode_ci DEFAULT 'Formal',
  PRIMARY KEY (`id_pendidikan`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `t_muktamar13_acara` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `nama` varchar(150) COLLATE utf8mb4_unicode_ci NOT NULL,
  `waktu_mulai` datetime DEFAULT NULL,
  `tempat` varchar(150) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `komisi` varchar(1) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `aktif` tinyint(1) NOT NULL DEFAULT '1',
  `dibuat_oleh` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `created_at` timestamp NULL DEFAULT NULL,
  `updated_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `t_muktamar13_kandidat` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `nomor_urut` smallint unsigned DEFAULT NULL,
  `nama` varchar(150) COLLATE utf8mb4_unicode_ci NOT NULL,
  `foto_path` varchar(191) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `suara` int unsigned NOT NULL DEFAULT '0',
  `created_at` timestamp NULL DEFAULT NULL,
  `updated_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `t_muktamar13_kehadiran` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `acara_id` bigint unsigned NOT NULL,
  `pendaftar_type` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `pendaftar_id` bigint unsigned NOT NULL,
  `npa` varchar(30) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `nama_lengkap` varchar(150) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `checked_in_at` timestamp NULL DEFAULT NULL,
  `checked_in_by` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `created_at` timestamp NULL DEFAULT NULL,
  `updated_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `muktamar13_kehadiran_unik` (`acara_id`,`pendaftar_type`,`pendaftar_id`),
  KEY `muktamar13_kehadiran_pendaftar` (`pendaftar_type`,`pendaftar_id`),
  KEY `t_muktamar13_kehadiran_checked_in_at_index` (`checked_in_at`),
  CONSTRAINT `t_muktamar13_kehadiran_acara_id_foreign` FOREIGN KEY (`acara_id`) REFERENCES `t_muktamar13_acara` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `t_muktamar13_kuota` (
  `id` int unsigned NOT NULL AUTO_INCREMENT,
  `jenjang` varchar(10) COLLATE utf8mb4_unicode_ci NOT NULL,
  `kd_wilayah` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL,
  `kuota_peserta` smallint unsigned NOT NULL DEFAULT '0',
  `kuota_peninjau` smallint unsigned NOT NULL DEFAULT '0',
  `keterangan` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `created_at` timestamp NULL DEFAULT NULL,
  `updated_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `t_muktamar13_kuota_jenjang_kd_wilayah_unique` (`jenjang`,`kd_wilayah`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `t_muktamar13_panitia` (
  `id` int unsigned NOT NULL AUTO_INCREMENT,
  `kode_tiket` varchar(12) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `kategori` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL,
  `id_anggota` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `npa` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `npa_niat` varchar(30) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `nama_lengkap` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `no_hp` varchar(30) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `email` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `foto` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `kd_pw` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `nama_pw` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `kd_pd` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `nama_pd` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `kd_pc` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `nama_pc` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `bagian` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL,
  `created_at` timestamp NULL DEFAULT NULL,
  `updated_at` timestamp NULL DEFAULT NULL,
  `checked_in_at` timestamp NULL DEFAULT NULL,
  `checked_in_by` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `t_muktamar13_panitia_id_anggota_unique` (`id_anggota`),
  UNIQUE KEY `t_muktamar13_panitia_kode_tiket_unique` (`kode_tiket`),
  KEY `t_muktamar13_panitia_npa_index` (`npa`),
  KEY `t_muktamar13_panitia_no_hp_index` (`no_hp`),
  KEY `t_muktamar13_panitia_bagian_index` (`bagian`),
  KEY `t_muktamar13_panitia_checked_in_at_index` (`checked_in_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `t_muktamar13_penggembira` (
  `id` int unsigned NOT NULL AUTO_INCREMENT,
  `kode_tiket` varchar(12) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `kategori` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL,
  `id_anggota` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `npa` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `nama_lengkap` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `no_hp` varchar(30) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `email` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `kd_pw` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `nama_pw` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `kd_pd` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `nama_pd` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `kd_pc` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `nama_pc` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `created_at` timestamp NULL DEFAULT NULL,
  `updated_at` timestamp NULL DEFAULT NULL,
  `checked_in_at` timestamp NULL DEFAULT NULL,
  `checked_in_by` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `t_muktamar13_penggembira_id_anggota_unique` (`id_anggota`),
  UNIQUE KEY `t_muktamar13_penggembira_kode_tiket_unique` (`kode_tiket`),
  KEY `t_muktamar13_penggembira_npa_index` (`npa`),
  KEY `t_muktamar13_penggembira_no_hp_index` (`no_hp`),
  KEY `t_muktamar13_penggembira_checked_in_at_index` (`checked_in_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `t_muktamar13_pergantian` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `peserta_id` int unsigned NOT NULL,
  `status` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `komisi` varchar(1) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `utusan` varchar(10) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `kode_tiket_lama` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `id_anggota_lama` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `npa_lama` varchar(30) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `nama_lama` varchar(150) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `no_hp_lama` varchar(30) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `email_lama` varchar(150) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `id_anggota_baru` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `npa_baru` varchar(30) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `nama_baru` varchar(150) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `alasan` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `diganti_oleh` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `created_at` timestamp NULL DEFAULT NULL,
  `updated_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `t_muktamar13_pergantian_peserta_id_index` (`peserta_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `t_muktamar13_peserta` (
  `id` int unsigned NOT NULL AUTO_INCREMENT,
  `kode_tiket` varchar(12) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `id_anggota` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `npa` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL,
  `nama_lengkap` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `no_hp` varchar(30) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `email` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `kd_pw` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `nama_pw` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `kd_pd` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `nama_pd` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `kd_pc` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `nama_pc` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `komisi` char(1) COLLATE utf8mb4_unicode_ci NOT NULL,
  `didaftarkan_oleh` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `created_at` timestamp NULL DEFAULT NULL,
  `updated_at` timestamp NULL DEFAULT NULL,
  `checked_in_at` timestamp NULL DEFAULT NULL,
  `checked_in_by` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `nametag_terkirim_at` timestamp NULL DEFAULT NULL,
  `status` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'peserta',
  `utusan` varchar(10) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `pengingat_foto_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `t_muktamar13_peserta_id_anggota_unique` (`id_anggota`),
  UNIQUE KEY `t_muktamar13_peserta_kode_tiket_unique` (`kode_tiket`),
  KEY `t_muktamar13_peserta_npa_index` (`npa`),
  KEY `t_muktamar13_peserta_checked_in_at_index` (`checked_in_at`),
  KEY `t_muktamar13_peserta_status_index` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `t_muktamar13_suara_log` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `kandidat_id` bigint unsigned DEFAULT NULL,
  `nama_kandidat` varchar(150) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `aksi` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL,
  `suara_setelah` int unsigned DEFAULT NULL,
  `oleh` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `created_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `t_muktamar13_suara_log_kandidat_id_index` (`kandidat_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `t_muktamar13_tasykil_lhk` (
  `id` int unsigned NOT NULL AUTO_INCREMENT,
  `kode_tiket` varchar(12) COLLATE utf8mb4_unicode_ci NOT NULL,
  `kategori` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL,
  `id_anggota` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `npa` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `nama_lengkap` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `nama_lhk` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `amanah` varchar(150) COLLATE utf8mb4_unicode_ci NOT NULL,
  `no_hp` varchar(30) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `email` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `nama_pw` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `nama_pd` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `nama_pc` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `checked_in_at` timestamp NULL DEFAULT NULL,
  `checked_in_by` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `created_at` timestamp NULL DEFAULT NULL,
  `updated_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `t_muktamar13_tasykil_lhk_kode_tiket_unique` (`kode_tiket`),
  UNIQUE KEY `t_muktamar13_tasykil_lhk_id_anggota_unique` (`id_anggota`),
  KEY `t_muktamar13_tasykil_lhk_npa_index` (`npa`),
  KEY `t_muktamar13_tasykil_lhk_no_hp_index` (`no_hp`),
  KEY `t_muktamar13_tasykil_lhk_checked_in_at_index` (`checked_in_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `t_muktamar13_undangan` (
  `id` int unsigned NOT NULL AUTO_INCREMENT,
  `kode_tiket` varchar(12) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `kategori` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL,
  `npa_niat` varchar(30) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `nama_lengkap` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `delegasi` varchar(150) COLLATE utf8mb4_unicode_ci NOT NULL,
  `no_hp` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL,
  `email` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `created_at` timestamp NULL DEFAULT NULL,
  `updated_at` timestamp NULL DEFAULT NULL,
  `checked_in_at` timestamp NULL DEFAULT NULL,
  `checked_in_by` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `t_muktamar13_undangan_no_hp_unique` (`no_hp`),
  UNIQUE KEY `t_muktamar13_undangan_kode_tiket_unique` (`kode_tiket`),
  KEY `t_muktamar13_undangan_kategori_index` (`kategori`),
  KEY `t_muktamar13_undangan_checked_in_at_index` (`checked_in_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `t_pkp1` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `npa` varchar(7) COLLATE utf8mb4_unicode_ci NOT NULL,
  `lokasi` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `tanggal_pkp` datetime NOT NULL,
  `kepemimpinan` enum('A','B','C','D') COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `manajemen_organisasi` enum('A','B','C','D') COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `teknik_menyelesaikan_masalah` enum('A','B','C','D') COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `status` enum('INIT','APPROVED_BY_PC','APPROVED_BY_PD','APPROVED_BY_PW','APPROVED_BY_PP') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'INIT',
  `created_at` timestamp NULL DEFAULT NULL,
  `updated_at` timestamp NULL DEFAULT NULL,
  `deleted_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `t_pkp2` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `npa` varchar(7) COLLATE utf8mb4_unicode_ci NOT NULL,
  `lokasi` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `tanggal_pkp` datetime NOT NULL,
  `teknik_seni_memimpin` enum('A','B','C','D') COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `teknik_memberi_motivasi` enum('A','B','C','D') COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `dinamika_kelompok` enum('A','B','C','D') COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `teknik_menyelesaikan_masalah` enum('A','B','C','D') COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `status` enum('INIT','APPROVED_BY_PC','APPROVED_BY_PD','APPROVED_BY_PW','APPROVED_BY_PP') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'INIT',
  `created_at` timestamp NULL DEFAULT NULL,
  `updated_at` timestamp NULL DEFAULT NULL,
  `deleted_at` timestamp NULL DEFAULT NULL,
  `tanggal_pkp_end` datetime DEFAULT NULL,
  `team_building` enum('A','B','C','D') COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `trainer_skill` enum('A','B','C','D') COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `eksplorasi_minat_bakat` enum('A','B','C','D') COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `diskusi` enum('A','B','C','D') COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `t_pkp2_file` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `id_pkp2` int NOT NULL,
  `path_folder` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `path` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `filetype` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `created_at` timestamp NULL DEFAULT NULL,
  `updated_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `t_rekap_caang` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `npa` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `name` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `email` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `phone_number` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `jumlah` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `tanggal_maruf` date NOT NULL,
  `path_folder` text COLLATE utf8mb4_unicode_ci,
  `path_excel` text COLLATE utf8mb4_unicode_ci,
  `path_image` text COLLATE utf8mb4_unicode_ci,
  `deleted_at` timestamp NULL DEFAULT NULL,
  `created_at` timestamp NULL DEFAULT NULL,
  `updated_at` timestamp NULL DEFAULT NULL,
  `status` enum('SUBMITTED','APPROVED','REJECTED') COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `t_rekap_caang_file` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `rekap_caang_id` int NOT NULL,
  `path_folder` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `path` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `filetype` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `created_at` timestamp NULL DEFAULT NULL,
  `updated_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `t_rekap_muhadloroh` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `npa` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `name` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `email` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `phone_number` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `jumlah` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `tanggal_maruf` date NOT NULL,
  `path_folder` text COLLATE utf8mb4_unicode_ci,
  `path_excel` text COLLATE utf8mb4_unicode_ci,
  `path_image` text COLLATE utf8mb4_unicode_ci,
  `deleted_at` timestamp NULL DEFAULT NULL,
  `created_at` timestamp NULL DEFAULT NULL,
  `updated_at` timestamp NULL DEFAULT NULL,
  `status` enum('SUBMITTED','APPROVED','REJECTED') COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `t_rekap_muhadloroh_file` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `rekap_muhadloroh_id` int NOT NULL,
  `path_folder` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `path` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `filetype` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `created_at` timestamp NULL DEFAULT NULL,
  `updated_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `t_seminar_registrasi` (
  `id` int unsigned NOT NULL AUTO_INCREMENT,
  `registration_id` varchar(4) COLLATE utf8mb4_unicode_ci NOT NULL,
  `status_pendaftaran` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'terdaftar',
  `token_bayar` varchar(40) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `dinaikkan_at` timestamp NULL DEFAULT NULL,
  `status_anggota` enum('anggota','simpatisan','otonom','umum') COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `npa` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `nama_lengkap` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `no_hp` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `email` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `jenis_kelamin` enum('L','P') COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `usia` tinyint unsigned DEFAULT NULL,
  `nama_pc` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `infaq_amount` int unsigned DEFAULT NULL,
  `bukti_transfer_url` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `checked_in_at` timestamp NULL DEFAULT NULL,
  `esyahadah_sent_at` timestamp NULL DEFAULT NULL,
  `created_at` timestamp NULL DEFAULT NULL,
  `updated_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `t_seminar_registrasi_registration_id_unique` (`registration_id`),
  UNIQUE KEY `t_seminar_registrasi_token_bayar_unique` (`token_bayar`),
  KEY `t_seminar_registrasi_status_pendaftaran_index` (`status_pendaftaran`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `t_talkshow_registrasi` (
  `id` int unsigned NOT NULL AUTO_INCREMENT,
  `registration_id` varchar(4) COLLATE utf8mb4_unicode_ci NOT NULL,
  `status_pendaftaran` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'terdaftar',
  `token_bayar` varchar(40) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `dinaikkan_at` timestamp NULL DEFAULT NULL,
  `status_anggota` enum('anggota','simpatisan','otonom','umum') COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `npa` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `nama_lengkap` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `no_hp` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `email` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `jenis_kelamin` enum('L','P') COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `usia` tinyint unsigned DEFAULT NULL,
  `nama_pc` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `infaq_amount` int unsigned DEFAULT NULL,
  `bukti_transfer_url` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `checked_in_at` timestamp NULL DEFAULT NULL,
  `created_at` timestamp NULL DEFAULT NULL,
  `updated_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `t_talkshow_registrasi_registration_id_unique` (`registration_id`),
  UNIQUE KEY `t_talkshow_registrasi_token_bayar_unique` (`token_bayar`),
  KEY `t_talkshow_registrasi_status_pendaftaran_index` (`status_pendaftaran`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `t_temp_last_no_urut_esyahadah` (
  `id` int NOT NULL AUTO_INCREMENT,
  `id_anggota` varchar(191) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `year` int DEFAULT NULL,
  `counter` int DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `t_temp_last_no_urut_esyahadah_muhadloroh` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `id_muhadloroh` varchar(191) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `year` int DEFAULT NULL,
  `counter` int DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `t_temp_last_no_urut_esyahadah_pkp1` (
  `id` int NOT NULL AUTO_INCREMENT,
  `id_anggota` varchar(191) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `year` int DEFAULT NULL,
  `counter` int DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `t_temp_last_no_urut_esyahadah_pramaruf` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `id_muhadloroh` varchar(191) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `year` int DEFAULT NULL,
  `counter` int DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `t_temp_last_npa` (
  `id` int NOT NULL AUTO_INCREMENT,
  `id_anggota` varchar(191) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `year` int DEFAULT NULL,
  `counter` int DEFAULT NULL,
  `prefix` varchar(191) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `suffix` varchar(191) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `npa` varchar(191) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

SET FOREIGN_KEY_CHECKS = 1;
