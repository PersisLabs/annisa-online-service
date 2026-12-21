# Curl Examples for Annisa Service API

This directory contains curl examples for testing the Annisa Service REST API.

## Prerequisites

1. **Running Application**: Ensure the Annisa Service is running on `http://localhost:8080`
2. **JWT Token**: You need a valid JWT authentication token
3. **Tools**: Install `curl`, `python3`, or `jq` for formatted JSON output

## Getting Started

### 1. Obtain JWT Token

First, you need to authenticate and get a JWT token. Replace the credentials with valid ones:

```bash
# Login to get JWT token
curl -X POST http://localhost:8080/oauth2/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "grant_type=password&username=YOUR_USERNAME&password=YOUR_PASSWORD&client_id=annisa-client"
```

### 2. Update the Script

Edit `add-anggota.sh` and replace `YOUR_JWT_TOKEN_HERE` with your actual token:

```bash
JWT_TOKEN="eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...."
```

### 3. Make the Script Executable

```bash
chmod +x add-anggota.sh
```

### 4. Run the Examples

```bash
./add-anggota.sh
```

## Quick Examples

### Example 1: Create New Anggota (Complete Data)

```bash
curl -X POST http://localhost:8080/api/v1/anggota \
  -H "Authorization: Bearer YOUR_JWT_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "npa": "10012345",
    "nama": "Siti Nurhaliza",
    "tempat": "Jakarta",
    "tanggalLahir": "15-08-1995",
    "statusMerital": "Single",
    "pekerjaan": "Guru",
    "pw": { "kdPw": "01" },
    "pd": { "kdPd": "001" },
    "pc": { "kdPc": "0001" },
    "pj": "00001",
    "namaPj": "PJ Jakarta Pusat",
    "desa": { "id": "3175010001" },
    "provinsi": { "id": "31" },
    "kabupaten": { "id": "3175" },
    "kecamatan": { "id": "3175010" },
    "golDarah": "A",
    "email": "siti.nurhaliza@example.com",
    "noTelpon": "081234567890",
    "alamat": "Jl. Merdeka No. 123, Jakarta Pusat",
    "jenisKeanggotaan": "Biasa",
    "statusAktif": "Aktif",
    "idOtonom": 1,
    "jenjangPendidikan": { "id": 5 },
    "masaAktifKta": "31-12-2025",
    "regDate": "09-10-2025 15:30:00"
  }'
```

### Example 2: Minimal Required Data

```bash
curl -X POST http://localhost:8080/api/v1/anggota \
  -H "Authorization: Bearer YOUR_JWT_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "npa": "10012346",
    "nama": "Fatimah Azzahra",
    "email": "fatimah.azzahra@example.com",
    "pw": { "kdPw": "02" },
    "pd": { "kdPd": "002" },
    "pc": { "kdPc": "0002" },
    "provinsi": { "id": "32" },
    "kabupaten": { "id": "3201" },
    "kecamatan": { "id": "3201010" },
    "desa": { "id": "3201010001" },
    "jenjangPendidikan": { "id": 3 },
    "jenisKeanggotaan": "Biasa",
    "statusAktif": "Aktif"
  }'
```

### Example 3: Get All Anggota (with pagination)

```bash
curl -X GET "http://localhost:8080/api/v1/anggota?page=0&size=20&sort=nama,asc" \
  -H "Authorization: Bearer YOUR_JWT_TOKEN"
```

### Example 4: Get Anggota by NPA

```bash
curl -X GET http://localhost:8080/api/v1/anggota/npa/10012345 \
  -H "Authorization: Bearer YOUR_JWT_TOKEN"
```

### Example 5: Update Anggota

```bash
curl -X PUT http://localhost:8080/api/v1/anggota/ANGGOTA_ID \
  -H "Authorization: Bearer YOUR_JWT_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "npa": "10012345",
    "nama": "Siti Nurhaliza (Updated)",
    "email": "siti.updated@example.com",
    "noTelpon": "081234567899",
    "pw": { "kdPw": "01" },
    "pd": { "kdPd": "001" },
    "pc": { "kdPc": "0001" },
    "provinsi": { "id": "31" },
    "kabupaten": { "id": "3175" },
    "kecamatan": { "id": "3175010" },
    "desa": { "id": "3175010001" },
    "jenjangPendidikan": { "id": 5 }
  }'
```

### Example 6: Check Anggota Existence

```bash
curl -X POST http://localhost:8080/api/v1/anggota/check \
  -H "Authorization: Bearer YOUR_JWT_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "npa": "10012345"
  }'
```

### Example 7: Upload Anggota Photo

```bash
curl -X POST http://localhost:8080/api/v1/anggota/photo/10012345 \
  -H "Authorization: Bearer YOUR_JWT_TOKEN" \
  -F "file=@/path/to/photo.jpg"
```

### Example 8: Get Total Count

```bash
curl -X GET http://localhost:8080/api/v1/anggota/count \
  -H "Authorization: Bearer YOUR_JWT_TOKEN"
```

## Field Descriptions

### Required Fields

- `npa`: Nomor Pokok Anggota (unique member ID)
- `email`: Valid email address
- `pw`: Wilayah (Province-level organization)
- `pd`: Daerah (District-level organization)
- `pc`: Cabang (Branch-level organization)
- `provinsi`: Province ID
- `kabupaten`: Regency/City ID
- `kecamatan`: Sub-district ID
- `desa`: Village ID
- `jenjangPendidikan`: Education level
- `jenisKeanggotaan`: Membership type
- `statusAktif`: Active status

### Optional Fields

- `nama`: Full name
- `tempat`: Birth place
- `tanggalLahir`: Birth date (format: dd-MM-yyyy)
- `statusMerital`: Marital status (Single, Menikah, Duda)
- `pekerjaan`: Occupation
- `pj`: Jamiyyah code
- `namaPj`: Jamiyyah name
- `golDarah`: Blood type (A, B, AB, O)
- `noTelpon`: Phone number
- `alamat`: Address
- `idOtonom`: Autonomous region ID
- `masaAktifKta`: Membership card validity date
- `regDate`: Registration date (format: dd-MM-yyyy HH:mm:ss)
- `levelTafiq`: Tafiq level

### Enum Values

**Status Merital:**

- `Single`
- `Menikah`
- `Duda`

**Jenis Keanggotaan:**

- `Biasa`
- `Tersiar`
- `Kehormatan`

**Status Aktif:**

- `Aktif`
- `Meninggal`
- `Non Aktif`
- `Belum Heregistrasi`
- `Anggota Baru`

**Gol Darah:**

- `A`
- `B`
- `AB`
- `O`

## Response Format

### Success Response (201 Created)

```json
{
  "statusCode": 201,
  "timeStamp": 1234567890,
  "message": "SUCCESS",
  "data": {
    "id": "abc123",
    "npa": "10012345",
    "nama": "Siti Nurhaliza",
    "email": "siti.nurhaliza@example.com",
    "createdAt": "09-10-2025 15:30:00",
    "createdBy": "admin",
    "updatedAt": "09-10-2025 15:30:00",
    "updatedBy": "admin",
    ...
  }
}
```

### Error Response (400 Bad Request)

```json
{
  "statusCode": 400,
  "timeStamp": 1234567890,
  "message": "Validation failed",
  "errors": [
    {
      "field": "email",
      "message": "Email is mandatory"
    }
  ]
}
```

### Error Response (302 Found - NPA Already Exists)

```json
{
  "statusCode": 302,
  "message": "NPA_ALREADY_EXIST",
  "data": null
}
```

## Troubleshooting

### Issue: 401 Unauthorized

**Solution**: Check if your JWT token is valid and not expired

### Issue: 400 Bad Request

**Solution**: Verify all required fields are present and valid

### Issue: 302 Found (NPA Already Exists)

**Solution**: Use a different NPA or update the existing record

### Issue: 404 Not Found (Reference Data)

**Solution**: Ensure referenced data (provinsi, kabupaten, etc.) exists in the database

## Swagger UI

For interactive API testing, visit:

```
http://localhost:8080/swagger-ui
```

## Additional Resources

- API Documentation: http://localhost:8080/swagger-ui
- Actuator Health: http://localhost:8080/actuator/health
- H2 Console (dev): http://localhost:8080/h2-console

## Tips

1. **Use jq for formatting**: Install `jq` for better JSON formatting
   ```bash
   brew install jq  # macOS
   sudo apt install jq  # Ubuntu/Debian
   ```

2. **Save response to file**:
   ```bash
   curl ... > response.json
   ```

3. **Verbose mode** for debugging:
   ```bash
   curl -v ...
   ```

4. **Pretty print with python**:
   ```bash
   curl ... | python3 -m json.tool
   ```
