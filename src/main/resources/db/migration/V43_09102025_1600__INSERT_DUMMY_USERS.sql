-- Insert 2 dummy users for testing
-- Password for both users: "Password123"
-- BCrypt hash: $2a$10$4OeeImF8QTmr.GTpgDaZ9.e7pMr3WuXSsZEyV1JFmTjWD1iZPf.pu

-- ============================================================================
-- 1. Super Admin User
-- ============================================================================
-- NPA: admin
-- Password: Password123
-- Role: Super Admin

INSERT INTO `t_anggota` (
    id_anggota,
    npa,
    nama_lengkap,
    tempat_lahir,
    tanggal_lahir,
    status_merital,
    pekerjaan,
    pw,
    pd,
    pc,
    pj,
    nama_pj,
    provinsi,
    kota,
    kecamatan,
    desa,
    gol_darah,
    email,
    no_telpon,
    no_telpon2,
    alamat,
    jenis_keanggotaan,
    status_aktif,
    foto,
    id_otonom,
    masa_aktif_kta,
    reg_date,
    last_updated,
    created_by,
    created_date,
    pendidikan_terakhir,
    level_pkp,
    updated_by,
    deleted
) VALUES (
    'a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1',
    'admin',
    'Super Administrator',
    'Jakarta',
    '1990-01-01',
    'SINGLE',
    'Administrator',
    'PW001',
    'PD001',
    'PC001',
    'PJ001',
    'Jamiyyah Pusat',
    '31',
    '3171',
    '3171010',
    '3171010001',
    'A',
    'admin@annisa.or.id',
    '081234567890',
    '081234567891',
    'Jl. Pemudi PERSIS No. 1, Jakarta Pusat',
    'BIASA',
    'ACTIVE',
    'default.png',
    1,
    '2026-12-31',
    NOW(),
    NOW(),
    'system',
    NOW(),
    7,
    5,
    'system',
    FALSE
);

-- Login record for Super Admin
INSERT INTO `t_login` (
    id_login,
    npa,
    username,
    email,
    password,
    activ_code,
    email_confirm,
    remember_token,
    status_aktif,
    created_at,
    updated_at
) VALUES (
    REPLACE(UUID(), '-', ''),
    'admin',
    'admin',
    'admin@annisa.or.id',
    '$2a$10$4OeeImF8QTmr.GTpgDaZ9.e7pMr3WuXSsZEyV1JFmTjWD1iZPf.pu',
    '',
    1,
    '',
    1,
    NOW(),
    NOW()
);

-- Assign Super Admin role (role_id = 1)
INSERT INTO `t_role_user` (user_id, role_id)
SELECT l.id_login, 1
FROM t_login l
WHERE l.npa = 'admin';

-- ============================================================================
-- 2. Regular Anggota User
-- ============================================================================
-- NPA: anggota
-- Password: Password123
-- Role: Regular User/Anggota

INSERT INTO `t_anggota` (
    id_anggota,
    npa,
    nama_lengkap,
    tempat_lahir,
    tanggal_lahir,
    status_merital,
    pekerjaan,
    pw,
    pd,
    pc,
    pj,
    nama_pj,
    provinsi,
    kota,
    kecamatan,
    desa,
    gol_darah,
    email,
    no_telpon,
    no_telpon2,
    alamat,
    jenis_keanggotaan,
    status_aktif,
    foto,
    id_otonom,
    masa_aktif_kta,
    reg_date,
    last_updated,
    created_by,
    created_date,
    pendidikan_terakhir,
    level_pkp,
    updated_by,
    deleted
) VALUES (
    'b2b2b2b2b2b2b2b2b2b2b2b2b2b2b2b2',
    'anggota',
    'Siti Nurhaliza Rahman',
    'Bandung',
    '1995-05-15',
    'SINGLE',
    'Guru',
    'PW002',
    'PD002',
    'PC002',
    'PJ002',
    'Jamiyyah Bandung Pusat',
    '32',
    '3273',
    '3273010',
    '3273010001',
    'B',
    'anggota@annisa.or.id',
    '081987654321',
    '081987654322',
    'Jl. Dago No. 123, Bandung',
    'BIASA',
    'ACTIVE',
    'default.png',
    2,
    '2026-12-31',
    NOW(),
    NOW(),
    'system',
    NOW(),
    5,
    3,
    'system',
    FALSE
);

-- Login record for Regular Anggota
INSERT INTO `t_login` (
    id_login,
    npa,
    username,
    email,
    password,
    activ_code,
    email_confirm,
    remember_token,
    status_aktif,
    created_at,
    updated_at
) VALUES (
    REPLACE(UUID(), '-', ''),
    'anggota',
    'anggota',
    'anggota@annisa.or.id',
    '$2a$10$4OeeImF8QTmr.GTpgDaZ9.e7pMr3WuXSsZEyV1JFmTjWD1iZPf.pu',
    '',
    1,
    '',
    1,
    NOW(),
    NOW()
);

-- Assign regular user role (role_id = 2)
INSERT INTO `t_role_user` (user_id, role_id)
SELECT l.id_login, 2
FROM t_login l
WHERE l.npa = 'anggota';
