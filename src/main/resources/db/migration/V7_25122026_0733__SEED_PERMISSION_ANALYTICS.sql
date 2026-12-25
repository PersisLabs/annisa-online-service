-- Izin halaman Google Analytics (pengganti /analytics Laravel yang terbuka tanpa login).
-- superadmin selalu lolos; admin_pp diberi analytics.read. INSERT IGNORE: tidak menimpa izin yang sudah ada.
INSERT IGNORE INTO t_permission_role (role_id, module, permission, created_at, created_by, deleted)
SELECT r.id_role, 'analytics', 'read', NOW(), 'flyway', 0
FROM t_role r
WHERE r.name = 'admin_pp';
