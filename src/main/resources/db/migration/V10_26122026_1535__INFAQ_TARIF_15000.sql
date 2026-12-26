-- Keputusan pengurus 26/12/2026: infaq anggota Rp15.000/bulan (sebelumnya Rp20.000) mulai 1 Januari 2027.
-- Tarif 2027-01-01 belum pernah berlaku, jadi diubah langsung; perubahannya dicatat di jejak audit infaq.

INSERT INTO `t_infaq_audit` (`entitas`, `id_entitas`, `aksi`, `data_lama`, `data_baru`, `oleh`)
SELECT 'TARIF', CAST(t.`id` AS CHAR), 'UBAH',
       JSON_OBJECT('nominal', t.`nominal`, 'berlakuMulai', '2027-01-01'),
       JSON_OBJECT('nominal', 15000, 'berlakuMulai', '2027-01-01'),
       'flyway'
FROM `t_infaq_tarif` t
WHERE t.`berlaku_mulai` = '2027-01-01' AND t.`nominal` <> 15000;

UPDATE `t_infaq_tarif`
SET `nominal` = 15000
WHERE `berlaku_mulai` = '2027-01-01';
