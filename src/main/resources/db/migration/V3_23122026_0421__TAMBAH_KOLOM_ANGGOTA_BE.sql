-- t_anggota: data identitas tambahan, level PKP, default last_updated, dan dua status yang bisa ditulis
-- annisa-online-service (StatusAktif). Nilai enum produksi tetap, hanya ditambah di belakang.

ALTER TABLE t_anggota
    ADD COLUMN nik       varchar(20)  NULL,
    ADD COLUMN kk        varchar(20)  NULL,
    ADD COLUMN ktp_image varchar(100) NULL,
    ADD COLUMN level_pkp smallint     NOT NULL DEFAULT 0,
    MODIFY COLUMN last_updated datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    MODIFY COLUMN status_aktif enum ('ACTIVE','NON ACTIVE','TIDAK HEREGISTRASI','MUTASI','MENINGGAL',
        'MUTASI KE PERSISTRI','MENGUNDURKAN DIRI') COLLATE utf8mb4_unicode_ci NOT NULL;
