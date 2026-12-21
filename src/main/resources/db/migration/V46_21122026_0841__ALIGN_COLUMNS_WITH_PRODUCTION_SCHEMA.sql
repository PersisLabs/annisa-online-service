-- Disusun dari skema produksi `annisaOnline` (struktur saja, tanpa data) sebagai acuan database dev.
-- Lihat issue #16. Jangan diubah setelah dijalankan; buat migrasi baru untuk perubahan berikutnya.

-- Hanya perubahan yang aman bagi data yang sudah ada: tambah kolom, perlebar tipe/ukuran, izinkan NULL,
-- dan enum gabungan (nilai lama + nilai produksi). Penyempitan tipe & penghapusan kolom TIDAK dilakukan.

ALTER TABLE `t_anggota`
    ADD COLUMN `level_tafiq` int NOT NULL AFTER `pendidikan_terakhir`,
    ADD COLUMN `status_her` enum('BELUM_BAYAR','SUDAH_BAYAR') NOT NULL DEFAULT 'BELUM_BAYAR' AFTER `updated_by`,
    MODIFY COLUMN `status_merital` enum('SINGLE','MENIKAH','JANDA','DUDA') NOT NULL,
    MODIFY COLUMN `no_telpon2` varchar(15) NULL,
    MODIFY COLUMN `jenis_keanggotaan` enum('BIASA','TERSIAR','KEHORMATAN') NOT NULL,
    MODIFY COLUMN `status_aktif` enum('ACTIVE','NON-ACTIVE','TIDAK HEREGISTRASI','MUTASI KE PERSISTRI','MENINGGAL','MENGUNDURKAN DIRI','NON ACTIVE','MUTASI') NOT NULL,
    MODIFY COLUMN `last_updated` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP;

ALTER TABLE `t_anggota_keluarga`
    MODIFY COLUMN `hubungan` enum('AYAH','IBU','SUAMI','ANAK','ISTRI') NOT NULL,
    MODIFY COLUMN `alamat` text NULL;

ALTER TABLE `t_anggota_pekerjaan`
    MODIFY COLUMN `keterangan` text NULL,
    MODIFY COLUMN `alamat` text NULL;

ALTER TABLE `t_anggota_training`
    MODIFY COLUMN `tempat` text NULL;

ALTER TABLE `t_kejamiyyahan_pc`
    ADD COLUMN `bid_organisasi` varchar(191) NULL AFTER `bendahara`,
    ADD COLUMN `wkl_bid_organisasi` varchar(191) NULL AFTER `bid_organisasi`,
    ADD COLUMN `bid_advokasi` varchar(191) NULL AFTER `wkl_bid_kaderisasi`,
    ADD COLUMN `wkl_bid_advokasi` varchar(191) NULL AFTER `bid_advokasi`,
    ADD COLUMN `bid_komunikasi_media` varchar(191) NULL AFTER `wkl_bid_dakwah`,
    ADD COLUMN `wkl_bid_komunikasi_media` varchar(191) NULL AFTER `bid_komunikasi_media`,
    ADD COLUMN `bid_seni_budaya` varchar(191) NULL AFTER `wkl_bid_hal`,
    ADD COLUMN `wkl_bid_seni_budaya` varchar(191) NULL AFTER `bid_seni_budaya`,
    ADD COLUMN `bid_pengabdian_masyarakat` varchar(191) NULL AFTER `wkl_bid_seni_budaya`,
    ADD COLUMN `wkl_bid_pengabdian_masyarakat` varchar(191) NULL AFTER `bid_pengabdian_masyarakat`,
    ADD COLUMN `bid_lingkungan` varchar(191) NULL AFTER `wkl_bid_ekonomi`,
    ADD COLUMN `wkl_bid_lingkungan` varchar(191) NULL AFTER `bid_lingkungan`,
    ADD COLUMN `jumlah_mubalighah` int NULL AFTER `deleted_at`,
    ADD COLUMN `tingkat_pendidikan_mubalighah` varchar(191) NULL AFTER `jumlah_mubalighah`,
    ADD COLUMN `materi_dikuasai` text NULL AFTER `tingkat_pendidikan_mubalighah`,
    ADD COLUMN `jumlah_masjid_garapan` int NULL AFTER `materi_dikuasai`,
    ADD COLUMN `kondisi_geografis` text NULL AFTER `jumlah_masjid_garapan`,
    ADD COLUMN `pendidikan_masyarakat` text NULL AFTER `kondisi_geografis`,
    ADD COLUMN `pekerjaan_masyarakat` text NULL AFTER `pendidikan_masyarakat`,
    ADD COLUMN `kearifan_lokal` text NULL AFTER `pekerjaan_masyarakat`,
    ADD COLUMN `kondisi_mustami` text NULL AFTER `kearifan_lokal`,
    ADD COLUMN `jenjang_muballigh` varchar(191) NULL AFTER `kondisi_mustami`,
    ADD COLUMN `status_mubalighah` varchar(191) NULL AFTER `jenjang_muballigh`,
    ADD COLUMN `bahasa_digunakan` varchar(191) NULL AFTER `status_mubalighah`;

ALTER TABLE `t_kejamiyyahan_pd`
    ADD COLUMN `bid_organisasi` varchar(191) NULL AFTER `bid_kaderisasi`,
    ADD COLUMN `bid_advokasi` varchar(191) NULL AFTER `bid_organisasi`,
    ADD COLUMN `bid_seni_dan_budaya` varchar(191) NULL AFTER `bid_dakwah`,
    ADD COLUMN `bid_pengabdian_masyarakat` varchar(191) NULL AFTER `bid_ekonomi`,
    ADD COLUMN `bid_lingkungan_hidup` varchar(191) NULL AFTER `bid_pengabdian_masyarakat`,
    ADD COLUMN `bid_hubungan_antar_lembaga` varchar(191) NULL AFTER `bid_lingkungan_hidup`,
    ADD COLUMN `bid_kominfo` varchar(191) NULL AFTER `bid_hubungan_antar_lembaga`,
    ADD COLUMN `penasihat` varchar(191) NULL AFTER `bid_kominfo`;

ALTER TABLE `t_kejamiyyahan_pw`
    ADD COLUMN `bid_organisasi` varchar(191) NULL AFTER `bid_kaderisasi`,
    ADD COLUMN `wkl_bid_organisasi` varchar(191) NULL AFTER `bid_organisasi`,
    ADD COLUMN `bid_advokasi` varchar(191) NULL AFTER `wkl_bid_kaderisasi`,
    ADD COLUMN `wkl_bid_advokasi` varchar(191) NULL AFTER `bid_advokasi`,
    ADD COLUMN `bid_komunikasi_media` varchar(191) NULL AFTER `wkl_bid_dakwah`,
    ADD COLUMN `wkl_bid_komunikasi_media` varchar(191) NULL AFTER `bid_komunikasi_media`,
    ADD COLUMN `bid_seni_budaya` varchar(191) NULL AFTER `wkl_bid_hal`,
    ADD COLUMN `wkl_bid_seni_budaya` varchar(191) NULL AFTER `bid_seni_budaya`,
    ADD COLUMN `bid_pengabdian_masyarakat` varchar(191) NULL AFTER `wkl_bid_seni_budaya`,
    ADD COLUMN `wkl_bid_pengabdian_masyarakat` varchar(191) NULL AFTER `bid_pengabdian_masyarakat`,
    ADD COLUMN `bid_lingkungan` varchar(191) NULL AFTER `wkl_bid_ekonomi`,
    ADD COLUMN `wkl_bid_lingkungan` varchar(191) NULL AFTER `bid_lingkungan`;

ALTER TABLE `t_monografi_pc`
    ADD COLUMN `path_s3` varchar(191) NULL AFTER `foto`,
    ADD COLUMN `start_periode` date NOT NULL AFTER `updated_by`,
    ADD COLUMN `end_periode` date NOT NULL AFTER `start_periode`,
    MODIFY COLUMN `alamat_utama` text NOT NULL,
    MODIFY COLUMN `alamat_alternatif` text NOT NULL,
    MODIFY COLUMN `luas` double(15,2) NULL DEFAULT '0.00',
    MODIFY COLUMN `jarak_dari_ibukota_negara` double(15,2) NULL DEFAULT '0.00',
    MODIFY COLUMN `jarak_dari_ibukota_provinsi` double(15,2) NULL DEFAULT '0.00',
    MODIFY COLUMN `jarak_dari_ibukota_kabupaten` double(15,2) NULL DEFAULT '0.00';

ALTER TABLE `t_monografi_pd`
    ADD COLUMN `path_s3` varchar(191) NULL AFTER `foto`,
    ADD COLUMN `start_periode` date NOT NULL AFTER `updated_by`,
    ADD COLUMN `end_periode` date NOT NULL AFTER `start_periode`,
    MODIFY COLUMN `alamat_utama` text NOT NULL,
    MODIFY COLUMN `alamat_alternatif` text NOT NULL,
    MODIFY COLUMN `luas` double(15,2) NULL DEFAULT '0.00',
    MODIFY COLUMN `jarak_dari_ibukota_negara` double(15,2) NULL DEFAULT '0.00',
    MODIFY COLUMN `jarak_dari_ibukota_provinsi` double(15,2) NULL DEFAULT '0.00',
    MODIFY COLUMN `jarak_dari_ibukota_kabupaten` double(15,2) NULL DEFAULT '0.00';

ALTER TABLE `t_monografi_pj`
    ADD COLUMN `path_s3` varchar(191) NULL AFTER `photo`,
    ADD COLUMN `start_periode` date NOT NULL AFTER `updated_by`,
    ADD COLUMN `end_periode` date NOT NULL AFTER `start_periode`,
    MODIFY COLUMN `alamat` text NOT NULL,
    MODIFY COLUMN `jarak_provinsi` double(15,2) NULL DEFAULT '0.00',
    MODIFY COLUMN `jarak_kabupaten` double(15,2) NULL DEFAULT '0.00';

ALTER TABLE `t_monografi_pw`
    ADD COLUMN `path_s3` varchar(191) NULL AFTER `foto`,
    ADD COLUMN `start_periode` date NOT NULL AFTER `updated_by`,
    ADD COLUMN `end_periode` date NOT NULL AFTER `start_periode`,
    MODIFY COLUMN `alamat_utama` text NOT NULL,
    MODIFY COLUMN `alamat_alternatif` text NOT NULL,
    MODIFY COLUMN `luas` double(15,2) NULL DEFAULT '0.00',
    MODIFY COLUMN `jarak_dari_ibukota_negara` double(15,2) NULL DEFAULT '0.00',
    MODIFY COLUMN `jarak_dari_ibukota_provinsi` double(15,2) NULL DEFAULT '0.00',
    MODIFY COLUMN `jarak_dari_ibukota_kabupaten` double(15,2) NULL DEFAULT '0.00';

ALTER TABLE `t_pc`
    MODIFY COLUMN `kd_pc` varchar(25) NOT NULL,
    MODIFY COLUMN `kd_pd` varchar(25) NOT NULL;

ALTER TABLE `t_pd`
    MODIFY COLUMN `kd_pd` varchar(25) NOT NULL,
    MODIFY COLUMN `kd_pw` varchar(25) NOT NULL;

ALTER TABLE `t_performa_pc`
    ADD COLUMN `start_periode` date NOT NULL AFTER `updated_by`,
    ADD COLUMN `end_periode` date NOT NULL AFTER `start_periode`,
    ADD COLUMN `q4c` varchar(150) NOT NULL AFTER `end_periode`,
    ADD COLUMN `q5c` varchar(150) NULL AFTER `q4c`,
    ADD COLUMN `q6c` varchar(150) NULL AFTER `q5c`,
    ADD COLUMN `q7c` varchar(150) NOT NULL AFTER `q6c`,
    ADD COLUMN `q8c` varchar(150) NULL AFTER `q7c`,
    ADD COLUMN `q9c` varchar(150) NULL AFTER `q8c`,
    ADD COLUMN `q10c` varchar(150) NULL AFTER `q9c`,
    MODIFY COLUMN `alamat` text NULL;

ALTER TABLE `t_performa_pd`
    ADD COLUMN `start_periode` date NOT NULL AFTER `updated_by`,
    ADD COLUMN `end_periode` date NOT NULL AFTER `start_periode`,
    ADD COLUMN `q4c` varchar(150) NOT NULL AFTER `end_periode`,
    ADD COLUMN `q5c` varchar(150) NULL AFTER `q4c`,
    ADD COLUMN `q6c` varchar(150) NULL AFTER `q5c`,
    ADD COLUMN `q7c` varchar(150) NOT NULL AFTER `q6c`,
    ADD COLUMN `q8c` varchar(150) NULL AFTER `q7c`,
    ADD COLUMN `q9c` varchar(150) NULL AFTER `q8c`,
    ADD COLUMN `q10c` varchar(150) NULL AFTER `q9c`,
    MODIFY COLUMN `alamat` text NULL;

ALTER TABLE `t_performa_pj`
    ADD COLUMN `start_periode` date NOT NULL AFTER `updated_by`,
    ADD COLUMN `end_periode` date NOT NULL AFTER `start_periode`,
    ADD COLUMN `q4c` varchar(150) NOT NULL AFTER `end_periode`,
    ADD COLUMN `q5c` varchar(150) NULL AFTER `q4c`,
    ADD COLUMN `q6c` varchar(150) NULL AFTER `q5c`,
    ADD COLUMN `q7c` varchar(150) NOT NULL AFTER `q6c`,
    ADD COLUMN `q8c` varchar(150) NULL AFTER `q7c`,
    ADD COLUMN `q9c` varchar(150) NULL AFTER `q8c`,
    ADD COLUMN `q10c` varchar(150) NULL AFTER `q9c`,
    MODIFY COLUMN `alamat` text NULL;

ALTER TABLE `t_performa_pw`
    ADD COLUMN `start_periode` date NOT NULL AFTER `updated_by`,
    ADD COLUMN `end_periode` date NOT NULL AFTER `start_periode`,
    ADD COLUMN `q4c` varchar(150) NOT NULL AFTER `end_periode`,
    ADD COLUMN `q5c` varchar(150) NULL AFTER `q4c`,
    ADD COLUMN `q6c` varchar(150) NULL AFTER `q5c`,
    ADD COLUMN `q7c` varchar(150) NOT NULL AFTER `q6c`,
    ADD COLUMN `q8c` varchar(150) NULL AFTER `q7c`,
    ADD COLUMN `q9c` varchar(150) NULL AFTER `q8c`,
    ADD COLUMN `q10c` varchar(150) NULL AFTER `q9c`,
    MODIFY COLUMN `alamat` text NULL;

ALTER TABLE `t_pw`
    MODIFY COLUMN `kd_pw` varchar(25) NOT NULL;
