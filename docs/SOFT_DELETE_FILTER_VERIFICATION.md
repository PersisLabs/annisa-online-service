# Soft Delete Filter Verification Guide

## Overview

This document verifies and explains how the List Anggota endpoint ensures that only non-deleted records (where `deleted`
is null or `deletedAt` is null) are returned.

## Implementation Details

### 1. Specification Filter

**File:** `AnggotaSpecification.java` (Line 52)

```java
public static Specification<Anggota> withFilters(...) {
    return (root, query, criteriaBuilder) -> {
        List<Predicate> predicates = new ArrayList<>();

        // Always filter out deleted records
        predicates.add(criteriaBuilder.isNull(root.get("deletedAt")));

        // ... other filters ...

        return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
    };
}
```

**Key Points:**

- ✅ The `deletedAt IS NULL` predicate is **ALWAYS** added first
- ✅ This filter is applied **automatically** to every query
- ✅ Cannot be bypassed or disabled through API parameters
- ✅ Works in combination with all other filters

### 2. Service Layer

**File:** `AnggotaService.java` (Lines 111-115)

```java
public BaseResponse<Page<AnggotaDto>> getAllAnggota(...) {
    // Build specification with filters (includes deletedAt IS NULL)
    Specification<Anggota> spec = AnggotaSpecification.withFilters(
            npa, nama, statusMerital, golDarah, email, noTelpon, statusAktif, levelPkp
    );

    // Execute query with specification
    Page<AnggotaDto> anggotas = anggotaRepository.findAll(spec, pageable)
            .map(this::convertToDto);

    return response;
}
```

**Key Points:**

- ✅ Specification is built for every request
- ✅ Repository uses the specification for filtering
- ✅ Results are automatically filtered before mapping to DTOs

### 3. Generated SQL Query

The specification generates SQL similar to:

```sql
SELECT * FROM t_anggota
WHERE deleted_at IS NULL
  AND (other_filters_if_provided)
ORDER BY nama ASC
LIMIT 20 OFFSET 0;
```

## Verification Tests

### Test 1: Basic List Query

**Request:**

```bash
curl -X GET "http://localhost:8080/api/v1/anggota?page=0&size=10" \
  -H "Authorization: Bearer $TOKEN"
```

**Expected:**

- Only returns records where `deletedAt IS NULL`
- Soft-deleted records are excluded

**Verification Query:**

```sql
-- Check that returned records have deletedAt = NULL
SELECT id_anggota, npa, nama_lengkap, deleted_at
FROM t_anggota
WHERE id_anggota IN ('returned-ids-from-api')
  AND deleted_at IS NOT NULL;
-- Should return 0 rows
```

### Test 2: With Filters

**Request:**

```bash
curl -X GET "http://localhost:8080/api/v1/anggota?statusAktif=ACTIVE&page=0&size=20" \
  -H "Authorization: Bearer $TOKEN"
```

**Expected:**

- Returns ACTIVE records where `deletedAt IS NULL`
- Soft-deleted ACTIVE records are excluded

**Verification Query:**

```sql
-- Verify deleted records are excluded even if they match filters
SELECT id_anggota, npa, nama_lengkap, status_aktif, deleted_at
FROM t_anggota
WHERE status_aktif = 'ACTIVE'
  AND deleted_at IS NOT NULL;
-- These records should NOT appear in API response
```

### Test 3: Soft Delete Then List

**Steps:**

1. Soft delete a record:
   ```bash
   curl -X DELETE "http://localhost:8080/api/v1/anggota/$ANGGOTA_ID" \
     -H "Authorization: Bearer $TOKEN"
   ```

2. List all records:
   ```bash
   curl -X GET "http://localhost:8080/api/v1/anggota?page=0&size=100" \
     -H "Authorization: Bearer $TOKEN"
   ```

3. Verify the deleted record is NOT in the list

**Database Verification:**

```sql
-- Check the record exists but is soft-deleted
SELECT id_anggota, npa, nama_lengkap, deleted, deleted_at, deleted_by
FROM t_anggota
WHERE id_anggota = 'deleted-anggota-id';

-- Should show:
-- deleted = 1
-- deleted_at = timestamp
-- deleted_by = user-id
```

### Test 4: Restore Then List

**Steps:**

1. Restore a soft-deleted record:
   ```bash
   curl -X POST "http://localhost:8080/api/v1/anggota/$ANGGOTA_ID/restore" \
     -H "Authorization: Bearer $TOKEN"
   ```

2. List all records:
   ```bash
   curl -X GET "http://localhost:8080/api/v1/anggota?page=0&size=100" \
     -H "Authorization: Bearer $TOKEN"
   ```

3. Verify the restored record IS now in the list

**Database Verification:**

```sql
-- Check the record is restored
SELECT id_anggota, npa, nama_lengkap, deleted, deleted_at
FROM t_anggota
WHERE id_anggota = 'restored-anggota-id';

-- Should show:
-- deleted = 0
-- deleted_at = NULL
```

---

## Testing Script

Save this as `test-soft-delete-filter.sh`:

```bash
#!/bin/bash

# Configuration
BASE_URL="http://localhost:8080"
TOKEN="your-token-here"

echo "=== Soft Delete Filter Verification Tests ==="
echo ""

# Test 1: Get total count before soft delete
echo "Test 1: Getting initial anggota count..."
INITIAL_COUNT=$(curl -s -X GET "$BASE_URL/api/v1/anggota/count" \
  -H "Authorization: Bearer $TOKEN")
echo "Initial count: $INITIAL_COUNT"
echo ""

# Test 2: Get first anggota ID
echo "Test 2: Getting first anggota..."
FIRST_ANGGOTA=$(curl -s -X GET "$BASE_URL/api/v1/anggota?page=0&size=1" \
  -H "Authorization: Bearer $TOKEN")
ANGGOTA_ID=$(echo $FIRST_ANGGOTA | jq -r '.data.content[0].npa')
echo "First anggota NPA: $ANGGOTA_ID"
echo ""

# Test 3: Soft delete the anggota
echo "Test 3: Soft deleting anggota..."
curl -s -X DELETE "$BASE_URL/api/v1/anggota/npa/$ANGGOTA_ID" \
  -H "Authorization: Bearer $TOKEN" | jq '.message, .data'
echo ""

# Test 4: Verify count decreased
echo "Test 4: Verifying count decreased..."
NEW_COUNT=$(curl -s -X GET "$BASE_URL/api/v1/anggota/count" \
  -H "Authorization: Bearer $TOKEN")
echo "New count: $NEW_COUNT"
echo "Difference: $((INITIAL_COUNT - NEW_COUNT))"
echo ""

# Test 5: Try to find the deleted anggota in list
echo "Test 5: Searching for deleted anggota in list..."
SEARCH_RESULT=$(curl -s -X GET "$BASE_URL/api/v1/anggota?npa=$ANGGOTA_ID" \
  -H "Authorization: Bearer $TOKEN")
FOUND_COUNT=$(echo $SEARCH_RESULT | jq '.data.totalElements')
echo "Found count (should be 0): $FOUND_COUNT"
echo ""

# Test 6: Restore the anggota
echo "Test 6: Restoring anggota..."
# Note: Need to get actual ID for restore (not NPA)
# This is a simplified example
echo "Restoration test - see manual steps"
echo ""

# Test 7: Verify all returned records have deletedAt = NULL
echo "Test 7: Checking database for any returned records with deletedAt != NULL..."
echo "Run this SQL query manually:"
echo "SELECT COUNT(*) FROM t_anggota WHERE deleted_at IS NOT NULL;"
echo ""

echo "=== Tests Complete ==="
```

Make it executable:

```bash
chmod +x test-soft-delete-filter.sh
```

---

## Manual Database Verification

### Check Current Implementation

```sql
-- 1. Count total records
SELECT COUNT(*) as total FROM t_anggota;

-- 2. Count non-deleted records (what API returns)
SELECT COUNT(*) as active
FROM t_anggota
WHERE deleted_at IS NULL;

-- 3. Count deleted records (what API hides)
SELECT COUNT(*) as deleted
FROM t_anggota
WHERE deleted_at IS NOT NULL;

-- 4. View some deleted records
SELECT id_anggota, npa, nama_lengkap, deleted_at, deleted_by
FROM t_anggota
WHERE deleted_at IS NOT NULL
LIMIT 5;

-- 5. Verify API query logic
SELECT id_anggota, npa, nama_lengkap, status_aktif
FROM t_anggota
WHERE deleted_at IS NULL  -- This is what the API does
ORDER BY nama
LIMIT 20 OFFSET 0;
```

---

## Expected Behavior Summary

| Scenario            | `deleted` | `deletedAt` | Appears in List?     |
|---------------------|-----------|-------------|----------------------|
| Active record       | 0         | NULL        | ✅ Yes                |
| Soft-deleted record | 1         | timestamp   | ❌ No                 |
| Restored record     | 0         | NULL        | ✅ Yes                |
| Permanently deleted | -         | -           | ❌ No (doesn't exist) |

---

## FAQ

### Q: Can I see deleted records through the API?

**A:** No. The API automatically filters them out at the specification level. You would need a separate endpoint
specifically for viewing deleted records.

### Q: Does the filter work with all query parameters?

**A:** Yes. The `deletedAt IS NULL` filter is always applied first, before any other filters (name, status, etc.).

### Q: What if I want to list deleted records?

**A:** You would need to create a separate endpoint like `GET /api/v1/anggota/deleted` with a different specification
that filters by `deletedAt IS NOT NULL`.

### Q: Can I bypass this filter?

**A:** No. The filter is hardcoded in the specification and cannot be bypassed through API parameters.

### Q: Does pagination work correctly with the filter?

**A:** Yes. The filter is applied before pagination, so the page counts and totals only include non-deleted records.

### Q: What about sorting?

**A:** Sorting is applied after filtering, so only non-deleted records are sorted.

---

## Troubleshooting

### Issue: Deleted records appearing in results

**Diagnosis:**

1. Check if `deletedAt` is actually set:
   ```sql
   SELECT id_anggota, npa, deleted, deleted_at
   FROM t_anggota
   WHERE id_anggota = 'suspect-id';
   ```

2. Verify specification is being used:
    - Check logs for the SQL query being executed
    - Ensure `AnggotaSpecification.withFilters()` is called

3. Check for direct repository calls:
    - Ensure no code is bypassing the specification
    - Look for `anggotaRepository.findAll(pageable)` without specification

**Solution:**

- Always use `anggotaRepository.findAll(spec, pageable)`
- Never use direct repository methods without specification

### Issue: Count mismatch

**Diagnosis:**

```sql
-- Compare counts
SELECT
    (SELECT COUNT(*) FROM t_anggota WHERE deleted_at IS NULL) as api_count,
    (SELECT COUNT(*) FROM t_anggota) as total_count,
    (SELECT COUNT(*) FROM t_anggota WHERE deleted_at IS NOT NULL) as deleted_count;
```

**Expected:**

- `api_count + deleted_count = total_count`

---

## Alternative Endpoint for Deleted Records

If you need to view deleted records, create a separate endpoint:

```java
@GetMapping("/deleted")
@Operation(summary = "Get Deleted Anggota")
public ResponseEntity<BaseResponse<Page<AnggotaDto>>> getDeletedAnggota(
    @ParameterObject @PageableDefault(size = 20, sort = "deletedAt") Pageable pageable
) {
    // Specification that returns ONLY deleted records
    Specification<Anggota> spec = (root, query, criteriaBuilder) ->
        criteriaBuilder.isNotNull(root.get("deletedAt"));

    Page<AnggotaDto> deletedAnggota = anggotaRepository.findAll(spec, pageable)
        .map(this::convertToDto);

    return ResponseEntity.ok(
        ResponseBuilder.buildResponse(HttpStatus.OK, 0, "success", deletedAnggota)
    );
}
```

---

## Conclusion

The current implementation **correctly filters out soft-deleted records** through:

1. ✅ **Specification Filter** - Always adds `deletedAt IS NULL` predicate
2. ✅ **Automatic Application** - Applied to every query without exception
3. ✅ **Cannot be Bypassed** - No API parameter can disable this filter
4. ✅ **Works with Pagination** - Filtering happens before pagination
5. ✅ **Combines with Other Filters** - Works seamlessly with all other query parameters

**The list endpoint will ONLY return records where `deletedAt IS NULL`**, ensuring soft-deleted records never appear in
regular queries.
