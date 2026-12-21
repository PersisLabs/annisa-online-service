-- Fix id_anggota column charset to ensure UUID strings are properly stored
ALTER TABLE t_anggota MODIFY COLUMN id_anggota VARCHAR(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL;
