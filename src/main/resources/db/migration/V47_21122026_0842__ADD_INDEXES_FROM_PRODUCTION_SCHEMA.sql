-- Index dari skema produksi `annisaOnline` yang belum ada di skema Flyway (issue #16).
-- Foreign key t_anggota ke t_desa/t_kecamatan/t_kabupaten/t_pc/t_pd/t_pw/t_provinsi/t_master_pendidikan
-- sengaja BELUM dipasang: data dummy dev (V38) masih melanggar sebagian relasi itu, sehingga migrasi akan gagal.
-- Pasang FK di migrasi terpisah setelah data dibersihkan. Index unik monografi/performa aman karena
-- start_periode/end_periode baru ditambahkan (NULL) sehingga data lama tidak bentrok.

CREATE INDEX `t_anggota_desa_foreign` ON `t_anggota` (`desa`);
CREATE INDEX `t_anggota_kecamatan_foreign` ON `t_anggota` (`kecamatan`);
CREATE INDEX `t_anggota_kota_foreign` ON `t_anggota` (`kota`);
CREATE INDEX `t_anggota_pc_foreign` ON `t_anggota` (`pc`);
CREATE INDEX `t_anggota_pd_foreign` ON `t_anggota` (`pd`);
CREATE INDEX `t_anggota_pendidikan_terakhir_foreign` ON `t_anggota` (`pendidikan_terakhir`);
CREATE INDEX `t_anggota_provinsi_foreign` ON `t_anggota` (`provinsi`);
CREATE INDEX `t_anggota_pw_foreign` ON `t_anggota` (`pw`);
CREATE UNIQUE INDEX `unique_pc_periode_monografi` ON `t_monografi_pc` (`kd_pc`,`kd_pd`,`kd_pw`,`start_periode`,`end_periode`);
CREATE UNIQUE INDEX `unique_pd_periode_monografi` ON `t_monografi_pd` (`kd_pd`,`kd_pw`,`start_periode`,`end_periode`);
CREATE UNIQUE INDEX `unique_pj_periode_monografi` ON `t_monografi_pj` (`kode_pj`,`nama_pj`,`kd_pc`,`kd_pd`,`kd_pw`,`start_periode`,`end_periode`);
CREATE UNIQUE INDEX `t_monografi_pw_kd_pw_start_periode_end_periode_unique` ON `t_monografi_pw` (`kd_pw`,`start_periode`,`end_periode`);
CREATE UNIQUE INDEX `unique_pc_periode_peforma` ON `t_performa_pc` (`kd_pc`,`kd_pd`,`kd_pw`,`start_periode`,`end_periode`);
CREATE UNIQUE INDEX `unique_pd_periode_peforma` ON `t_performa_pd` (`kd_pd`,`kd_pw`,`start_periode`,`end_periode`);
CREATE UNIQUE INDEX `unique_pj_periode_performa` ON `t_performa_pj` (`kd_pj`,`nama_pj`,`kd_pc`,`kd_pd`,`kd_pw`,`start_periode`,`end_periode`);
CREATE UNIQUE INDEX `t_performa_pw_kd_pw_start_periode_end_periode_unique` ON `t_performa_pw` (`kd_pw`,`start_periode`,`end_periode`);
