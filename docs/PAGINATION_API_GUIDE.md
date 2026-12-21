# Anggota Pagination API Guide

## Overview

This guide provides comprehensive documentation for using the enhanced pagination API for the Anggota (Member) listing
endpoint.

## Endpoint

```
GET /api/v1/anggota
```

## Features

- ✅ Spring Data Pageable support
- ✅ Multiple filter options
- ✅ Multi-field sorting
- ✅ Full OpenAPI/Swagger documentation
- ✅ Response examples included

---

## Pagination Parameters

### Basic Parameters

| Parameter | Type    | Default  | Description                                |
|-----------|---------|----------|--------------------------------------------|
| `page`    | integer | 0        | Page number (0-indexed)                    |
| `size`    | integer | 20       | Number of items per page (max: 100)        |
| `sort`    | string  | nama,asc | Sort criteria in format: `field,direction` |

### Available Sort Fields

- `nama` - Member name (default)
- `npa` - Nomor Pokok Anggota
- `email` - Email address
- `statusAktif` - Active status
- `tanggalLahir` - Birth date
- `levelPkp` - PKP level

### Sort Directions

- `asc` - Ascending order (default)
- `desc` - Descending order

---

## Filter Parameters

All filters are optional and can be combined for complex queries.

| Parameter       | Type    | Match Type                | Description         | Example            |
|-----------------|---------|---------------------------|---------------------|--------------------|
| `npa`           | string  | Exact                     | Nomor Pokok Anggota | `12.345`           |
| `nama`          | string  | Partial, case-insensitive | Member name         | `john`             |
| `email`         | string  | Partial, case-insensitive | Email address       | `john@example.com` |
| `noTelpon`      | string  | Partial                   | Phone number        | `081234567890`     |
| `statusMerital` | enum    | Exact                     | Marital status      | `MENIKAH`          |
| `golDarah`      | enum    | Exact                     | Blood type          | `A`                |
| `statusAktif`   | enum    | Exact                     | Active status       | `ACTIVE`           |
| `levelPkp`      | integer | Exact                     | PKP level (1-5)     | `3`                |

### Filter Enum Values

#### Status Merital (Marital Status)

- `SINGLE` - Single
- `MENIKAH` - Married
- `JANDA` - Widow/Widower

#### Gol Darah (Blood Type)

- `A` - Blood type A
- `B` - Blood type B
- `AB` - Blood type AB
- `O` - Blood type O

#### Status Aktif (Active Status)

- `ACTIVE` - Active member
- `NON-ACTIVE` - Non-active member
- `TIDAK HEREGISTRASI` - Not re-registered
- `MUTASI KE PERSISTRI` - Transferred to Persistri
- `MENINGGAL` - Deceased
- `MENGUNDURKAN DIRI` - Resigned

---

## Usage Examples

### 1. Basic Pagination

**Get first page (default settings):**

```bash
curl -X GET "http://localhost:8080/api/v1/anggota" \
  -H "Authorization: Bearer $TOKEN"
```

**Get specific page with custom size:**

```bash
curl -X GET "http://localhost:8080/api/v1/anggota?page=2&size=50" \
  -H "Authorization: Bearer $TOKEN"
```

### 2. Sorting

**Sort by name descending:**

```bash
curl -X GET "http://localhost:8080/api/v1/anggota?sort=nama,desc" \
  -H "Authorization: Bearer $TOKEN"
```

**Multiple sort criteria (status first, then name):**

```bash
curl -X GET "http://localhost:8080/api/v1/anggota?sort=statusAktif,asc&sort=nama,asc" \
  -H "Authorization: Bearer $TOKEN"
```

**Sort by PKP level descending:**

```bash
curl -X GET "http://localhost:8080/api/v1/anggota?sort=levelPkp,desc&page=0&size=20" \
  -H "Authorization: Bearer $TOKEN"
```

### 3. Filtering

**Filter by name (partial match):**

```bash
curl -X GET "http://localhost:8080/api/v1/anggota?nama=john" \
  -H "Authorization: Bearer $TOKEN"
```

**Filter by exact NPA:**

```bash
curl -X GET "http://localhost:8080/api/v1/anggota?npa=12.345" \
  -H "Authorization: Bearer $TOKEN"
```

**Filter by active status:**

```bash
curl -X GET "http://localhost:8080/api/v1/anggota?statusAktif=ACTIVE" \
  -H "Authorization: Bearer $TOKEN"
```

**Filter by blood type:**

```bash
curl -X GET "http://localhost:8080/api/v1/anggota?golDarah=A" \
  -H "Authorization: Bearer $TOKEN"
```

**Filter by email (partial match):**

```bash
curl -X GET "http://localhost:8080/api/v1/anggota?email=@gmail.com" \
  -H "Authorization: Bearer $TOKEN"
```

**Filter by PKP level:**

```bash
curl -X GET "http://localhost:8080/api/v1/anggota?levelPkp=3" \
  -H "Authorization: Bearer $TOKEN"
```

### 4. Combined Queries

**Active members with blood type A, sorted by name:**

```bash
curl -X GET "http://localhost:8080/api/v1/anggota?statusAktif=ACTIVE&golDarah=A&sort=nama,asc" \
  -H "Authorization: Bearer $TOKEN"
```

**Married members in Jakarta area, paginated:**

```bash
curl -X GET "http://localhost:8080/api/v1/anggota?statusMerital=MENIKAH&nama=jakarta&page=0&size=25" \
  -H "Authorization: Bearer $TOKEN"
```

**Complex query with multiple filters and sorting:**

```bash
curl -X GET "http://localhost:8080/api/v1/anggota?statusAktif=ACTIVE&levelPkp=3&sort=levelPkp,desc&sort=nama,asc&page=1&size=30" \
  -H "Authorization: Bearer $TOKEN"
```

### 5. URL Encoding

When using filters with special characters, ensure proper URL encoding:

```bash
# Email filter with @ symbol
curl -X GET "http://localhost:8080/api/v1/anggota?email=john%40example.com" \
  -H "Authorization: Bearer $TOKEN"

# Name filter with space
curl -X GET "http://localhost:8080/api/v1/anggota?nama=john%20doe" \
  -H "Authorization: Bearer $TOKEN"
```

---

## Response Structure

### Success Response (200 OK)

```json
{
  "timestamp": "27-10-2025 10:30:45",
  "status": "OK",
  "executionTime": 125,
  "message": "success",
  "data": {
    "content": [
      {
        "npa": "12.345",
        "nama": "John Doe",
        "tempat": "Jakarta",
        "tanggalLahir": "15-05-1990",
        "statusMerital": "MENIKAH",
        "pekerjaan": "Engineer",
        "golDarah": "A",
        "email": "john@example.com",
        "noTelpon": "081234567890",
        "alamat": "Jl. Example No. 123",
        "jenisKeanggotaan": "BIASA",
        "statusAktif": "ACTIVE",
        "levelPkp": 3,
        "pw": {
          "kdPw": "PW001",
          "namaWilayah": "Jakarta"
        },
        "pd": {
          "kdPd": "PD001",
          "namaPd": "Jakarta Pusat"
        },
        "pc": {
          "kdPc": "PC001",
          "namaPc": "Menteng"
        }
      }
    ],
    "pageable": {
      "pageNumber": 0,
      "pageSize": 20,
      "sort": {
        "sorted": true,
        "unsorted": false,
        "empty": false
      },
      "offset": 0,
      "paged": true,
      "unpaged": false
    },
    "totalPages": 5,
    "totalElements": 95,
    "last": false,
    "size": 20,
    "number": 0,
    "sort": {
      "sorted": true,
      "unsorted": false,
      "empty": false
    },
    "numberOfElements": 20,
    "first": true,
    "empty": false
  }
}
```

### Response Fields Explanation

#### Pagination Metadata

| Field              | Type    | Description                               |
|--------------------|---------|-------------------------------------------|
| `content`          | array   | Array of anggota objects for current page |
| `totalPages`       | integer | Total number of pages                     |
| `totalElements`    | integer | Total number of items across all pages    |
| `size`             | integer | Size of the page (items per page)         |
| `number`           | integer | Current page number (0-indexed)           |
| `numberOfElements` | integer | Number of elements in current page        |
| `first`            | boolean | Whether this is the first page            |
| `last`             | boolean | Whether this is the last page             |
| `empty`            | boolean | Whether the page is empty                 |

#### Pageable Object

| Field        | Description                              |
|--------------|------------------------------------------|
| `pageNumber` | Current page number                      |
| `pageSize`   | Number of items per page                 |
| `offset`     | Offset of the first item in current page |
| `paged`      | Whether pagination is enabled            |
| `sort`       | Sorting information                      |

---

## Swagger/OpenAPI Documentation

### Accessing Swagger UI

Once the application is running, access the interactive API documentation at:

```
http://localhost:8080/swagger-ui.html
```

### Features in Swagger UI

1. **Interactive Testing**
    - Try out API calls directly from the browser
    - Automatic parameter validation
    - Real-time response preview

2. **Parameter Documentation**
    - Detailed descriptions for each parameter
    - Example values
    - Allowable values for enums
    - Type and format specifications

3. **Response Examples**
    - Full example responses with actual data
    - Schema documentation
    - Error response examples

4. **@ParameterObject Integration**
    - Pageable parameters are properly documented
    - Shows page, size, and sort parameters
    - Includes examples for each parameter

---

## Best Practices

### 1. Pagination

✅ **DO:**

- Always specify `size` parameter to control result set
- Use reasonable page sizes (10-50 items)
- Implement infinite scroll or "Load More" in UI
- Cache frequently accessed pages

❌ **DON'T:**

- Request very large page sizes (>100)
- Skip pagination for large datasets
- Assume page numbers start at 1 (they start at 0)

### 2. Filtering

✅ **DO:**

- Combine multiple filters for precise results
- Use partial matching for user-friendly searches
- Validate filter values on client side
- Provide clear filter UI feedback

❌ **DON'T:**

- Send empty filter parameters
- Rely solely on client-side filtering
- Forget to URL-encode special characters

### 3. Sorting

✅ **DO:**

- Use multi-field sorting for tie-breaking
- Provide default sort order
- Allow users to change sort direction
- Document available sort fields

❌ **DON'T:**

- Sort by non-indexed fields in production
- Use more than 3-4 sort criteria
- Forget to specify sort direction

### 4. Performance

✅ **DO:**

- Use appropriate page sizes
- Implement caching where possible
- Index frequently sorted/filtered fields
- Monitor slow queries

❌ **DON'T:**

- Fetch all data and paginate in memory
- Ignore database query performance
- Over-fetch data in responses

---

## Testing Guide

### 1. Basic Pagination Test

```bash
# Test token
export TOKEN="your-jwt-token"

# Test default pagination
curl -X GET "http://localhost:8080/api/v1/anggota?page=0&size=5" \
  -H "Authorization: Bearer $TOKEN" | jq '.data | {totalElements, size, number}'
```

### 2. Filter Testing

```bash
# Test name filter
curl -X GET "http://localhost:8080/api/v1/anggota?nama=test" \
  -H "Authorization: Bearer $TOKEN" | jq '.data.content[].nama'

# Test status filter
curl -X GET "http://localhost:8080/api/v1/anggota?statusAktif=ACTIVE&size=3" \
  -H "Authorization: Bearer $TOKEN" | jq '.data.content[].statusAktif'
```

### 3. Sorting Testing

```bash
# Test ascending sort
curl -X GET "http://localhost:8080/api/v1/anggota?sort=nama,asc&size=5" \
  -H "Authorization: Bearer $TOKEN" | jq '.data.content[].nama'

# Test descending sort
curl -X GET "http://localhost:8080/api/v1/anggota?sort=nama,desc&size=5" \
  -H "Authorization: Bearer $TOKEN" | jq '.data.content[].nama'
```

### 4. Edge Cases

```bash
# Test empty result
curl -X GET "http://localhost:8080/api/v1/anggota?npa=NONEXISTENT" \
  -H "Authorization: Bearer $TOKEN" | jq '.data.empty'

# Test page out of bounds
curl -X GET "http://localhost:8080/api/v1/anggota?page=9999&size=10" \
  -H "Authorization: Bearer $TOKEN" | jq '.data'

# Test invalid sort field (should fallback to default)
curl -X GET "http://localhost:8080/api/v1/anggota?sort=invalidField,asc" \
  -H "Authorization: Bearer $TOKEN"
```

---

## Common Issues and Solutions

### Issue 1: Empty Results

**Problem:** API returns empty content array

**Solutions:**

- Check if filters are too restrictive
- Verify soft-deleted records are excluded
- Confirm data exists in database
- Check page number isn't beyond last page

### Issue 2: Slow Response

**Problem:** API takes too long to respond

**Solutions:**

- Reduce page size
- Add database indexes on filter/sort fields
- Optimize complex queries
- Implement caching

### Issue 3: Sorting Not Working

**Problem:** Results not sorted as expected

**Solutions:**

- Verify sort field name is correct
- Check sort direction (asc/desc)
- Ensure field is sortable
- Look for typos in parameter

### Issue 4: Filter Not Applied

**Problem:** Filter doesn't seem to work

**Solutions:**

- Verify parameter name spelling
- Check filter value format
- Ensure URL encoding for special characters
- Confirm enum values are correct

---

## Quick Reference

### Common Query Patterns

```bash
# Pattern 1: List active members, paginated
/api/v1/anggota?statusAktif=ACTIVE&page=0&size=20

# Pattern 2: Search by name
/api/v1/anggota?nama=john&sort=nama,asc

# Pattern 3: Filter by multiple criteria
/api/v1/anggota?statusAktif=ACTIVE&levelPkp=3&golDarah=A

# Pattern 4: Get top PKP members
/api/v1/anggota?sort=levelPkp,desc&size=10

# Pattern 5: Complex search with sorting
/api/v1/anggota?statusMerital=MENIKAH&statusAktif=ACTIVE&sort=nama,asc&page=0&size=25
```

### HTTP Status Codes

| Code | Meaning      | Common Cause                            |
|------|--------------|-----------------------------------------|
| 200  | Success      | Request processed successfully          |
| 400  | Bad Request  | Invalid pagination or filter parameters |
| 401  | Unauthorized | Missing or invalid authentication token |
| 404  | Not Found    | Invalid endpoint                        |
| 500  | Server Error | Internal server error                   |

---

## Support

For additional help:

1. Check Swagger UI documentation at `/swagger-ui.html`
2. Review API response error messages
3. Check application logs for detailed errors
4. Verify authentication token is valid

---

## Version History

- **v1.0** - Initial release with basic pagination
- **v2.0** - Added enhanced SpringDoc documentation
    - Added @ParameterObject for Pageable
    - Added detailed parameter descriptions
    - Added response examples
    - Added filtering and sorting documentation
