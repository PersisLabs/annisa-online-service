# Soft Delete API Testing Guide

## Overview

This guide provides instructions for testing the soft delete and restore functionality for the Anggota (Member) API.

## Prerequisites

- Application running on `http://localhost:8080`
- Valid authentication token
- At least one Anggota record in the database

## API Endpoints

### 1. Soft Delete Anggota

**Endpoint:** `POST /api/v1/anggota/{idAnggota}/soft-delete`

**Description:** Marks an Anggota as deleted without removing data from the database.

**Request:**

```bash
curl -X POST http://localhost:8080/api/v1/anggota/{idAnggota}/soft-delete \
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

### 2. Restore Soft Deleted Anggota

**Endpoint:** `POST /api/v1/anggota/{idAnggota}/restore`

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

### Step 3: Soft Delete the Anggota

```bash
curl -X POST "http://localhost:8080/api/v1/anggota/$ANGGOTA_ID/soft-delete" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json"
```

### Step 4: Verify Anggota is Soft Deleted

Try to retrieve the anggota - it should not appear in the list:

```bash
curl -s -X GET "http://localhost:8080/api/v1/anggota?npa=$ANGGOTA_ID" \
  -H "Authorization: Bearer $TOKEN"
```

Check the database directly (optional):

```bash
docker exec mysql_annisa mysql -u root -pyu71 annisa \
  -e "SELECT id_anggota, npa, nama_lengkap, deleted, deleted_at, deleted_by FROM t_anggota WHERE id_anggota = '$ANGGOTA_ID';"
```

### Step 5: Restore the Anggota

```bash
curl -X POST "http://localhost:8080/api/v1/anggota/$ANGGOTA_ID/restore" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json"
```

### Step 6: Verify Anggota is Restored

The anggota should now appear in the list again:

```bash
curl -s -X GET "http://localhost:8080/api/v1/anggota?npa=$ANGGOTA_ID" \
  -H "Authorization: Bearer $TOKEN"
```

---

## Database Schema Changes

The soft delete functionality uses the following fields from the `Auditable` base class:

| Field        | Type        | Description                                           |
|--------------|-------------|-------------------------------------------------------|
| `deleted`    | boolean     | Flag indicating if record is deleted (default: false) |
| `deleted_at` | timestamp   | Timestamp when record was deleted                     |
| `deleted_by` | varchar(32) | ID of user who deleted the record                     |

These fields were already present in the database schema through the `Auditable` entity.

---

## Implementation Details

### Service Layer (`AnggotaService.java`)

Two new methods were added:

1. **`softDelete(Principal principal, String idAnggota)`**
    - Finds the anggota by ID
    - Validates it's not already deleted
    - Sets `deleted = true`, `deletedAt = now()`, and `deletedBy = userId`
    - Saves the updated record
    - Returns success response

2. **`restore(Principal principal, String idAnggota)`**
    - Finds the anggota by ID
    - Validates it is actually deleted
    - Clears `deleted`, `deletedAt`, and `deletedBy` fields
    - Updates `updatedAt` timestamp
    - Saves the updated record
    - Returns success response

### Controller Layer (`AnggotaController.java`)

Two new endpoints were added:

1. **`POST /{idAnggota}/soft-delete`** - Soft delete endpoint
2. **`POST /{idAnggota}/restore`** - Restore endpoint

Both endpoints:

- Require authentication (Bearer token)
- Accept the anggota ID as a path variable
- Return a standard `BaseResponse<String>` with success/error message
- Include Swagger/OpenAPI documentation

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

### Requests to Import

#### 1. Soft Delete Anggota

- Method: `POST`
- URL: `{{baseUrl}}/api/v1/anggota/{{anggotaId}}/soft-delete`
- Headers:
    - `Authorization: Bearer {{token}}`
    - `Content-Type: application/json`

#### 2. Restore Anggota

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

- `POST /api/v1/anggota/{idAnggota}/soft-delete`
- `POST /api/v1/anggota/{idAnggota}/restore`

---

## Notes

1. **Soft deleted records are hidden** from all standard queries using the specification filters
2. **Direct repository access** (e.g., `findById()`) will still return soft-deleted records
3. **Audit trail** is maintained with `deletedAt` and `deletedBy` fields
4. **Restore functionality** allows recovering accidentally deleted records
5. **No data loss** - all information is preserved in the database
6. **Authorization** - Only authenticated users can soft delete or restore records

---

## Troubleshooting

### Issue: "Anggota not found"

- Verify the anggota ID is correct
- Check if the record exists in the database
- Ensure you're using the ID field, not the NPA

### Issue: "Already deleted"

- The anggota has already been soft deleted
- Use the restore endpoint instead

### Issue: "Not deleted"

- The anggota is not in a deleted state
- Cannot restore an active record

### Issue: "Unauthorized"

- Token may be expired
- Re-authenticate to get a new token
- Verify token is included in Authorization header
