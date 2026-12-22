-- Dipindahkan dari V50 lama (Modul 2): izin master PW/PD/PC & otonom.
-- Tulis (create/update/delete) hanya untuk pengurus pusat (admin_pp, tasykil_pp), karena API belum
-- membatasi cakupan wilayah untuk master. Role lain yang sudah punya jamiyyah.read cukup diberi read.
-- INSERT IGNORE: tidak menimpa izin yang sudah ada.
INSERT IGNORE INTO t_permission_role (role_id, module, permission, created_at, created_by, deleted)
SELECT r.id_role, p.module, p.permission, NOW(), 'flyway', 0
FROM t_role r
         CROSS JOIN (SELECT 'masterpw' AS module, 'create' AS permission UNION ALL
                     SELECT 'masterpw', 'read' UNION ALL
                     SELECT 'masterpw', 'update' UNION ALL
                     SELECT 'masterpw', 'delete' UNION ALL
                     SELECT 'masterpd', 'create' UNION ALL
                     SELECT 'masterpd', 'read' UNION ALL
                     SELECT 'masterpd', 'update' UNION ALL
                     SELECT 'masterpd', 'delete' UNION ALL
                     SELECT 'masterpc', 'create' UNION ALL
                     SELECT 'masterpc', 'read' UNION ALL
                     SELECT 'masterpc', 'update' UNION ALL
                     SELECT 'masterpc', 'delete' UNION ALL
                     SELECT 'otonom', 'create' UNION ALL
                     SELECT 'otonom', 'read' UNION ALL
                     SELECT 'otonom', 'update' UNION ALL
                     SELECT 'otonom', 'delete') p
WHERE r.name IN ('admin_pp', 'tasykil_pp');

INSERT IGNORE INTO t_permission_role (role_id, module, permission, created_at, created_by, deleted)
SELECT DISTINCT pr.role_id, m.module, 'read', NOW(), 'flyway', 0
FROM t_permission_role pr
         CROSS JOIN (SELECT 'masterpw' AS module UNION ALL
                     SELECT 'masterpd' UNION ALL
                     SELECT 'masterpc' UNION ALL
                     SELECT 'otonom') m
WHERE pr.module = 'jamiyyah'
  AND pr.permission = 'read'
  AND pr.deleted = 0;
