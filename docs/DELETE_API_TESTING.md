# Delete API Testing Guide (Soft Delete & Permanent Delete)

## Overview

This guide provides instructions for testing the soft delete, permanent delete, and restore functionality for the
Anggota (Member) API.

## Prerequisites

- Application running on `http://localhost:8080`
- Valid authentication token
- At least one Anggota record in the database

## API Endpoints

### 1. Soft Delete Anggota by ID (using DELETE method)

**Endpoint:** `DELETE /api/v1/anggota/{idAnggota}`

**HTTP Method:** DELETE

**Description:** Marks an Anggota as deleted by their ID without removing data from the database. The record can be
restored later.

**Request:**

```bash
curl -X DELETE http://localhost:8080/api/v1/anggota/{idAnggota} \
  -H "Authorization: Bearer YOUR_TOKEN_HERE" \
  -H "Content-Type: application/json"
```

**Success Response (200 OK):**

```json
{
  "status": "OK",
  "executionTime": 15,
  "message": "success",
  "data": "Successfully soft deleted anggota: John Doe"
}
```

**Error Responses:**

- **404 Not Found:** Anggota with the given ID does not exist
- **400 Bad Request:** Anggota has already been deleted
- **401 Unauthorized:** Invalid or missing authentication token

---

### 2. Soft Delete Anggota by NPA

**Endpoint:** `DELETE /api/v1/anggota/npa/{npa}`

**HTTP Method:** DELETE

**Description:** Marks an Anggota as deleted by their NPA (Nomor Pokok Anggota) without removing data from the database.
The record can be restored later.

**Request:**

```bash
curl -X DELETE http://localhost:8080/api/v1/anggota/npa/{npa} \
  -H "Authorization: Bearer YOUR_TOKEN_HERE" \
  -H "Content-Type: application/json"
```

**Example:**

```bash
curl -X DELETE http://localhost:8080/api/v1/anggota/npa/12.345 \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json"
```

**Success Response (200 OK):**

```json
{
  "status": "OK",
  "executionTime": 18,
  "message": "success",
  "data": "Successfully soft deleted anggota: John Doe (NPA: 12.345)"
}
```

**Error Responses:**

- **404 Not Found:** Anggota with the given NPA does not exist
- **400 Bad Request:** Anggota has already been deleted
- **401 Unauthorized:** Invalid or missing authentication token

---

### 3. Permanent Delete Anggota (Hard Delete)

**Endpoint:** `DELETE /api/v1/anggota/{idAnggota}/permanent`

**HTTP Method:** DELETE

**Description:** Permanently deletes an Anggota from the database. **This action CANNOT be undone!** All data will be
removed.

**⚠️ WARNING:** This is a destructive operation. Use with caution!

**Request:**

```bash
curl -X DELETE http://localhost:8080/api/v1/anggota/{idAnggota}/permanent \
  -H "Authorization: Bearer YOUR_TOKEN_HERE" \
  -H "Content-Type: application/json"
```

**Success Response (200 OK):**

```json
{
  "status": "OK",
  "executionTime": 20,
  "message": "success",
  "data": "Successfully permanently deleted anggota: John Doe (NPA: 12.345)"
}
```

**Error Responses:**

- **404 Not Found:** Anggota with the given ID does not exist
- **401 Unauthorized:** Invalid or missing authentication token
- **403 Forbidden:** Insufficient permissions for permanent delete

---

### 4. Restore Soft Deleted Anggota

**Endpoint:** `POST /api/v1/anggota/{idAnggota}/restore`

**HTTP Method:** POST

**Description:** Restores a previously soft-deleted Anggota.

**Request:**

```bash
curl -X POST http://localhost:8080/api/v1/anggota/{idAnggota}/restore \
  -H "Authorization: Bearer YOUR_TOKEN_HERE" \
  -H "Content-Type: application/json"
```

**Success Response (200 OK):**

```json
{
  "status": "OK",
  "executionTime": 12,
  "message": "success",
  "data": "Successfully restored anggota: John Doe"
}
```

**Error Responses:**

- **404 Not Found:** Anggota with the given ID does not exist
- **400 Bad Request:** Anggota is not deleted and cannot be restored
- **401 Unauthorized:** Invalid or missing authentication token

---

## Complete Testing Workflow

### Step 1: Get Authentication Token

```bash
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin"}' \
  | python3 -c "import sys, json; print(json.load(sys.stdin)['data']['accessToken'])"
```

Save the token for subsequent requests:

```bash
export TOKEN="YOUR_ACCESS_TOKEN_HERE"
```

### Step 2: Get an Anggota ID

```bash
curl -s -X GET "http://localhost:8080/api/v1/anggota?page=0&size=1" \
  -H "Authorization: Bearer $TOKEN" \
  | python3 -c "import sys, json; data = json.load(sys.stdin); print('ID:', data['data']['content'][0]['npa'] if data['data']['content'] else 'No anggota found')"
```

Save the ID:

```bash
export ANGGOTA_ID="anggota-id-here"
```

---

## Testing Soft Delete Flow

### Step 3A: Soft Delete the Anggota (by ID)

```bash
curl -X DELETE "http://localhost:8080/api/v1/anggota/$ANGGOTA_ID" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json"
```

**OR Soft Delete by NPA:**

```bash
# First get the NPA
export ANGGOTA_NPA="12.345"

# Soft delete by NPA
curl -X DELETE "http://localhost:8080/api/v1/anggota/npa/$ANGGOTA_NPA" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json"
```

### Step 4A: Verify Anggota is Soft Deleted

Try to retrieve the anggota - it should not appear in the list:

```bash
curl -s -X GET "http://localhost:8080/api/v1/anggota?page=0&size=20" \
  -H "Authorization: Bearer $TOKEN"
```

Check the database directly (optional):

```bash
docker exec mysql_annisa mysql -u root -pyu71 annisa \
  -e "SELECT id_anggota, npa, nama_lengkap, deleted, deleted_at, deleted_by FROM t_anggota WHERE id_anggota = '$ANGGOTA_ID';"
```

Expected output:

- `deleted` = 1
- `deleted_at` = timestamp
- `deleted_by` = user ID

### Step 5A: Restore the Anggota

```bash
curl -X POST "http://localhost:8080/api/v1/anggota/$ANGGOTA_ID/restore" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json"
```

### Step 6A: Verify Anggota is Restored

The anggota should now appear in the list again:

```bash
curl -s -X GET "http://localhost:8080/api/v1/anggota?page=0&size=20" \
  -H "Authorization: Bearer $TOKEN"
```

Check the database:

```bash
docker exec mysql_annisa mysql -u root -pyu71 annisa \
  -e "SELECT id_anggota, npa, nama_lengkap, deleted, deleted_at, deleted_by FROM t_anggota WHERE id_anggota = '$ANGGOTA_ID';"
```

Expected output:

- `deleted` = 0
- `deleted_at` = NULL
- `deleted_by` = NULL

---

## Testing Permanent Delete Flow

### Step 3B: Permanently Delete the Anggota

⚠️ **WARNING:** This will permanently remove the record from the database!

```bash
curl -X DELETE "http://localhost:8080/api/v1/anggota/$ANGGOTA_ID/permanent" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json"
```

### Step 4B: Verify Anggota is Permanently Deleted

Try to retrieve the anggota - it should not exist:

```bash
curl -s -X GET "http://localhost:8080/api/v1/anggota?page=0&size=20" \
  -H "Authorization: Bearer $TOKEN"
```

Check the database:

```bash
docker exec mysql_annisa mysql -u root -pyu71 annisa \
  -e "SELECT COUNT(*) as count FROM t_anggota WHERE id_anggota = '$ANGGOTA_ID';"
```

Expected output: `count = 0` (record completely removed)

### Step 5B: Try to Restore (Should Fail)

```bash
curl -X POST "http://localhost:8080/api/v1/anggota/$ANGGOTA_ID/restore" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json"
```

Expected response: **404 Not Found** - Anggota no longer exists

---

## Comparison: Soft Delete vs Permanent Delete

| Feature             | Soft Delete (by ID)           | Soft Delete (by NPA)               | Permanent Delete                        |
|---------------------|-------------------------------|------------------------------------|-----------------------------------------|
| **Endpoint**        | `DELETE /api/v1/anggota/{id}` | `DELETE /api/v1/anggota/npa/{npa}` | `DELETE /api/v1/anggota/{id}/permanent` |
| **Identifier**      | Internal ID                   | NPA (user-facing)                  | Internal ID                             |
| **Data Removal**    | No (marked as deleted)        | No (marked as deleted)             | Yes (completely removed)                |
| **Reversible**      | ✅ Yes (via restore)           | ✅ Yes (via restore)                | ❌ No                                    |
| **Audit Trail**     | ✅ Maintained                  | ✅ Maintained                       | ⚠️ Lost                                 |
| **Database Impact** | Sets flags only               | Sets flags only                    | Deletes record                          |
| **Use Case**        | Regular deletions             | User-friendly deletions            | Cleanup, GDPR requests                  |
| **Risk Level**      | 🟢 Low                        | 🟢 Low                             | 🔴 High                                 |

---

## Implementation Details

### Service Layer (`AnggotaService.java`)

Four methods handle deletion operations:

1. **`softDelete(Principal principal, String idAnggota)`** (lines 668-741)
    - Finds the anggota by ID
    - Validates it's not already deleted
    - Sets `deleted = true`, `deletedAt = now()`, and `deletedBy = userId`
    - Saves the updated record
    - Returns success response

2. **`softDeleteByNpa(Principal principal, String npa)`** (lines 789-821)
    - Finds the anggota by NPA
    - Validates it's not already deleted
    - Sets `deleted = true`, `deletedAt = now()`, and `deletedBy = userId`
    - Saves the updated record
    - Returns success response with NPA in message

3. **`permanentDelete(Principal principal, String idAnggota)`** (lines 830-851)
    - Finds the anggota by ID
    - Stores info for logging
    - Calls `anggotaRepository.delete(anggota)` to remove from database
    - Logs warning with details
    - Returns success response

4. **`restore(Principal principal, String idAnggota)`** (lines 750-780)
    - Finds the anggota by ID
    - Validates it is actually deleted
    - Clears `deleted`, `deletedAt`, and `deletedBy` fields
    - Updates `updatedAt` timestamp
    - Saves the updated record
    - Returns success response

### Controller Layer (`AnggotaController.java`)

Four endpoints were added:

1. **`DELETE /{idAnggota}`** - Soft delete by ID endpoint (line 505)
2. **`DELETE /npa/{npa}`** - Soft delete by NPA endpoint (line 535)
3. **`DELETE /{idAnggota}/permanent`** - Permanent delete endpoint (line 564)
4. **`POST /{idAnggota}/restore`** - Restore endpoint (line 595)

All endpoints:

- Require authentication (Bearer token)
- Accept the anggota ID as a path variable
- Return a standard `BaseResponse<String>` with success/error message
- Include full Swagger/OpenAPI documentation

### Automatic Filtering

The `AnggotaSpecification.withFilters()` method automatically filters out soft-deleted records by adding:

```java
predicates.add(criteriaBuilder.isNull(root.get("deletedAt")));
```

This ensures all queries using the specification exclude soft-deleted records by default.

---

## Testing with Postman

### Collection Variables

- `baseUrl`: `http://localhost:8080`
- `token`: Your authentication token
- `anggotaId`: The ID of the anggota to test with

### Requests to Import

#### 1. Soft Delete Anggota by ID

- Method: `DELETE`
- URL: `{{baseUrl}}/api/v1/anggota/{{anggotaId}}`
- Headers:
    - `Authorization: Bearer {{token}}`
    - `Content-Type: application/json`

#### 2. Soft Delete Anggota by NPA

- Method: `DELETE`
- URL: `{{baseUrl}}/api/v1/anggota/npa/{{npa}}`
- Headers:
    - `Authorization: Bearer {{token}}`
    - `Content-Type: application/json`

#### 3. Permanent Delete Anggota

- Method: `DELETE`
- URL: `{{baseUrl}}/api/v1/anggota/{{anggotaId}}/permanent`
- Headers:
    - `Authorization: Bearer {{token}}`
    - `Content-Type: application/json`

#### 4. Restore Anggota

- Method: `POST`
- URL: `{{baseUrl}}/api/v1/anggota/{{anggotaId}}/restore`
- Headers:
    - `Authorization: Bearer {{token}}`
    - `Content-Type: application/json`

---

## Swagger Documentation

After starting the application, you can access the Swagger UI at:

```
http://localhost:8080/swagger-ui.html
```

Navigate to the "Anggota" section to find and test:

- `DELETE /api/v1/anggota/{idAnggota}` - Soft delete by ID
- `DELETE /api/v1/anggota/npa/{npa}` - Soft delete by NPA
- `DELETE /api/v1/anggota/{idAnggota}/permanent` - Permanent delete
- `POST /api/v1/anggota/{idAnggota}/restore` - Restore

---

## Best Practices

### When to Use Soft Delete

- Regular user-initiated deletions
- When you need to maintain audit trails
- When deletion might be accidental
- For regulatory compliance (data retention)
- When related data exists in other tables

### When to Use Permanent Delete

- Cleanup of test data
- GDPR "right to be forgotten" requests
- Removing duplicate/corrupted records
- Database maintenance operations
- When explicitly requested by administrators

### Security Recommendations

1. **Add role-based access control** for permanent delete
2. **Require confirmation** for permanent delete in UI
3. **Log all deletions** for audit purposes
4. **Implement backup strategy** before permanent deletions
5. **Consider adding "deleted_reason" field** for compliance

---

## Troubleshooting

### Issue: "Anggota not found"

- Verify the anggota ID is correct
- Check if the record exists in the database
- Ensure you're using the ID field, not the NPA

### Issue: "Already deleted"

- The anggota has already been soft deleted
- Use the restore endpoint instead
- Or use permanent delete to remove completely

### Issue: "Not deleted"

- The anggota is not in a deleted state
- Cannot restore an active record
- Use soft delete first if needed

### Issue: "Unauthorized"

- Token may be expired
- Re-authenticate to get a new token
- Verify token is included in Authorization header

### Issue: Cannot restore after permanent delete

- Permanent delete is irreversible
- Record has been completely removed from database
- Must recreate the record if needed

---

## Notes

1. **Soft deleted records are hidden** from all standard queries using the specification filters
2. **Direct repository access** (e.g., `findById()`) will still return soft-deleted records
3. **Audit trail** is maintained with `deletedAt` and `deletedBy` fields for soft deletes
4. **Restore functionality** allows recovering accidentally deleted records
5. **No data loss with soft delete** - all information is preserved
6. **Authorization** - Only authenticated users can delete or restore records
7. **Permanent delete is logged** with WARNING level for monitoring
8. **Permanent delete removes all data** - cannot be recovered

---

## Quick Reference

```bash
# Soft Delete by ID (reversible)
curl -X DELETE "http://localhost:8080/api/v1/anggota/{ID}" \
  -H "Authorization: Bearer $TOKEN"

# Soft Delete by NPA (reversible)
curl -X DELETE "http://localhost:8080/api/v1/anggota/npa/{NPA}" \
  -H "Authorization: Bearer $TOKEN"

# Example: Soft delete by NPA
curl -X DELETE "http://localhost:8080/api/v1/anggota/npa/12.345" \
  -H "Authorization: Bearer $TOKEN"

# Permanent Delete (irreversible)
curl -X DELETE "http://localhost:8080/api/v1/anggota/{ID}/permanent" \
  -H "Authorization: Bearer $TOKEN"

# Restore Soft Deleted
curl -X POST "http://localhost:8080/api/v1/anggota/{ID}/restore" \
  -H "Authorization: Bearer $TOKEN"
```
