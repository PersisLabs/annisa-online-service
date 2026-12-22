-- t_login: username (= NPA) dan email login, diisi dari data anggota. Indeks biasa (bukan unik)
-- karena NPA di produksi tidak dijamin unik; keunikan email dicek aplikasi saat diubah.

ALTER TABLE t_login
    ADD COLUMN username varchar(50)  NULL AFTER npa,
    ADD COLUMN email    varchar(191) NULL AFTER username;

UPDATE t_login l
    LEFT JOIN (SELECT npa, MAX(NULLIF(TRIM(email), '')) AS email
               FROM t_anggota
               GROUP BY npa) a ON a.npa = l.npa
SET l.username = l.npa,
    l.email    = a.email;

ALTER TABLE t_login
    MODIFY COLUMN username varchar(50) NOT NULL,
    ADD INDEX t_login_username_index (username),
    ADD INDEX t_login_email_index (email);
