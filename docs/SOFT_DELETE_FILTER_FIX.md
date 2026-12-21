# Soft Delete Filter Fix for findByNpa Methods

## Issue Discovered

While testing the API endpoint `GET /api/v1/anggota/npa/{npa}`, we discovered that the `findByNpa` repository method and
all its usages were **NOT filtering soft-deleted records**. This was inconsistent with the list endpoint which correctly
filters by `deleted_at IS NULL`.

### Impact

This meant that:

- ❌ `GET /api/v1/anggota/npa/{npa}` would return soft-deleted records
- ❌ `DELETE /api/v1/anggota/npa/{npa}` would try to soft-delete already deleted records
- ❌ Update operations could conflict with deleted records
- ❌ Check operations would find deleted records
- ❌ Email/photo operations would work on deleted records

## Fix Applied

### 1. Repository Layer

**File:** `AnggotaRepository.java`

**Added new method:**

```java
Optional<Anggota> findByNpaAndDeletedAtIsNull(String npa);
```

This method finds an Anggota by NPA only if `deleted_at IS NULL`.

**Location:** Line 25

### 2. Service Layer

**File:** `AnggotaService.java`

**Updated 10 methods to use the filtered version:**

#### a) `getByNpa` (Line 126)

Used by: `GET /api/v1/anggota/npa/{npa}` endpoint

**Before:**

```java
Anggota result = anggotaRepository.findByNpa(npa)
        .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User Not Found"));
```

**After:**

```java
Anggota result = anggotaRepository.findByNpaAndDeletedAtIsNull(npa)
    .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, GlobalMessage.ANGGOTA_NOT_FOUND.code,
            GlobalMessage.ANGGOTA_NOT_FOUND.message));
```

**Also fixed:** Changed error message from "USER_NOT_FOUND" to use `GlobalMessage.ANGGOTA_NOT_FOUND` for consistency.

---

#### b) `findByNpa` (Line 135)

Internal method used by other services

**Before:**

```java
return anggotaRepository.findByNpa(npa)
    .

orElseThrow(() ->new

BusinessException(...));
```

**After:**

```java
return anggotaRepository.findByNpaAndDeletedAtIsNull(npa)
    .orElseThrow(() -> new BusinessException(...));
```

---

#### c) `updateCurrentAnggota` (Line 158)

Used by: Update endpoint

**Before:**

```java
Anggota anggotaExist = anggotaRepository.findByNpa(npa)
        .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User Not Found"));
```

**After:**

```java
Anggota anggotaExist = anggotaRepository.findByNpaAndDeletedAtIsNull(npa)
    .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, GlobalMessage.ANGGOTA_NOT_FOUND.code,
            GlobalMessage.ANGGOTA_NOT_FOUND.message));
```

**Also fixed:** Standardized error message.

---

#### d) `setReferenceData` (Line 364)

Used when creating new Anggota to check NPA uniqueness

**Before:**

```java
if(anggotaRepository.findByNpa(dto.getNpa()).

isPresent()){
        throw new

BusinessException(HttpStatus.FOUND, "NPA_ALREADY_EXIST","NPA ALREADY EXIST");
}
```

**After:**

```java
if (anggotaRepository.findByNpaAndDeletedAtIsNull(dto.getNpa()).isPresent()) {
    throw new BusinessException(HttpStatus.FOUND, "NPA_ALREADY_EXIST", "NPA ALREADY EXIST");
}
```

**Reason:** Only check against active NPAs. Allows reusing NPAs from soft-deleted records.

---

#### e) `setReferenceUpdateData` (Line 495)

Used when updating Anggota to validate NPA is not used by another record

**Before:**

```java
boolean npaIsNotUsed = anggotaRepository.findByNpa(anggotaDto.getNpa())
        .map(anggota -> anggota.getId().equals(anggotaExist.getId()))
        .orElse(true);
```

**After:**

```java
boolean npaIsNotUsed = anggotaRepository.findByNpaAndDeletedAtIsNull(anggotaDto.getNpa())
    .map(anggota -> anggota.getId().equals(anggotaExist.getId()))
    .orElse(true);
```

---

#### f) `check` (Line 565)

Used by: Check Anggota endpoint

**Before:**

```java
return anggotaRepository.findByNpa(request.getNpa())
        .

map(anggota ->ResponseBuilder .<BaseResponse<CheckAnggotaDto>>

buildResponse(...))
```

**After:**

```java
return anggotaRepository.findByNpaAndDeletedAtIsNull(request.getNpa())
    .map(anggota -> ResponseBuilder.<BaseResponse<CheckAnggotaDto>>buildResponse(...))
```

---

#### g) `sendEmail` (Line 582)

Used by: Send email to Anggota

**Before:**

```java
Anggota anggota = anggotaRepository.findByNpa(request.getNpa())
        .orElseThrow(() -> new ResourceNotFoundException("Data anggota tidak ditemukan"));
```

**After:**

```java
Anggota anggota = anggotaRepository.findByNpaAndDeletedAtIsNull(request.getNpa())
    .orElseThrow(() -> new ResourceNotFoundException("Data anggota tidak ditemukan"));
```

---

#### h) `setReferenceAndValidateData` (Line 611)

Used when uploading profile photo

**Before:**

```java
Anggota anggota = anggotaRepository.findByNpa(npa)
        .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, ...));
```

**After:**

```java
Anggota anggota = anggotaRepository.findByNpaAndDeletedAtIsNull(npa)
    .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, ...));
```

---

#### i) `getDetailFoto` (Line 652)

Used by: Get photo details endpoint

**Before:**

```java
Anggota anggota = anggotaRepository.findByNpa(npa)
        .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, ...));
```

**After:**

```java
Anggota anggota = anggotaRepository.findByNpaAndDeletedAtIsNull(npa)
    .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, ...));
```

---

#### j) `getDownloadFotoMap` (Line 682)

Used by: Download photo endpoint

**Before:**

```java
Anggota anggota = anggotaRepository.findByNpa(npa)
        .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, ...));
```

**After:**

```java
Anggota anggota = anggotaRepository.findByNpaAndDeletedAtIsNull(npa)
    .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, ...));
```

---

#### k) `softDeleteByNpa` (Line 795)

Used by: `DELETE /api/v1/anggota/npa/{npa}` endpoint

**Before:**

```java
// Find the anggota by NPA
Anggota anggota = anggotaRepository.findByNpa(npa)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, ...));

// Check if already deleted
        if(anggota.

getDeletedAt() !=null){
        throw new

BusinessException(HttpStatus.BAD_REQUEST, "ALREADY_DELETED",
        "Anggota has already been deleted");
}
```

**After:**

```java
// Find the anggota by NPA (only non-deleted records)
Anggota anggota = anggotaRepository.findByNpaAndDeletedAtIsNull(npa)
    .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, ...));
```

**Reason:** If already deleted, return "NOT_FOUND" instead of "ALREADY_DELETED". This makes soft-deleted records appear
as if they don't exist, consistent with API behavior elsewhere.

## Benefits of This Fix

### 1. Consistency Across API

All endpoints now consistently treat soft-deleted records as non-existent:

| Endpoint                           | Before Fix              | After Fix         |
|------------------------------------|-------------------------|-------------------|
| `GET /api/v1/anggota`              | ✅ Filters deleted       | ✅ Filters deleted |
| `GET /api/v1/anggota/npa/{npa}`    | ❌ Returns deleted       | ✅ Returns 404     |
| `DELETE /api/v1/anggota/npa/{npa}` | ⚠️ Allows re-deleting   | ✅ Returns 404     |
| `PUT /api/v1/anggota/{id}`         | ⚠️ Could update deleted | ✅ Returns 404     |
| Photo endpoints                    | ⚠️ Worked on deleted    | ✅ Returns 404     |

### 2. Simplified Logic

Removed the "already deleted" check in `softDeleteByNpa` because:

- If deleted, it won't be found → returns 404 automatically
- Simpler, more consistent error handling
- One less conditional branch to test

### 3. Better Error Messages

Standardized error messages to use `GlobalMessage.ANGGOTA_NOT_FOUND` instead of inconsistent "USER_NOT_FOUND" strings.

### 4. Business Logic Improvement

- **NPA Reuse**: Allows reusing NPAs from soft-deleted records when creating new members
- **Data Protection**: Prevents accidental operations on deleted records
- **Audit Trail**: Maintains consistency in what "deleted" means across the system

## Testing

### Test Case 1: Get Active Anggota by NPA

```bash
curl -X GET "http://localhost:8080/api/v1/anggota/npa/20.0001" \
  -H "Authorization: Bearer $TOKEN"
```

**Expected:** ✅ Returns anggota details

### Test Case 2: Get Deleted Anggota by NPA

```bash
# First, soft delete an anggota
curl -X DELETE "http://localhost:8080/api/v1/anggota/npa/20.0001" \
  -H "Authorization: Bearer $TOKEN"

# Then try to get it
curl -X GET "http://localhost:8080/api/v1/anggota/npa/20.0001" \
  -H "Authorization: Bearer $TOKEN"
```

**Expected:** ✅ Returns 404 NOT_FOUND (appears as if it doesn't exist)

### Test Case 3: Try to Soft Delete Already Deleted Record

```bash
# Delete it once
curl -X DELETE "http://localhost:8080/api/v1/anggota/npa/20.0001" \
  -H "Authorization: Bearer $TOKEN"

# Try to delete again
curl -X DELETE "http://localhost:8080/api/v1/anggota/npa/20.0001" \
  -H "Authorization: Bearer $TOKEN"
```

**Expected:** ✅ Returns 404 NOT_FOUND (not "ALREADY_DELETED")

### Test Case 4: Check if Deleted Anggota Exists

```bash
curl -X POST "http://localhost:8080/api/v1/anggota/check" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"npa":"20.0001"}'  # assuming this NPA is soft-deleted
```

**Expected:** ✅ Returns 404 "Data anggota tidak ditemukan"

### Test Case 5: Reuse NPA from Deleted Record

```bash
# Assuming 20.0001 is soft-deleted
curl -X POST "http://localhost:8080/api/v1/anggota" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"npa":"20.0001", ...other fields...}'
```

**Expected:** ✅ Successfully creates new anggota with reused NPA (NPA uniqueness check ignores deleted records)

## Migration Notes

### No Database Changes Required

This fix only changes application logic, not database schema. No migration scripts needed.

### Backward Compatibility

⚠️ **Breaking Change Alert**: This is a behavior change that affects API responses:

**Before:**

- `GET /api/v1/anggota/npa/20.0001` would return deleted record → HTTP 200
- `DELETE /api/v1/anggota/npa/20.0001` on deleted record → HTTP 400 "ALREADY_DELETED"

**After:**

- `GET /api/v1/anggota/npa/20.0001` for deleted record → HTTP 404 "NOT_FOUND"
- `DELETE /api/v1/anggota/npa/20.0001` on deleted record → HTTP 404 "NOT_FOUND"

**Impact on Clients:**

- Frontend code checking for specific error codes may need updates
- Any automation assuming deleted records are accessible by NPA will need adjustment

### Deployment Steps

1. ✅ Code changes already applied
2. Restart application
3. Test endpoints with deleted records
4. Update frontend error handling if needed
5. Update API documentation

## Related Documentation

- [SOFT_DELETE_FILTER_VERIFICATION.md](./SOFT_DELETE_FILTER_VERIFICATION.md) - Verification that list endpoint filters
  correctly
- [SOFT_DELETE_VERIFICATION_RESULTS.md](./SOFT_DELETE_VERIFICATION_RESULTS.md) - Test results
- [DELETE_API_TESTING.md](../DELETE_API_TESTING.md) - Delete API usage guide

## Summary

✅ **Fixed:** All `findByNpa` usages now filter by `deleted_at IS NULL`

✅ **Added:** New repository method `findByNpaAndDeletedAtIsNull`

✅ **Updated:** 10 service methods to use the filtered version

✅ **Improved:** Error message consistency across the codebase

✅ **Result:** Complete consistency in soft delete behavior across all API endpoints

Soft-deleted records now **truly** behave as if they don't exist in all API operations.
