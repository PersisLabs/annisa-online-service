#!/bin/bash

# ==============================================================================
# Curl Example: Create New Anggota (Member)
# ==============================================================================
# Endpoint: POST /api/v1/anggota
# Description: Create a new member with complete information
# ==============================================================================

# Replace this with your actual JWT token
JWT_TOKEN="YOUR_JWT_TOKEN_HERE"

# API Base URL
BASE_URL="http://localhost:8080"

# ==============================================================================
# Example 1: Complete Anggota Data
# ==============================================================================
echo "Creating new Anggota with complete data..."
curl -X POST "${BASE_URL}/api/v1/anggota" \
  -H "Authorization: Bearer ${JWT_TOKEN}" \
  -H "Content-Type: application/json" \
  -H "Accept: application/json" \
  -d '{
    "npa": "10012345",
    "nama": "Siti Nurhaliza",
    "tempat": "Jakarta",
    "tanggalLahir": "15-08-1995",
    "statusMerital": "Single",
    "pekerjaan": "Guru",
    "pw": {
      "kdPw": "01"
    },
    "pd": {
      "kdPd": "001"
    },
    "pc": {
      "kdPc": "0001"
    },
    "pj": "00001",
    "namaPj": "PJ Jakarta Pusat",
    "desa": {
      "id": "3175010001"
    },
    "provinsi": {
      "id": "31"
    },
    "kabupaten": {
      "id": "3175"
    },
    "kecamatan": {
      "id": "3175010"
    },
    "golDarah": "A",
    "email": "siti.nurhaliza@example.com",
    "noTelpon": "081234567890",
    "alamat": "Jl. Merdeka No. 123, Jakarta Pusat",
    "jenisKeanggotaan": "Biasa",
    "statusAktif": "Aktif",
    "idOtonom": 1,
    "jenjangPendidikan": {
      "id": 5
    },
    "masaAktifKta": "31-12-2025",
    "regDate": "09-10-2025 15:30:00",
    "levelTafiq": "Level 3"
  }' | python3 -m json.tool

echo -e "\n"

# ==============================================================================
# Example 2: Minimal Required Data
# ==============================================================================
echo "Creating new Anggota with minimal required data..."
curl -X POST "${BASE_URL}/api/v1/anggota" \
  -H "Authorization: Bearer ${JWT_TOKEN}" \
  -H "Content-Type: application/json" \
  -H "Accept: application/json" \
  -d '{
    "npa": "10012346",
    "nama": "Fatimah Azzahra",
    "email": "fatimah.azzahra@example.com",
    "pw": {
      "kdPw": "02"
    },
    "pd": {
      "kdPd": "002"
    },
    "pc": {
      "kdPc": "0002"
    },
    "provinsi": {
      "id": "32"
    },
    "kabupaten": {
      "id": "3201"
    },
    "kecamatan": {
      "id": "3201010"
    },
    "desa": {
      "id": "3201010001"
    },
    "jenjangPendidikan": {
      "id": 3
    },
    "jenisKeanggotaan": "Biasa",
    "statusAktif": "Aktif"
  }' | python3 -m json.tool

echo -e "\n"

# ==============================================================================
# Example 3: Married Member (Menikah)
# ==============================================================================
echo "Creating married member..."
curl -X POST "${BASE_URL}/api/v1/anggota" \
  -H "Authorization: Bearer ${JWT_TOKEN}" \
  -H "Content-Type: application/json" \
  -H "Accept: application/json" \
  -d '{
    "npa": "10012347",
    "nama": "Khadijah Binti Ahmad",
    "tempat": "Bandung",
    "tanggalLahir": "20-05-1990",
    "statusMerital": "Menikah",
    "pekerjaan": "Dokter",
    "pw": {
      "kdPw": "02"
    },
    "pd": {
      "kdPd": "002"
    },
    "pc": {
      "kdPc": "0002"
    },
    "pj": "00002",
    "namaPj": "PJ Bandung Utara",
    "desa": {
      "id": "3273010001"
    },
    "provinsi": {
      "id": "32"
    },
    "kabupaten": {
      "id": "3273"
    },
    "kecamatan": {
      "id": "3273010"
    },
    "golDarah": "B",
    "email": "khadijah.ahmad@example.com",
    "noTelpon": "081298765432",
    "alamat": "Jl. Sudirman No. 456, Bandung",
    "jenisKeanggotaan": "Tersiar",
    "statusAktif": "Aktif",
    "idOtonom": 2,
    "jenjangPendidikan": {
      "id": 7
    },
    "masaAktifKta": "31-12-2026",
    "regDate": "09-10-2025 16:00:00"
  }' | python3 -m json.tool

echo -e "\n"

# ==============================================================================
# Example 4: Using jq for better formatting (if jq is installed)
# ==============================================================================
echo "Creating new Anggota (formatted with jq)..."
curl -s -X POST "${BASE_URL}/api/v1/anggota" \
  -H "Authorization: Bearer ${JWT_TOKEN}" \
  -H "Content-Type: application/json" \
  -H "Accept: application/json" \
  -d '{
    "npa": "10012348",
    "nama": "Aisyah Rahmawati",
    "tempat": "Surabaya",
    "tanggalLahir": "10-03-1998",
    "statusMerital": "Single",
    "pekerjaan": "Pegawai Swasta",
    "pw": {
      "kdPw": "03"
    },
    "pd": {
      "kdPd": "003"
    },
    "pc": {
      "kdPc": "0003"
    },
    "pj": "00003",
    "namaPj": "PJ Surabaya Timur",
    "desa": {
      "id": "3578010001"
    },
    "provinsi": {
      "id": "35"
    },
    "kabupaten": {
      "id": "3578"
    },
    "kecamatan": {
      "id": "3578010"
    },
    "golDarah": "O",
    "email": "aisyah.rahmawati@example.com",
    "noTelpon": "081355556666",
    "alamat": "Jl. Raya Darmo No. 789, Surabaya",
    "jenisKeanggotaan": "Biasa",
    "statusAktif": "Aktif",
    "idOtonom": 3,
    "jenjangPendidikan": {
      "id": 6
    },
    "masaAktifKta": "31-12-2025",
    "regDate": "09-10-2025 17:00:00"
  }' | jq '.'

echo -e "\n✅ Examples completed!"
