# HTTP Status Code Enhancement

## Overview

Added `statusCode` field (integer) to all API responses to include the numeric HTTP status code in the response body,
making it easier for clients to parse status information.

## Changes Made

### 1. BaseResponse Class

**File:** `BaseResponse.java`

**Added Field:**

```java
private int statusCode;  // HTTP status code as integer (200, 404, 500, etc.)
```

**Complete Structure:**

```java

@Data
@Builder
public class BaseResponse<T> {
    private HttpStatus status;      // HttpStatus enum (OK, NOT_FOUND, etc.)
    private int statusCode;         // NEW: HTTP status code (200, 404, etc.)
    private long took;              // Response time in milliseconds
    private String message;         // Response message
    private T data;                 // Response data
}
```

### 2. ResponseBuilder Class

**File:** `ResponseBuilder.java`

**Updated to automatically set statusCode:**

```java
public static <T> T buildResponse(HttpStatus status, long took, String message, Object data) {
    return (T) BaseResponse.builder()
            .status(status)
            .statusCode(status.value())  // NEW: Automatically set status code
            .data(data)
            .message(message)
            .took(took)
            .build();
}
```

### 3. ApiError Class

**File:** `ApiError.java`

**Added Field:**

```java
private int statusCode;  // HTTP status code for error responses
```

**Added Backward Compatible Constructor:**

```java
public ApiError(LocalDateTime timestamp, HttpStatus status, String message, String data, List<String> errors) {
    this.timestamp = timestamp;
    this.status = status;
    this.statusCode = status.value();  // Automatically set from HttpStatus
    this.message = message;
    this.data = data;
    this.errors = errors;
}
```

**Complete Structure:**

```java

@Data
@AllArgsConstructor
public class ApiError {
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd-MM-yyyy hh:mm:ss")
    private LocalDateTime timestamp;
    private HttpStatus status;      // HttpStatus enum
    private int statusCode;         // NEW: HTTP status code
    private String message;
    private final String message;
    private String data;
    private List<String> errors;
}
```

## Response Examples

### Success Response

#### Before:

```json
{
  "status": "OK",
  "took": 125,
  "message": "success",
  "data": {
    "idAnggota": "001e9da645b743deb8fb8875a43f5aea",
    "npa": "20.1133",
    "nama": "Nur Ramlah"
  }
}
```

#### After:

```json
{
  "status": "OK",
  "statusCode": 200,
  "took": 125,
  "message": "success",
  "data": {
    "idAnggota": "001e9da645b743deb8fb8875a43f5aea",
    "npa": "20.1133",
    "nama": "Nur Ramlah"
  }
}
```

### Error Response (Business Exception)

#### Before:

```json
{
  "timestamp": "27-10-2025 08:37:40",
  "status": "NOT_FOUND",
  "message": "Not Found Data",
  "data": null,
  "errors": [
    "Anggota Not Found"
  ]
}
```

#### After:

```json
{
  "timestamp": "27-10-2025 08:37:40",
  "status": "NOT_FOUND",
  "statusCode": 404,
  "message": "Not Found Data",
  "data": null,
  "errors": [
    "Anggota Not Found"
  ]
}
```

### Validation Error Response

#### Before:

```json
{
  "timestamp": "27-10-2025 09:15:23",
  "status": "BAD_REQUEST",
  "message": "Validation Failed",
  "data": null,
  "errors": [
    "npa: must not be blank",
    "email: must be a well-formed email address"
  ]
}
```

#### After:

```json
{
  "timestamp": "27-10-2025 09:15:23",
  "status": "BAD_REQUEST",
  "statusCode": 400,
  "message": "Validation Failed",
  "data": null,
  "errors": [
    "npa: must not be blank",
    "email: must be a well-formed email address"
  ]
}
```

### Paginated Response

#### Before:

```json
{
  "status": "OK",
  "took": 234,
  "message": "success",
  "data": {
    "content": [
      {
        "idAnggota": "001e9da645b743deb8fb8875a43f5aea",
        "npa": "20.1133",
        "nama": "Nur Ramlah"
      }
    ],
    "pageable": {
      "pageNumber": 0,
      "pageSize": 20
    },
    "totalPages": 101,
    "totalElements": 2017
  }
}
```

#### After:

```json
{
  "status": "OK",
  "statusCode": 200,
  "took": 234,
  "message": "success",
  "data": {
    "content": [
      {
        "idAnggota": "001e9da645b743deb8fb8875a43f5aea",
        "npa": "20.1133",
        "nama": "Nur Ramlah"
      }
    ],
    "pageable": {
      "pageNumber": 0,
      "pageSize": 20
    },
    "totalPages": 101,
    "totalElements": 2017
  }
}
```

## HTTP Status Codes Reference

### Success Codes (2xx)

| Code | Status     | When Used                          |
|------|------------|------------------------------------|
| 200  | OK         | Successful GET, PUT, PATCH, DELETE |
| 201  | CREATED    | Successful POST (resource created) |
| 204  | NO_CONTENT | Successful DELETE (no content)     |

### Client Error Codes (4xx)

| Code | Status                 | When Used                                   |
|------|------------------------|---------------------------------------------|
| 400  | BAD_REQUEST            | Validation errors, malformed JSON           |
| 401  | UNAUTHORIZED           | Missing or invalid authentication           |
| 403  | FORBIDDEN              | Authenticated but not authorized            |
| 404  | NOT_FOUND              | Resource not found (including soft-deleted) |
| 409  | CONFLICT               | Resource conflict (e.g., duplicate NPA)     |
| 415  | UNSUPPORTED_MEDIA_TYPE | Wrong content-type                          |

### Server Error Codes (5xx)

| Code | Status                | When Used                           |
|------|-----------------------|-------------------------------------|
| 500  | INTERNAL_SERVER_ERROR | Unexpected server errors, S3 errors |

## Benefits

### 1. Easier Client-Side Parsing

**Before:**

```javascript
// Client had to parse enum string
if (response.status === "NOT_FOUND") {
    // handle 404
}
```

**After:**

```javascript
// Can use standard status code
if (response.statusCode === 404) {
    // handle 404
}
```

### 2. Framework Agnostic

- Status codes are universal HTTP standard
- Works with any HTTP client library
- Easier for non-Spring Boot clients to understand

### 3. Better Monitoring

- Log aggregation tools can parse numeric codes more easily
- Standard dashboards work without enum mapping
- Better compatibility with APM tools

### 4. OpenAPI/Swagger Integration

OpenAPI specifications naturally work with numeric status codes:

```yaml
responses:
  '200':
    description: Successful response
    content:
      application/json:
        schema:
          type: object
          properties:
            statusCode:
              type: integer
              example: 200
```

## Backward Compatibility

✅ **Fully Backward Compatible**

- The `status` field (enum) is **still present**
- Existing clients using `status` field will continue to work
- New clients can use `statusCode` field
- No breaking changes to API contracts

## Testing

### Test All Response Types

```bash
TOKEN="your-token-here"

# 1. Test Success Response (200)
curl -X GET "http://localhost:8080/api/v1/anggota?page=0&size=1" \
  -H "Authorization: Bearer $TOKEN" | jq '{status, statusCode, message}'

# 2. Test Not Found (404)
curl -X GET "http://localhost:8080/api/v1/anggota/npa/99.9999" \
  -H "Authorization: Bearer $TOKEN" | jq '{status, statusCode, message}'

# 3. Test Validation Error (400)
curl -X POST "http://localhost:8080/api/v1/anggota" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"npa":""}' | jq '{status, statusCode, message, errors}'

# 4. Test Business Error (404 for deleted record)
# First soft delete a record, then try to get it
ANGGOTA_ID="some-id"
curl -X DELETE "http://localhost:8080/api/v1/anggota/$ANGGOTA_ID" \
  -H "Authorization: Bearer $TOKEN"

curl -X GET "http://localhost:8080/api/v1/anggota/$ANGGOTA_ID" \
  -H "Authorization: Bearer $TOKEN" | jq '{status, statusCode, message}'
```

### Expected Output

```json
// Success (200)
{
  "status": "OK",
  "statusCode": 200,
  "message": "success"
}

// Not Found (404)
{
  "status": "NOT_FOUND",
  "statusCode": 404,
  "message": "Not Found Data"
}

// Validation Error (400)
{
  "status": "BAD_REQUEST",
  "statusCode": 400,
  "message": "Validation Failed",
  "errors": [
    "npa: must not be blank"
  ]
}
```

## Frontend Usage Examples

### React Example

```javascript
const fetchAnggota = async (npa) => {
    try {
        const response = await fetch(`/api/v1/anggota/npa/${npa}`, {
            headers: {'Authorization': `Bearer ${token}`}
        });

        const data = await response.json();

        // Use numeric status code
        switch (data.statusCode) {
            case 200:
                console.log('Success:', data.data);
                break;
            case 404:
                console.log('Anggota not found');
                break;
            case 400:
                console.log('Validation errors:', data.errors);
                break;
            default:
                console.log('Unexpected status:', data.statusCode);
        }
    } catch (error) {
        console.error('Network error:', error);
    }
};
```

### Angular Example

```typescript
interface ApiResponse<T> {
    status: string;
    statusCode: number;  // Now available!
    took: number;
    message: string;
    data: T;
}

getAnggota(npa
:
string
):
Observable < Anggota > {
    return this.http.get<ApiResponse<Anggota>>(`/api/v1/anggota/npa/${npa}`)
        .pipe(
            map(response => {
                if (response.statusCode === 200) {
                    return response.data;
                }
                throw new Error(`Error ${response.statusCode}: ${response.message}`);
            })
        );
}
```

### Vue Example

```javascript
async
fetchAnggota(npa)
{
    const response = await axios.get(`/api/v1/anggota/npa/${npa}`, {
        headers: {Authorization: `Bearer ${this.token}`}
    });

    // Easy status code checking
    if (response.data.statusCode === 200) {
        this.anggota = response.data.data;
    } else if (response.data.statusCode === 404) {
        this.showError('Anggota tidak ditemukan');
    }
}
```

## Migration Notes

### No Action Required

✅ This is a **non-breaking enhancement**

- No database migrations needed
- No API endpoint changes
- No configuration updates required
- Existing clients continue to work

### Optional: Update Frontend

Frontend teams may **optionally** update their code to use `statusCode` instead of parsing the `status` enum string for
cleaner, more standard code.

## Summary

✅ **Added:** `statusCode` field to all responses (BaseResponse and ApiError)

✅ **Backward Compatible:** Existing `status` enum field retained

✅ **Automatic:** ResponseBuilder and ApiError constructor auto-populate statusCode

✅ **Consistent:** Works for both success and error responses

✅ **Standard:** Uses universal HTTP status codes (200, 404, 400, etc.)

All API responses now include both the enum status ("OK", "NOT_FOUND") and numeric status code (200, 404) for maximum
client flexibility!
