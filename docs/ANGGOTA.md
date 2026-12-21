# Anggota API Documentation

This document provides comprehensive curl examples for all Anggota (Member) Management API endpoints.

## Table of Contents

- [Authentication](#authentication)
- [Create Anggota](#1-create-anggota)
- [Get All Anggota](#2-get-all-anggota-with-pagination-and-filtering)
- [Get Anggota by NPA](#3-get-anggota-by-npa)
- [Update Anggota](#4-update-anggota)
- [Update Current User Profile](#5-update-current-user-profile)
- [Check Anggota Existence](#6-check-anggota-existence)
- [Send Email to Anggota](#7-send-email-to-anggota)
- [Upload Photo](#8-upload-anggota-photo)
- [Get Photo Details](#9-get-photo-details)
- [Download Photo](#10-download-photo)
- [Get Anggota Count](#11-get-anggota-count)

---

## Authentication

All endpoints (except `/api/v1/auth/login`) require Bearer Authentication. First, obtain an access token:

```bash
# Login to get access token
curl -X POST "http://localhost:8080/api/v1/auth/login" \
  -H "Content-Type: application/json" \
  -d '{
    "npa": "admin",
    "password": "Password123"
  }'
```

**Response:**

```json
{
  "status": "OK",
  "message": "Login successful",
  "data": {
    "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
    "tokenType": "Bearer",
    "expiresIn": 3600,
    "npa": "admin",
    "nama": "Super Administrator",
    "email": "admin@annisa.or.id",
    "roles": [
      "dashboard_read"
    ],
    "loginAt": "18-10-2025 08:03:07"
  }
}
```

Save the `accessToken` value and use it in subsequent requests.

---

## 1. Create Anggota

Create a new member with all required information.

### Endpoint

`POST /api/v1/anggota`

### Headers

- `Authorization: Bearer {accessToken}`
- `Content-Type: application/json`

### Request Body

```bash
curl -X POST "http://localhost:8080/api/v1/anggota" \
  -H "Authorization: Bearer eyJhbGciOiJIUzI1NiJ9..." \
  -H "Content-Type: application/json" \
  -d '{
    "npa": "01.0001",
    "nama": "Siti Fatimah Rahman",
    "tempat": "Jakarta",
    "tanggalLahir": "15-05-1995",
    "statusMerital": "SINGLE",
    "pekerjaan": "Guru",
    "pw": {
      "kdPw": "PW001",
      "namaWilayah": "Pimpinan Wilayah Jawa Barat"
    },
    "pd": {
      "kdPd": "PD001",
      "namaPd": "Pimpinan Daerah Bandung"
    },
    "pc": {
      "kdPc": "PC001",
      "namaPc": "Pimpinan Cabang Bandung Pusat"
    },
    "pj": "PJ001",
    "namaPj": "Jamiyyah Bandung Pusat",
    "provinsi": {
      "id": "32",
      "namaProvinsi": "Jawa Barat"
    },
    "kabupaten": {
      "id": "3273",
      "namaKabupaten": "Kota Bandung"
    },
    "kecamatan": {
      "id": "3273010",
      "namaKecamatan": "Bojongloa Kaler"
    },
    "desa": {
      "id": "3273010001",
      "namaDesa": "Babakan Asih"
    },
    "golDarah": "A",
    "email": "siti.fatimah@example.com",
    "noTelpon": "081234567890",
    "alamat": "Jl. Dago No. 123, Bandung",
    "jenisKeanggotaan": "BIASA",
    "statusAktif": "ACTIVE",
    "idOtonom": 1,
    "jenjangPendidikan": {
      "id": 5,
      "pendidikan": "S1"
    },
    "masaAktifKta": "31-12-2026",
    "levelTafiq": "Intermediate"
  }'
```

### Response

```json
{
  "status": "CREATED",
  "took": 150,
  "message": "Anggota created successfully",
  "data": {
    "idAnggota": "a1b2c3d4e5f6...",
    "npa": "01.0001",
    "nama": "Siti Fatimah Rahman",
    "email": "siti.fatimah@example.com",
    ...
  }
}
```

---

## 2. Get All Anggota (with Pagination and Filtering)

Retrieve all members with pagination and optional filtering.

### Endpoint

`GET /api/v1/anggota`

### Query Parameters

- `page` (optional): Page number (default: 0)
- `size` (optional): Page size (default: 20)
- `sort` (optional): Sort field (default: "nama")
- `npa` (optional): Filter by NPA (exact match)
- `nama` (optional): Filter by name (partial match, case-insensitive)
- `statusMerital` (optional): Filter by marital status (SINGLE, MENIKAH, JANDA, DUDA)
- `golDarah` (optional): Filter by blood type (A, B, AB, O)
- `email` (optional): Filter by email (partial match)
- `noTelpon` (optional): Filter by phone number (partial match)
- `statusAktif` (optional): Filter by active status (ACTIVE, NON_ACTIVE, etc.)
- `levelPkp` (optional): Filter by PKP level

### Examples

#### Get all anggota (first page, 20 items)

```bash
curl -X GET "http://localhost:8080/api/v1/anggota?page=0&size=20" \
  -H "Authorization: Bearer eyJhbGciOiJIUzI1NiJ9..."
```

#### Filter by name

```bash
curl -X GET "http://localhost:8080/api/v1/anggota?nama=Siti&page=0&size=10" \
  -H "Authorization: Bearer eyJhbGciOiJIUzI1NiJ9..."
```

#### Filter by status aktif

```bash
curl -X GET "http://localhost:8080/api/v1/anggota?statusAktif=ACTIVE&page=0&size=20" \
  -H "Authorization: Bearer eyJhbGciOiJIUzI1NiJ9..."
```

#### Filter by blood type and marital status

```bash
curl -X GET "http://localhost:8080/api/v1/anggota?golDarah=A&statusMerital=SINGLE&page=0&size=20" \
  -H "Authorization: Bearer eyJhbGciOiJIUzI1NiJ9..."
```

#### Sort by name ascending

```bash
curl -X GET "http://localhost:8080/api/v1/anggota?page=0&size=20&sort=nama,asc" \
  -H "Authorization: Bearer eyJhbGciOiJIUzI1NiJ9..."
```

### Response

```json
{
  "status": "OK",
  "took": 45,
  "message": "Success",
  "data": {
    "content": [
      {
        "idAnggota": "a1b2c3d4...",
        "npa": "01.0001",
        "nama": "Siti Fatimah Rahman",
        "email": "siti.fatimah@example.com",
        "statusAktif": "ACTIVE",
        ...
      }
    ],
    "pageable": {
      "pageNumber": 0,
      "pageSize": 20,
      "sort": {
        "sorted": true,
        "unsorted": false,
        "empty": false
      }
    },
    "totalElements": 150,
    "totalPages": 8,
    "last": false,
    "first": true,
    "numberOfElements": 20,
    "size": 20,
    "number": 0,
    "empty": false
  }
}
```

---

## 3. Get Anggota by NPA

Retrieve member details by their NPA (Nomor Pokok Anggota).

### Endpoint

`GET /api/v1/anggota/npa/{npa}`

### Example

```bash
curl -X GET "http://localhost:8080/api/v1/anggota/npa/01.0001" \
  -H "Authorization: Bearer eyJhbGciOiJIUzI1NiJ9..."
```

### Response

```json
{
  "status": "OK",
  "took": 32,
  "message": "Success",
  "data": {
    "idAnggota": "a1b2c3d4e5f6...",
    "npa": "01.0001",
    "nama": "Siti Fatimah Rahman",
    "tempat": "Jakarta",
    "tanggalLahir": "1995-05-15",
    "statusMerital": "SINGLE",
    "pekerjaan": "Guru",
    "pw": "PW001",
    "pd": "PD001",
    "pc": "PC001",
    "pj": "PJ001",
    "namaPj": "Jamiyyah Bandung Pusat",
    "golDarah": "A",
    "email": "siti.fatimah@example.com",
    "noTelpon": "081234567890",
    "alamat": "Jl. Dago No. 123, Bandung",
    "jenisKeanggotaan": "BIASA",
    "statusAktif": "ACTIVE",
    "foto": "default.png",
    "masaAktifKta": "2026-12-31",
    "levelTafiq": "Intermediate"
  }
}
```

---

## 4. Update Anggota

Update existing member information by their ID.

### Endpoint

`PUT /api/v1/anggota/{idAnggota}`

### Example

```bash
curl -X PUT "http://localhost:8080/api/v1/anggota/a1b2c3d4e5f6..." \
  -H "Authorization: Bearer eyJhbGciOiJIUzI1NiJ9..." \
  -H "Content-Type: application/json" \
  -d '{
    "npa": "01.0001",
    "nama": "Siti Fatimah Rahman Updated",
    "tempat": "Jakarta",
    "tanggalLahir": "15-05-1995",
    "statusMerital": "MENIKAH",
    "pekerjaan": "Guru Senior",
    "email": "siti.fatimah.updated@example.com",
    "noTelpon": "081234567899",
    "alamat": "Jl. Dago No. 123, Bandung, Updated",
    "pw": {
      "kdPw": "PW001",
      "namaWilayah": "Pimpinan Wilayah Jawa Barat"
    },
    "pd": {
      "kdPd": "PD001",
      "namaPd": "Pimpinan Daerah Bandung"
    },
    "pc": {
      "kdPc": "PC001",
      "namaPc": "Pimpinan Cabang Bandung Pusat"
    },
    "pj": "PJ001",
    "namaPj": "Jamiyyah Bandung Pusat",
    "provinsi": {
      "id": "32",
      "namaProvinsi": "Jawa Barat"
    },
    "kabupaten": {
      "id": "3273",
      "namaKabupaten": "Kota Bandung"
    },
    "kecamatan": {
      "id": "3273010",
      "namaKecamatan": "Bojongloa Kaler"
    },
    "golDarah": "A",
    "jenisKeanggotaan": "BIASA",
    "statusAktif": "ACTIVE",
    "idOtonom": 1,
    "jenjangPendidikan": {
      "id": 6,
      "pendidikan": "S2"
    },
    "masaAktifKta": "31-12-2027"
  }'
```

### Response

```json
{
  "status": "OK",
  "took": 87,
  "message": "Anggota updated successfully",
  "data": {
    "idAnggota": "a1b2c3d4e5f6...",
    "npa": "01.0001",
    "nama": "Siti Fatimah Rahman Updated",
    "statusMerital": "MENIKAH",
    "pekerjaan": "Guru Senior",
    ...
  }
}
```

---

## 5. Update Current User Profile

Update the current authenticated user's member profile.

### Endpoint

`PUT /api/v1/anggota/current/{npa}`

### Example

```bash
curl -X PUT "http://localhost:8080/api/v1/anggota/current/admin" \
  -H "Authorization: Bearer eyJhbGciOiJIUzI1NiJ9..." \
  -H "Content-Type: application/json" \
  -d '{
    "npa": "admin",
    "nama": "Super Administrator Updated",
    "email": "admin.updated@annisa.or.id",
    "noTelpon": "081234567800",
    "alamat": "Jl. Pemudi PERSIS No. 1, Jakarta Pusat - Updated",
    "tempat": "Jakarta",
    "tanggalLahir": "01-01-1990",
    "statusMerital": "SINGLE",
    "pekerjaan": "Administrator",
    "pw": {
      "kdPw": "PW001",
      "namaWilayah": "Pimpinan Wilayah Jakarta"
    },
    "pd": {
      "kdPd": "PD001",
      "namaPd": "Pimpinan Daerah Jakarta Pusat"
    },
    "pc": {
      "kdPc": "PC001",
      "namaPc": "Pimpinan Cabang Jakarta Pusat"
    },
    "pj": "PJ001",
    "namaPj": "Jamiyyah Pusat",
    "provinsi": {
      "id": "31",
      "namaProvinsi": "DKI Jakarta"
    },
    "kabupaten": {
      "id": "3171",
      "namaKabupaten": "Jakarta Pusat"
    },
    "kecamatan": {
      "id": "3171010",
      "namaKecamatan": "Gambir"
    },
    "golDarah": "A",
    "jenisKeanggotaan": "BIASA",
    "statusAktif": "ACTIVE",
    "idOtonom": 1,
    "jenjangPendidikan": {
      "id": 7,
      "pendidikan": "S3"
    },
    "masaAktifKta": "31-12-2026"
  }'
```

### Response

```json
{
  "status": "OK",
  "took": 95,
  "message": "Profile updated successfully",
  "data": {
    "idAnggota": "a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1",
    "npa": "admin",
    "nama": "Super Administrator Updated",
    "email": "admin.updated@annisa.or.id",
    ...
  }
}
```

---

## 6. Check Anggota Existence

Check if a member exists by their NPA.

### Endpoint

`POST /api/v1/anggota/check`

### Example

```bash
curl -X POST "http://localhost:8080/api/v1/anggota/check" \
  -H "Authorization: Bearer eyJhbGciOiJIUzI1NiJ9..." \
  -H "Content-Type: application/json" \
  -d '{
    "npa": "01.0001"
  }'
```

### Response (Found)

```json
{
  "status": "OK",
  "took": 12,
  "message": "Anggota found",
  "data": {
    "npa": "01.0001",
    "exists": true,
    "nama": "Siti Fatimah Rahman",
    "email": "siti.fatimah@example.com"
  }
}
```

### Response (Not Found)

```json
{
  "status": "NOT_FOUND",
  "took": 8,
  "message": "Anggota not found",
  "data": {
    "npa": "01.9999",
    "exists": false
  }
}
```

---

## 7. Send Email to Anggota

Send welcome or notification email to a member.

### Endpoint

`POST /api/v1/anggota/send-email`

### Example

```bash
curl -X POST "http://localhost:8080/api/v1/anggota/send-email" \
  -H "Authorization: Bearer eyJhbGciOiJIUzI1NiJ9..." \
  -H "Content-Type: application/json" \
  -d '{
    "npa": "01.0001",
    "subject": "Welcome to Pemudi PERSIS",
    "message": "Assalamualaikum, Welcome to our organization!"
  }'
```

### Response

```json
{
  "status": "OK",
  "took": 234,
  "message": "Email sent successfully"
}
```

---

## 8. Upload Anggota Photo

Upload or update photo for a member by their NPA.

### Endpoint

`POST /api/v1/anggota/photo/{npa}`

### Example

```bash
curl -X POST "http://localhost:8080/api/v1/anggota/photo/01.0001" \
  -H "Authorization: Bearer eyJhbGciOiJIUzI1NiJ9..." \
  -F "file=@/path/to/photo.jpg"
```

### Response

```json
{
  "status": "OK",
  "took": 567,
  "message": "Photo uploaded successfully",
  "data": "https://s3.amazonaws.com/bucket-name/anggota-photos/01.0001_1634567890.jpg"
}
```

---

## 9. Get Photo Details

Get photo URL and details for a member by their NPA.

### Endpoint

`GET /api/v1/anggota/photo/{npa}`

### Example

```bash
curl -X GET "http://localhost:8080/api/v1/anggota/photo/01.0001" \
  -H "Authorization: Bearer eyJhbGciOiJIUzI1NiJ9..."
```

### Response

```json
{
  "status": "OK",
  "took": 45,
  "message": "Success",
  "data": {
    "npa": "01.0001",
    "photoUrl": "https://s3.amazonaws.com/bucket-name/anggota-photos/01.0001_1634567890.jpg",
    "fileName": "01.0001_1634567890.jpg",
    "uploadedAt": "2025-10-18T08:30:45"
  }
}
```

---

## 10. Download Photo

Download photo file for a member by their NPA.

### Endpoint

`GET /api/v1/anggota/photo/{npa}/download`

### Example

```bash
# Download and save to file
curl -X GET "http://localhost:8080/api/v1/anggota/photo/01.0001/download" \
  -H "Authorization: Bearer eyJhbGciOiJIUzI1NiJ9..." \
  -o profile_photo.jpg

# Or view in browser
curl -X GET "http://localhost:8080/api/v1/anggota/photo/01.0001/download" \
  -H "Authorization: Bearer eyJhbGciOiJIUzI1NiJ9..."
```

### Response

Binary image data with appropriate `Content-Type` header (e.g., `image/jpeg`, `image/png`)

---

## 11. Get Anggota Count

Get total count of anggota (members).

### Endpoint

`GET /api/v1/anggota/count`

### Example

```bash
curl -X GET "http://localhost:8080/api/v1/anggota/count" \
  -H "Authorization: Bearer eyJhbGciOiJIUzI1NiJ9..."
```

### Response

```json
{
  "status": "OK",
  "took": 15,
  "message": "Success",
  "data": {
    "total": 2450,
    "active": 2100,
    "nonActive": 350
  }
}
```

---

## Data Models

### AnggotaRequestDto Fields

| Field             | Type                | Required | Description                            | Example Values                                    |
|-------------------|---------------------|----------|----------------------------------------|---------------------------------------------------|
| npa               | String              | Yes      | Nomor Pokok Anggota (Member ID)        | "01.0001"                                         |
| nama              | String              | No       | Full name                              | "Siti Fatimah Rahman"                             |
| tempat            | String              | No       | Place of birth                         | "Jakarta"                                         |
| tanggalLahir      | LocalDate           | No       | Date of birth (dd-MM-yyyy)             | "15-05-1995"                                      |
| statusMerital     | String              | No       | Marital status                         | "SINGLE", "MENIKAH", "JANDA", "DUDA"              |
| pekerjaan         | String              | No       | Occupation                             | "Guru", "Dokter", "Wiraswasta"                    |
| pw                | WilayahDto          | No       | Pimpinan Wilayah (Regional Leadership) | `{"kdPw": "PW001", "namaWilayah": "..."}`         |
| pd                | DaerahRequest       | No       | Pimpinan Daerah (District Leadership)  | `{"kdPd": "PD001", "namaPd": "..."}`              |
| pc                | CabangRequest       | No       | Pimpinan Cabang (Branch Leadership)    | `{"kdPc": "PC001", "namaPc": "..."}`              |
| pj                | String              | No       | Pimpinan Jamiyyah code                 | "PJ001"                                           |
| namaPj            | String              | No       | Pimpinan Jamiyyah name                 | "Jamiyyah Bandung Pusat"                          |
| provinsi          | ProvinsiDto         | No       | Province                               | `{"id": "32", "namaProvinsi": "Jawa Barat"}`      |
| kabupaten         | KabupatenDto        | No       | City/Regency                           | `{"id": "3273", "namaKabupaten": "Kota Bandung"}` |
| kecamatan         | KecamatanDto        | No       | District                               | `{"id": "3273010", "namaKecamatan": "..."}`       |
| desa              | DesaDto             | No       | Village                                | `{"id": "3273010001", "namaDesa": "..."}`         |
| golDarah          | String              | No       | Blood type                             | "A", "B", "AB", "O"                               |
| email             | String              | Yes      | Email address                          | "example@domain.com"                              |
| noTelpon          | String              | No       | Phone number                           | "081234567890"                                    |
| alamat            | String              | No       | Address                                | "Jl. Dago No. 123, Bandung"                       |
| jenisKeanggotaan  | String              | No       | Membership type                        | "BIASA", "TERSIAR", "Kehormatan"                  |
| statusAktif       | String              | No       | Active status                          | "ACTIVE", "NON_ACTIVE", "MENINGGAL"               |
| foto              | String              | No       | Photo filename                         | "profile.jpg"                                     |
| idOtonom          | Integer             | No       | Autonomy ID                            | 1, 2, 3                                           |
| jenjangPendidikan | MasterPendidikanDto | No       | Education level                        | `{"id": 5, "pendidikan": "S1"}`                   |
| masaAktifKta      | LocalDate           | No       | KTA validity date (dd-MM-yyyy)         | "31-12-2026"                                      |
| levelTafiq        | String              | No       | Tafiq level                            | "Beginner", "Intermediate", "Advanced"            |

---

## Error Responses

### 400 Bad Request

```json
{
  "timestamp": "18-10-2025 08:30:45",
  "status": "BAD_REQUEST",
  "message": "Validation failed",
  "data": null,
  "errors": [
    "Email is mandatory",
    "NPA is mandatory"
  ]
}
```

### 401 Unauthorized

```json
{
  "timestamp": "18-10-2025 08:30:45",
  "status": "UNAUTHORIZED",
  "message": "Unauthorized Data",
  "data": null,
  "errors": [
    "Invalid or expired token"
  ]
}
```

### 404 Not Found

```json
{
  "timestamp": "18-10-2025 08:30:45",
  "status": "NOT_FOUND",
  "message": "Anggota not found",
  "data": null,
  "errors": [
    "Anggota with NPA 01.9999 not found"
  ]
}
```

### 302 Found (Duplicate)

```json
{
  "timestamp": "18-10-2025 08:30:45",
  "status": "FOUND",
  "message": "NPA already exists",
  "data": null,
  "errors": [
    "Anggota with NPA 01.0001 already exists"
  ]
}
```

---

## Notes

### General Guidelines

1. **Authentication**: All endpoints require Bearer token authentication except the login endpoint
2. **Date Format**: **IMPORTANT** - Always use `dd-MM-yyyy` format for dates (e.g., "15-05-1995", NOT "1995-05-15")
3. **DateTime Format**: Use `dd-MM-yyyy HH:mm:ss` format for timestamps
4. **Pagination**: Default page size is 20, maximum is usually 100 (check server config)
5. **Filtering**: Multiple filters can be combined in a single request
6. **Sorting**: Use format `field,direction` (e.g., `nama,asc` or `tanggalLahir,desc`)
7. **File Upload**: Maximum file size for photos is typically 5MB
8. **Supported Image Formats**: JPG, JPEG, PNG, GIF

### Field Validation Requirements

When creating or updating Anggota, ensure nested objects contain all required fields:

**Wilayah (pw)**:

- `kdPw`: String, required if pw object is provided
- `namaWilayah`: String, optional

**Daerah (pd)**:

- `kdPd`: String, required if pd object is provided
- `namaPd`: String, optional

**Cabang (pc)**:

- `kdPc`: String, required if pc object is provided
- `namaPc`: String, optional

**Location Fields** (provinsi, kabupaten, kecamatan, desa):

- `id`: String, required if the object is provided
- `nama*`: String (e.g., namaProvinsi, namaKabupaten), optional

**Jenjang Pendidikan**:

- `id`: Integer, required if jenjangPendidikan object is provided
- `pendidikan`: String, optional

### Common Validation Errors

**Incorrect date format**:

```
❌ "tanggalLahir": "1995-05-15"  // Wrong format
✅ "tanggalLahir": "15-05-1995"  // Correct format
```

**Missing required nested fields**:

```json
❌ "provinsi": {"namaProvinsi": "Jawa Barat"}  // Missing id
✅ "provinsi": {"id": "32", "namaProvinsi": "Jawa Barat"}  // Correct

❌ "pc": {"namaPc": "Bandung Pusat"}  // Missing kdPc
✅ "pc": {
"kdPc": "PC001", "namaPc": "Bandung Pusat"
}  // Correct
```

---

## Quick Reference

### Default User Credentials

```
Admin User:
- NPA: admin
- Password: Password123

Regular User:
- NPA: anggota
- Password: Password123
```

### Common Status Values

```
StatusMerital: SINGLE, MENIKAH, JANDA, DUDA
GolDarah: A, B, AB, O
StatusAktif: ACTIVE, NON_ACTIVE, MENINGGAL, TIDAK_HEREGISTRASI
JenisKeanggotaan: BIASA, TERSIAR, Kehormatan
```

---

*Last Updated: October 18, 2025*
*All field names and validation requirements verified against actual DTOs*
*Generated with Claude Code*
