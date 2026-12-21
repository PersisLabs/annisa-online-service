# One-Liner Curl Commands

Quick copy-paste curl commands for testing the Add Anggota API.

## 🚀 Quick Start: Add New Anggota

### Option 1: Complete Data (Copy & Paste)

Replace `YOUR_JWT_TOKEN` with your actual token:

```bash
curl -X POST http://localhost:8080/api/v1/anggota -H "Authorization: Bearer YOUR_JWT_TOKEN" -H "Content-Type: application/json" -d '{"npa":"10012345","nama":"Siti Nurhaliza","tempat":"Jakarta","tanggalLahir":"15-08-1995","statusMerital":"Single","pekerjaan":"Guru","pw":{"kdPw":"01"},"pd":{"kdPd":"001"},"pc":{"kdPc":"0001"},"pj":"00001","namaPj":"PJ Jakarta Pusat","desa":{"id":"3175010001"},"provinsi":{"id":"31"},"kabupaten":{"id":"3175"},"kecamatan":{"id":"3175010"},"golDarah":"A","email":"siti.nurhaliza@example.com","noTelpon":"081234567890","alamat":"Jl. Merdeka No. 123, Jakarta Pusat","jenisKeanggotaan":"Biasa","statusAktif":"Aktif","idOtonom":1,"jenjangPendidikan":{"id":5},"masaAktifKta":"31-12-2025","regDate":"09-10-2025 15:30:00"}'
```

### Option 2: With Pretty Print (Python)

```bash
curl -X POST http://localhost:8080/api/v1/anggota -H "Authorization: Bearer YOUR_JWT_TOKEN" -H "Content-Type: application/json" -d '{"npa":"10012345","nama":"Siti Nurhaliza","tempat":"Jakarta","tanggalLahir":"15-08-1995","statusMerital":"Single","pekerjaan":"Guru","pw":{"kdPw":"01"},"pd":{"kdPd":"001"},"pc":{"kdPc":"0001"},"pj":"00001","namaPj":"PJ Jakarta Pusat","desa":{"id":"3175010001"},"provinsi":{"id":"31"},"kabupaten":{"id":"3175"},"kecamatan":{"id":"3175010"},"golDarah":"A","email":"siti.nurhaliza@example.com","noTelpon":"081234567890","alamat":"Jl. Merdeka No. 123, Jakarta Pusat","jenisKeanggotaan":"Biasa","statusAktif":"Aktif","idOtonom":1,"jenjangPendidikan":{"id":5},"masaAktifKta":"31-12-2025","regDate":"09-10-2025 15:30:00"}' | python3 -m json.tool
```

### Option 3: Minimal Required Data

```bash
curl -X POST http://localhost:8080/api/v1/anggota -H "Authorization: Bearer YOUR_JWT_TOKEN" -H "Content-Type: application/json" -d '{"npa":"10012346","nama":"Fatimah Azzahra","email":"fatimah.azzahra@example.com","pw":{"kdPw":"02"},"pd":{"kdPd":"002"},"pc":{"kdPc":"0002"},"provinsi":{"id":"32"},"kabupaten":{"id":"3201"},"kecamatan":{"id":"3201010"},"desa":{"id":"3201010001"},"jenjangPendidikan":{"id":3},"jenisKeanggotaan":"Biasa","statusAktif":"Aktif"}' | python3 -m json.tool
```

## 📝 Other Useful Commands

### Get All Anggota

```bash
curl -X GET "http://localhost:8080/api/v1/anggota?page=0&size=20" -H "Authorization: Bearer YOUR_JWT_TOKEN"
```

### Get Anggota by NPA

```bash
curl -X GET http://localhost:8080/api/v1/anggota/npa/10012345 -H "Authorization: Bearer YOUR_JWT_TOKEN"
```

### Check if Anggota Exists

```bash
curl -X POST http://localhost:8080/api/v1/anggota/check -H "Authorization: Bearer YOUR_JWT_TOKEN" -H "Content-Type: application/json" -d '{"npa":"10012345"}'
```

### Count Total Anggota

```bash
curl -X GET http://localhost:8080/api/v1/anggota/count -H "Authorization: Bearer YOUR_JWT_TOKEN"
```

### Upload Photo

```bash
curl -X POST http://localhost:8080/api/v1/anggota/photo/10012345 -H "Authorization: Bearer YOUR_JWT_TOKEN" -F "file=@/path/to/photo.jpg"
```

## 💡 Pro Tips

### Save JWT token as environment variable:

```bash
export ANNISA_JWT_TOKEN="eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."

# Then use it in commands:
curl -X GET http://localhost:8080/api/v1/anggota/count -H "Authorization: Bearer $ANNISA_JWT_TOKEN"
```

### Use alias for shorter commands:

```bash
alias annisa-api='curl -H "Authorization: Bearer $ANNISA_JWT_TOKEN" -H "Content-Type: application/json"'

# Usage:
annisa-api -X GET http://localhost:8080/api/v1/anggota/count
```

### Create a function for easy testing:

```bash
add_anggota() {
  local npa=$1
  local nama=$2
  local email=$3

  curl -X POST http://localhost:8080/api/v1/anggota \
    -H "Authorization: Bearer $ANNISA_JWT_TOKEN" \
    -H "Content-Type: application/json" \
    -d "{\"npa\":\"$npa\",\"nama\":\"$nama\",\"email\":\"$email\",\"pw\":{\"kdPw\":\"01\"},\"pd\":{\"kdPd\":\"001\"},\"pc\":{\"kdPc\":\"0001\"},\"provinsi\":{\"id\":\"31\"},\"kabupaten\":{\"id\":\"3175\"},\"kecamatan\":{\"id\":\"3175010\"},\"desa\":{\"id\":\"3175010001\"},\"jenjangPendidikan\":{\"id\":5},\"jenisKeanggotaan\":\"Biasa\",\"statusAktif\":\"Aktif\"}" \
    | python3 -m json.tool
}

# Usage:
add_anggota "10012350" "Test User" "test@example.com"
```

## 🎯 Expected Response

### Success (HTTP 201):

```json
{
  "statusCode": 200,
  "timeStamp": 1234567890,
  "message": "SUCCESS",
  "data": {
    "id": "generated-uuid",
    "npa": "10012345",
    "nama": "Siti Nurhaliza",
    "email": "siti.nurhaliza@example.com",
    "createdAt": "09-10-2025 15:30:00",
    "createdBy": "system",
    "updatedAt": "09-10-2025 15:30:00",
    "updatedBy": "system",
    ...
  }
}
```

### Error - NPA Already Exists (HTTP 302):

```json
{
  "statusCode": 302,
  "message": "NPA_ALREADY_EXIST",
  "data": null
}
```

### Error - Validation Failed (HTTP 400):

```json
{
  "statusCode": 400,
  "message": "Validation failed",
  "errors": [...]
}
```

### Error - Unauthorized (HTTP 401):

```json
{
  "statusCode": 401,
  "message": "Unauthorized",
  "data": null
}
```
