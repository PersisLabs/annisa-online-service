-- Foreign key t_anggota dari skema produksi annisaOnline (issue #16). Nama constraint mengikuti produksi.
-- Bedanya: produksi memakai ON DELETE CASCADE, yang berarti menghapus satu desa/kecamatan/PC/master pendidikan
-- ikut MENGHAPUS anggota di dalamnya. Di sini dipakai bawaan RESTRICT, sehingga master yang masih dipakai anggota
-- tidak bisa terhapus dan data anggota aman.
ALTER TABLE t_anggota
    ADD CONSTRAINT t_anggota_desa_foreign FOREIGN KEY (desa) REFERENCES t_desa (id),
    ADD CONSTRAINT t_anggota_kecamatan_foreign FOREIGN KEY (kecamatan) REFERENCES t_kecamatan (id),
    ADD CONSTRAINT t_anggota_kota_foreign FOREIGN KEY (kota) REFERENCES t_kabupaten (id),
    ADD CONSTRAINT t_anggota_provinsi_foreign FOREIGN KEY (provinsi) REFERENCES t_provinsi (id),
    ADD CONSTRAINT t_anggota_pc_foreign FOREIGN KEY (pc) REFERENCES t_pc (kd_pc),
    ADD CONSTRAINT t_anggota_pd_foreign FOREIGN KEY (pd) REFERENCES t_pd (kd_pd),
    ADD CONSTRAINT t_anggota_pw_foreign FOREIGN KEY (pw) REFERENCES t_pw (kd_pw),
    ADD CONSTRAINT t_anggota_pendidikan_terakhir_foreign FOREIGN KEY (pendidikan_terakhir)
        REFERENCES t_master_pendidikan (id_tingkat_pendidikan);
