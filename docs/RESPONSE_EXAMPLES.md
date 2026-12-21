# API Response Examples with Status Code

## Quick Reference

All API responses now include a `statusCode` field containing the numeric HTTP status code.

## Success Responses

### 1. Get Single Anggota (200 OK)

**Request:**

```bash
GET /api/v1/anggota/npa/20.1133
Authorization: Bearer {token}
```

**Response:**

```json
{
  "status": "OK",
  "statusCode": 200,
  "took": 45,
  "message": "success",
  "data": {
    "idAnggota": "001e9da645b743deb8fb8875a43f5aea",
    "npa": "20.1133",
    "nama": "Nur Ramlah",
    "email": "nur.ramlah@example.com",
    "statusAktif": "ACTIVE",
    "levelPkp": 3
  }
}
```

### 2. List Anggota with Pagination (200 OK)

**Request:**

```bash
GET /api/v1/anggota?page=0&size=2&sort=nama,asc
Authorization: Bearer {token}
```

**Response:**

```json
{
  "status": "OK",
  "statusCode": 200,
  "took": 123,
  "message": "success",
  "data": {
    "content": [
      {
        "idAnggota": "001e9da645b743deb8fb8875a43f5aea",
        "npa": "20.1133",
        "nama": "Nur Ramlah"
      },
      {
        "idAnggota": "002a8dae1f8d494fb03b23786d0ba6c1",
        "npa": "99.0010",
        "nama": "Asmadi Adika Sinaga"
      }
    ],
    "pageable": {
      "pageNumber": 0,
      "pageSize": 2,
      "sort": {
        "sorted": true,
        "empty": false
      },
      "offset": 0,
      "paged": true,
      "unpaged": false
    },
    "totalPages": 1009,
    "totalElements": 2017,
    "last": false,
    "size": 2,
    "number": 0,
    "first": true,
    "numberOfElements": 2,
    "empty": false
  }
}
```

### 3. Create Anggota (200 OK)

**Request:**

```bash
POST /api/v1/anggota
Authorization: Bearer {token}
Content-Type: application/json

{
  "npa": "99.TEST01",
  "nama": "Test User",
  ...
}
```

**Response:**

```json
{
  "status": "OK",
  "statusCode": 200,
  "took": 567,
  "message": "success",
  "data": {
    "idAnggota": "abc123def456...",
    "npa": "99.TEST01",
    "nama": "Test User",
    "regDate": "2025-10-27T10:30:00"
  }
}
```

### 4. Soft Delete Success (200 OK)

**Request:**

```bash
DELETE /api/v1/anggota/{idAnggota}
Authorization: Bearer {token}
```

**Response:**

```json
{
  "status": "OK",
  "statusCode": 200,
  "took": 89,
  "message": "success",
  "data": "Successfully soft deleted anggota: Nur Ramlah"
}
```

### 5. Restore Success (200 OK)

**Request:**

```bash
POST /api/v1/anggota/{idAnggota}/restore
Authorization: Bearer {token}
```

**Response:**

```json
{
  "status": "OK",
  "statusCode": 200,
  "took": 78,
  "message": "success",
  "data": "Successfully restored anggota: Nur Ramlah"
}
```

## Error Responses

### 1. Not Found (404)

**Request:**

```bash
GET /api/v1/anggota/npa/99.NOTEXIST
Authorization: Bearer {token}
```

**Response:**

```json
{
  "timestamp": "27-10-2025 10:45:23",
  "status": "NOT_FOUND",
  "statusCode": 404,
  "message": "Not Found Data",
  "data": null,
  "errors": [
    "Anggota Not Found"
  ]
}
```

### 2. Soft-Deleted Record (404)

**Request:**

```bash
GET /api/v1/anggota/npa/20.1133
# Assuming this NPA was soft-deleted
Authorization: Bearer {token}
```

**Response:**

```json
{
  "timestamp": "27-10-2025 10:46:15",
  "status": "NOT_FOUND",
  "statusCode": 404,
  "message": "Not Found Data",
  "data": null,
  "errors": [
    "Anggota Not Found"
  ]
}
```

### 3. Validation Error (400)

**Request:**

```bash
POST /api/v1/anggota
Authorization: Bearer {token}
Content-Type: application/json

{
  "npa": "",
  "email": "invalid-email"
}
```

**Response:**

```json
{
  "timestamp": "27-10-2025 10:47:30",
  "status": "BAD_REQUEST",
  "statusCode": 400,
  "message": "Validation Failed",
  "data": null,
  "errors": [
    "npa: must not be blank",
    "email: must be a well-formed email address",
    "nama: must not be null"
  ]
}
```

### 4. Duplicate NPA (302 FOUND)

**Request:**

```bash
POST /api/v1/anggota
Authorization: Bearer {token}
Content-Type: application/json

{
  "npa": "20.1133",  # NPA already exists
  ...
}
```

**Response:**

```json
{
  "timestamp": "27-10-2025 10:48:12",
  "status": "FOUND",
  "statusCode": 302,
  "message": "Found Data",
  "data": null,
  "errors": [
    "NPA ALREADY EXIST"
  ]
}
```

### 5. Invalid JSON Format (400)

**Request:**

```bash
POST /api/v1/anggota
Authorization: Bearer {token}
Content-Type: application/json

{
  "npa": "99.TEST",
  "statusMerital": "INVALID_VALUE"  # Invalid enum
}
```

**Response:**

```json
{
  "timestamp": "27-10-2025 10:49:05",
  "status": "BAD_REQUEST",
  "statusCode": 400,
  "message": "Invalid Request Content",
  "data": null,
  "errors": [
    "Field 'statusMerital': Invalid value 'INVALID_VALUE' for type StatusMerital"
  ]
}
```

### 6. Unauthorized (401)

**Request:**

```bash
GET /api/v1/anggota?page=0&size=10
# No Authorization header
```

**Response:**

```json
{
  "timestamp": "27-10-2025 10:50:00",
  "status": "UNAUTHORIZED",
  "statusCode": 401,
  "message": "Unauthorized",
  "data": null,
  "errors": [
    "Full authentication is required to access this resource"
  ]
}
```

### 7. Forbidden (403)

**Request:**

```bash
PUT /api/v1/anggota/current/20.1133
Authorization: Bearer {token}
# Trying to update another user's data
```

**Response:**

```json
{
  "timestamp": "27-10-2025 10:51:15",
  "status": "FORBIDDEN",
  "statusCode": 403,
  "message": "Access Denied",
  "data": null,
  "errors": [
    "Access is denied"
  ]
}
```

### 8. Unsupported Media Type (415)

**Request:**

```bash
POST /api/v1/anggota
Authorization: Bearer {token}
Content-Type: text/plain

npa=99.TEST&nama=Test
```

**Response:**

```json
{
  "timestamp": "27-10-2025 10:52:30",
  "status": "UNSUPPORTED_MEDIA_TYPE",
  "statusCode": 415,
  "message": "Unsupported Media Type",
  "data": null,
  "errors": [
    "text/plain media type is not supported. Supported media types are application/json, "
  ]
}
```

### 9. Missing Required Parameter (400)

**Request:**

```bash
GET /api/v1/anggota/search
# Missing required parameter
Authorization: Bearer {token}
```

**Response:**

```json
{
  "timestamp": "27-10-2025 10:53:10",
  "status": "BAD_REQUEST",
  "statusCode": 400,
  "message": "Missing Parameters",
  "data": null,
  "errors": [
    "Parameter 'npa' (String) is required but missing"
  ]
}
```

### 10. Internal Server Error (500)

**Request:**

```bash
GET /api/v1/anggota/photo/20.1133/download
Authorization: Bearer {token}
# Photo file missing from S3
```

**Response:**

```json
{
  "timestamp": "27-10-2025 10:54:45",
  "status": "INTERNAL_SERVER_ERROR",
  "statusCode": 500,
  "message": "ERROR",
  "data": null,
  "errors": [
    "FILE NOT FOUND"
  ]
}
```

## Status Code Quick Reference

| Status Code | Status Name            | Common Scenarios                         |
|-------------|------------------------|------------------------------------------|
| 200         | OK                     | Successful GET, PUT, DELETE, POST        |
| 302         | FOUND                  | Duplicate resource (NPA exists)          |
| 400         | BAD_REQUEST            | Validation errors, malformed JSON        |
| 401         | UNAUTHORIZED           | Missing or invalid token                 |
| 403         | FORBIDDEN              | Valid token but insufficient permissions |
| 404         | NOT_FOUND              | Resource not found, soft-deleted records |
| 415         | UNSUPPORTED_MEDIA_TYPE | Wrong Content-Type header                |
| 500         | INTERNAL_SERVER_ERROR  | Server errors, S3 errors                 |

## Client-Side Handling

### JavaScript Example

```javascript
async function getAnggota(npa) {
  const response = await fetch(`/api/v1/anggota/npa/${npa}`, {
    headers: { 'Authorization': `Bearer ${token}` }
  });

  const result = await response.json();

  // Use statusCode for clean conditionals
  switch (result.statusCode) {
    case 200:
      console.log('Success:', result.data);
      return result.data;

    case 404:
      console.log('Not found');
      showNotification('Anggota tidak ditemukan');
      return null;

    case 400:
      console.log('Validation errors:', result.errors);
      showErrors(result.errors);
      return null;

    case 401:
      console.log('Unauthorized');
      redirectToLogin();
      return null;

    case 500:
      console.log('Server error');
      showNotification('Terjadi kesalahan server');
      return null;

    default:
      console.log('Unexpected status:', result.statusCode);
      return null;
  }
}
```

### Python Example

```python
import requests

def get_anggota(npa, token):
    response = requests.get(
        f'http://localhost:8080/api/v1/anggota/npa/{npa}',
        headers={'Authorization': f'Bearer {token}'}
    )

    result = response.json()

    if result['statusCode'] == 200:
        return result['data']
    elif result['statusCode'] == 404:
        print('Anggota not found')
        return None
    elif result['statusCode'] == 400:
        print('Validation errors:', result['errors'])
        return None
    else:
        print(f"Error {result['statusCode']}: {result['message']}")
        return None
```

### Java/Android Example

```java
public void getAnggota(String npa, String token) {
    // Using Retrofit or similar
    api.getAnggota(npa).enqueue(new Callback<BaseResponse<AnggotaDto>>() {
        @Override
        public void onResponse(Call<BaseResponse<AnggotaDto>> call, Response<BaseResponse<AnggotaDto>> response) {
            BaseResponse<AnggotaDto> result = response.body();

            switch (result.getStatusCode()) {
                case 200:
                    showAnggota(result.getData());
                    break;
                case 404:
                    showToast("Anggota tidak ditemukan");
                    break;
                case 400:
                    showErrors(result.getErrors());
                    break;
                default:
                    showToast("Error: " + result.getMessage());
            }
        }

        @Override
        public void onFailure(Call<BaseResponse<AnggotaDto>> call, Throwable t) {
            showToast("Network error");
        }
    });
}
```

## Testing Checklist

- [ ] Test successful GET request shows `statusCode: 200`
- [ ] Test not found shows `statusCode: 404`
- [ ] Test validation error shows `statusCode: 400`
- [ ] Test unauthorized shows `statusCode: 401`
- [ ] Test forbidden shows `statusCode: 403`
- [ ] Test duplicate NPA shows `statusCode: 302`
- [ ] Test soft-deleted record shows `statusCode: 404`
- [ ] Test pagination response includes statusCode
- [ ] Test create operation includes statusCode
- [ ] Test all error types include statusCode

## Notes

- ✅ Both `status` (enum) and `statusCode` (int) are included for backward compatibility
- ✅ `statusCode` is automatically populated from `status.value()`
- ✅ Works for all endpoints without code changes
- ✅ Works for both success (BaseResponse) and error (ApiError) responses
