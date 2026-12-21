#!/bin/bash

# Soft Delete Filtering Verification Script
# This script verifies that the List Anggota API only returns non-deleted records

set -e

# Configuration
BASE_URL="http://localhost:8080"
MYSQL_CONTAINER="mysql_annisa"
MYSQL_USER="root"
MYSQL_PASS="yu71"
MYSQL_DB="annisa"

# Colors for output
GREEN='\033[0;32m'
RED='\033[0;31m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

echo "========================================"
echo "Soft Delete Filtering Verification Test"
echo "========================================"
echo ""

# Step 1: Authenticate
echo "${YELLOW}Step 1: Authenticating...${NC}"
TOKEN=$(curl -s -X POST "${BASE_URL}/api/v1/auth/login" \
  -H "Content-Type: application/json" \
  -d '{"npa":"admin","password":"admin123"}' | \
  python3 -c "import sys, json; print(json.load(sys.stdin)['data']['accessToken'])")

if [ -z "$TOKEN" ]; then
  echo "${RED}❌ Failed to authenticate${NC}"
  exit 1
fi

echo "${GREEN}✓ Authentication successful${NC}"
echo ""

# Step 2: Check database counts
echo "${YELLOW}Step 2: Checking database record counts...${NC}"
DB_COUNTS=$(docker exec ${MYSQL_CONTAINER} mysql -u ${MYSQL_USER} -p${MYSQL_PASS} ${MYSQL_DB} -N -e "
SELECT
    COUNT(*) as total,
    SUM(CASE WHEN deleted_at IS NULL THEN 1 ELSE 0 END) as active,
    SUM(CASE WHEN deleted_at IS NOT NULL THEN 1 ELSE 0 END) as deleted
FROM t_anggota;
" 2>/dev/null)

TOTAL_DB=$(echo $DB_COUNTS | awk '{print $1}')
ACTIVE_DB=$(echo $DB_COUNTS | awk '{print $2}')
DELETED_DB=$(echo $DB_COUNTS | awk '{print $3}')

echo "Database records:"
echo "  Total: ${TOTAL_DB}"
echo "  Active (deleted_at IS NULL): ${ACTIVE_DB}"
echo "  Soft-deleted (deleted_at IS NOT NULL): ${DELETED_DB}"
echo ""

# Step 3: Get API count
echo "${YELLOW}Step 3: Checking API returned count...${NC}"
API_RESPONSE=$(curl -s -X GET "${BASE_URL}/api/v1/anggota?page=0&size=1" \
  -H "Authorization: Bearer $TOKEN")

API_COUNT=$(echo $API_RESPONSE | python3 -c "import sys, json; print(json.load(sys.stdin)['data']['totalElements'])")

echo "API total elements: ${API_COUNT}"
echo ""

# Step 4: Verify counts match
echo "${YELLOW}Step 4: Verifying API returns only active records...${NC}"
if [ "$API_COUNT" -eq "$ACTIVE_DB" ]; then
  echo "${GREEN}✓ PASS: API count (${API_COUNT}) matches active database count (${ACTIVE_DB})${NC}"
else
  echo "${RED}❌ FAIL: API count (${API_COUNT}) does not match active database count (${ACTIVE_DB})${NC}"
  exit 1
fi
echo ""

# Step 5: Soft delete a test record
echo "${YELLOW}Step 5: Creating and soft-deleting a test record...${NC}"

# Get first active anggota
FIRST_ANGGOTA=$(curl -s -X GET "${BASE_URL}/api/v1/anggota?page=0&size=1" \
  -H "Authorization: Bearer $TOKEN")

ANGGOTA_ID=$(echo $FIRST_ANGGOTA | python3 -c "import sys, json; print(json.load(sys.stdin)['data']['content'][0]['idAnggota'])")
ANGGOTA_NPA=$(echo $FIRST_ANGGOTA | python3 -c "import sys, json; print(json.load(sys.stdin)['data']['content'][0]['npa'])")
ANGGOTA_NAME=$(echo $FIRST_ANGGOTA | python3 -c "import sys, json; print(json.load(sys.stdin)['data']['content'][0]['nama'])")

echo "Selected anggota for testing:"
echo "  ID: ${ANGGOTA_ID}"
echo "  NPA: ${ANGGOTA_NPA}"
echo "  Name: ${ANGGOTA_NAME}"
echo ""

# Soft delete the anggota
echo "Soft deleting anggota..."
DELETE_RESPONSE=$(curl -s -X DELETE "${BASE_URL}/api/v1/anggota/${ANGGOTA_ID}" \
  -H "Authorization: Bearer $TOKEN")

echo "${GREEN}✓ Soft delete successful${NC}"
echo ""

# Step 6: Verify API count decreased
echo "${YELLOW}Step 6: Verifying API count decreased...${NC}"
NEW_API_RESPONSE=$(curl -s -X GET "${BASE_URL}/api/v1/anggota?page=0&size=1" \
  -H "Authorization: Bearer $TOKEN")

NEW_API_COUNT=$(echo $NEW_API_RESPONSE | python3 -c "import sys, json; print(json.load(sys.stdin)['data']['totalElements'])")

EXPECTED_COUNT=$((API_COUNT - 1))

echo "Previous API count: ${API_COUNT}"
echo "Current API count: ${NEW_API_COUNT}"
echo "Expected count: ${EXPECTED_COUNT}"

if [ "$NEW_API_COUNT" -eq "$EXPECTED_COUNT" ]; then
  echo "${GREEN}✓ PASS: API count decreased by 1 after soft delete${NC}"
else
  echo "${RED}❌ FAIL: API count did not decrease correctly${NC}"
  exit 1
fi
echo ""

# Step 7: Verify deleted record not in list
echo "${YELLOW}Step 7: Verifying deleted record is not in API results...${NC}"
SEARCH_RESPONSE=$(curl -s -X GET "${BASE_URL}/api/v1/anggota?npa=${ANGGOTA_NPA}" \
  -H "Authorization: Bearer $TOKEN")

SEARCH_COUNT=$(echo $SEARCH_RESPONSE | python3 -c "import sys, json; print(json.load(sys.stdin)['data']['totalElements'])")

if [ "$SEARCH_COUNT" -eq "0" ]; then
  echo "${GREEN}✓ PASS: Soft-deleted record not found in API results${NC}"
else
  echo "${RED}❌ FAIL: Soft-deleted record still appears in API results${NC}"
  exit 1
fi
echo ""

# Step 8: Verify record exists in database with deleted_at set
echo "${YELLOW}Step 8: Verifying record is soft-deleted in database...${NC}"
DB_CHECK=$(docker exec ${MYSQL_CONTAINER} mysql -u ${MYSQL_USER} -p${MYSQL_PASS} ${MYSQL_DB} -N -e "
SELECT deleted, deleted_at IS NOT NULL, deleted_by IS NOT NULL
FROM t_anggota
WHERE id_anggota = '${ANGGOTA_ID}';
" 2>/dev/null)

DELETED_FLAG=$(echo $DB_CHECK | awk '{print $1}')
HAS_DELETED_AT=$(echo $DB_CHECK | awk '{print $2}')
HAS_DELETED_BY=$(echo $DB_CHECK | awk '{print $3}')

echo "Database soft delete flags:"
echo "  deleted = ${DELETED_FLAG} (should be 1)"
echo "  deleted_at IS NOT NULL = ${HAS_DELETED_AT} (should be 1)"
echo "  deleted_by IS NOT NULL = ${HAS_DELETED_BY} (should be 1)"

if [ "$DELETED_FLAG" -eq "1" ] && [ "$HAS_DELETED_AT" -eq "1" ] && [ "$HAS_DELETED_BY" -eq "1" ]; then
  echo "${GREEN}✓ PASS: Record properly soft-deleted in database${NC}"
else
  echo "${RED}❌ FAIL: Record not properly soft-deleted in database${NC}"
  exit 1
fi
echo ""

# Step 9: Restore the record
echo "${YELLOW}Step 9: Restoring the soft-deleted record...${NC}"
RESTORE_RESPONSE=$(curl -s -X POST "${BASE_URL}/api/v1/anggota/${ANGGOTA_ID}/restore" \
  -H "Authorization: Bearer $TOKEN")

echo "${GREEN}✓ Restore successful${NC}"
echo ""

# Step 10: Verify API count increased back
echo "${YELLOW}Step 10: Verifying record reappears in API results...${NC}"
FINAL_API_RESPONSE=$(curl -s -X GET "${BASE_URL}/api/v1/anggota?page=0&size=1" \
  -H "Authorization: Bearer $TOKEN")

FINAL_API_COUNT=$(echo $FINAL_API_RESPONSE | python3 -c "import sys, json; print(json.load(sys.stdin)['data']['totalElements'])")

echo "API count after restore: ${FINAL_API_COUNT}"
echo "Original count: ${API_COUNT}"

if [ "$FINAL_API_COUNT" -eq "$API_COUNT" ]; then
  echo "${GREEN}✓ PASS: API count restored to original after restore${NC}"
else
  echo "${RED}❌ FAIL: API count did not restore to original${NC}"
  exit 1
fi
echo ""

# Step 11: Verify record exists in database without deleted_at
echo "${YELLOW}Step 11: Verifying record is restored in database...${NC}"
DB_CHECK_RESTORED=$(docker exec ${MYSQL_CONTAINER} mysql -u ${MYSQL_USER} -p${MYSQL_PASS} ${MYSQL_DB} -N -e "
SELECT deleted, deleted_at IS NULL, deleted_by IS NULL
FROM t_anggota
WHERE id_anggota = '${ANGGOTA_ID}';
" 2>/dev/null)

DELETED_FLAG_RESTORED=$(echo $DB_CHECK_RESTORED | awk '{print $1}')
DELETED_AT_NULL=$(echo $DB_CHECK_RESTORED | awk '{print $2}')
DELETED_BY_NULL=$(echo $DB_CHECK_RESTORED | awk '{print $3}')

echo "Database after restore:"
echo "  deleted = ${DELETED_FLAG_RESTORED} (should be 0)"
echo "  deleted_at IS NULL = ${DELETED_AT_NULL} (should be 1)"
echo "  deleted_by IS NULL = ${DELETED_BY_NULL} (should be 1)"

if [ "$DELETED_FLAG_RESTORED" -eq "0" ] && [ "$DELETED_AT_NULL" -eq "1" ] && [ "$DELETED_BY_NULL" -eq "1" ]; then
  echo "${GREEN}✓ PASS: Record properly restored in database${NC}"
else
  echo "${RED}❌ FAIL: Record not properly restored in database${NC}"
  exit 1
fi
echo ""

# Final Summary
echo "========================================="
echo "${GREEN}✓ ALL TESTS PASSED${NC}"
echo "========================================="
echo ""
echo "Summary:"
echo "  ✓ API only returns records where deleted_at IS NULL"
echo "  ✓ Soft-deleted records are excluded from API results"
echo "  ✓ Soft delete properly sets deleted, deleted_at, and deleted_by"
echo "  ✓ Restored records reappear in API results"
echo "  ✓ Database counts match API counts for active records"
echo ""
echo "${GREEN}Soft delete filtering is working correctly!${NC}"
