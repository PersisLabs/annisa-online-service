# Data Integrity Issue Fix

## Problem Description

The API was returning errors when retrieving Anggota records:

```
Unable to find id.or.persis.pemudi.annisaservice.entity.jamiyyah.Kabupaten with id 12.01
```

This occurs when:

1. An Anggota record has a foreign key reference (e.g., `kota = "12.01"`)
2. The referenced entity (Kabupaten with id "12.01") doesn't exist in the master table
3. Hibernate tries to lazy-load the proxy and fails

## Root Causes

Data integrity issues can occur due to:

- Direct database modifications bypassing application constraints
- Data imported from external sources without validation
- Master data records being deleted without cleaning up references
- Missing foreign key constraints in the database

## Solutions Implemented

### 1. Code-Level Fix (Applied)

Updated `AnggotaService.convertToDto()` method to safely handle missing references:

```java
// Before: Would throw exception on missing references
if (anggota.getKabupaten() != null) {
    dto.setKabupaten(modelMapper.map(anggota.getKabupaten(), KabupatenDto.class));
}

// After: Gracefully handles missing references
if (anggota.getKabupaten() != null && Hibernate.isInitialized(anggota.getKabupaten())) {
    try {
        Kabupaten kabupaten = (Kabupaten) Hibernate.unproxy(anggota.getKabupaten());
        dto.setKabupaten(modelMapper.map(kabupaten, KabupatenDto.class));
    } catch (Exception e) {
        log.warn("Failed to map Kabupaten for anggota {}: {}", anggota.getNpa(), e.getMessage());
    }
}
```

**Benefits:**

- API no longer crashes on bad data
- Returns partial data with available information
- Logs warnings for investigation
- Maintains backward compatibility

### 2. Database Cleanup (Optional but Recommended)

## Step 1: Check for Data Integrity Issues

Run the diagnostic script to identify problematic records:

```bash
docker exec -i mysql_annisa mysql -u root -pyu71 annisa < scripts/check-data-integrity.sql
```

Or run it interactively:

```bash
docker exec -it mysql_annisa mysql -u root -pyu71 annisa

mysql> source /path/to/scripts/check-data-integrity.sql;
```

This will show:

- Count of orphaned references for each entity type
- List of affected Anggota records
- Total number of records with issues

## Step 2: Backup Your Database

**CRITICAL**: Always backup before running update scripts!

```bash
# Backup the entire database
docker exec mysql_annisa mysqldump -u root -pyu71 annisa > annisa_backup_$(date +%Y%m%d_%H%M%S).sql

# Or backup just the affected table
docker exec mysql_annisa mysqldump -u root -pyu71 annisa t_anggota > t_anggota_backup_$(date +%Y%m%d_%H%M%S).sql
```

## Step 3: Fix Orphaned References

Run the fix script to set invalid foreign keys to NULL:

```bash
docker exec -i mysql_annisa mysql -u root -pyu71 annisa < scripts/fix-orphaned-references.sql
```

Or run it manually for each table:

```sql
-- Example: Fix orphaned Kabupaten references
UPDATE t_anggota a
LEFT JOIN m_kabupaten k ON a.kota = k.id
SET a.kota = NULL
WHERE a.kota IS NOT NULL
  AND k.id IS NULL
  AND a.deleted_at IS NULL;
```

## Step 4: Verify the Fix

Run the diagnostic script again to ensure all issues are resolved:

```bash
docker exec -i mysql_annisa mysql -u root -pyu71 annisa < scripts/check-data-integrity.sql
```

All counts should now be 0.

## Step 5: Test the API

Test the previously failing endpoint:

```bash
curl -X 'GET' \
  'http://localhost:8080/api/v1/anggota?page=0&size=10' \
  -H 'accept: application/json' \
  -H 'Authorization: Bearer YOUR_TOKEN'
```

Should now return successfully!

## Prevention: Add Foreign Key Constraints

To prevent future issues, consider adding proper foreign key constraints:

```sql
-- Example: Add FK constraint for Kabupaten
ALTER TABLE t_anggota
ADD CONSTRAINT fk_anggota_kabupaten
FOREIGN KEY (kota) REFERENCES m_kabupaten(id)
ON DELETE SET NULL;

-- Example: Add FK constraint for Provinsi
ALTER TABLE t_anggota
ADD CONSTRAINT fk_anggota_provinsi
FOREIGN KEY (provinsi) REFERENCES m_provinsi(id)
ON DELETE SET NULL;

-- Repeat for other foreign keys...
```

**Note**: Adding constraints may fail if orphaned references still exist. Clean the data first!

## Monitoring and Alerting

Consider setting up:

1. **Scheduled checks**: Run the diagnostic script periodically
2. **Application monitoring**: Monitor log warnings for failed mappings
3. **Data validation**: Add validation in the application before saving

## Files in this Directory

- `check-data-integrity.sql` - Diagnostic script to identify orphaned references
- `fix-orphaned-references.sql` - Script to clean up orphaned references
- `DATA_INTEGRITY_FIX.md` - This documentation

## Support

If you encounter issues:

1. Check the application logs for mapping warnings
2. Run the diagnostic script to identify specific problems
3. Ensure you've backed up before running fix scripts
4. Contact the database administrator if unsure about data modifications

## Quick Reference

```bash
# Check issues
docker exec -i mysql_annisa mysql -u root -pyu71 annisa < scripts/check-data-integrity.sql

# Backup database
docker exec mysql_annisa mysqldump -u root -pyu71 annisa > backup.sql

# Fix issues
docker exec -i mysql_annisa mysql -u root -pyu71 annisa < scripts/fix-orphaned-references.sql

# Verify fix
docker exec -i mysql_annisa mysql -u root -pyu71 annisa < scripts/check-data-integrity.sql

# Test API
curl -X GET "http://localhost:8080/api/v1/anggota?page=0&size=1" \
  -H "Authorization: Bearer YOUR_TOKEN"
```
