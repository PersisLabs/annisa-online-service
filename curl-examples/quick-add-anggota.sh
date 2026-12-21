#!/bin/bash

# ==============================================================================
# Quick Curl Example: Create New Anggota
# ==============================================================================
# Just replace YOUR_JWT_TOKEN with your actual token and run this script!
# ==============================================================================

# Set your JWT token here
JWT_TOKEN="YOUR_JWT_TOKEN"

# Or read from environment variable
# JWT_TOKEN="${ANNISA_JWT_TOKEN}"

# Quick create anggota
curl -X POST http://localhost:8080/api/v1/anggota \
  -H "Authorization: Bearer ${JWT_TOKEN}" \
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
  }' | python3 -m json.tool
