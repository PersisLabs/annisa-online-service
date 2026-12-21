# Excel Export Testing Guide

## Quick Test Steps

### Prerequisites

1. ✅ Application is running on `http://localhost:8080`
2. ✅ MySQL database is accessible
3. ✅ You have a valid user account (e.g., admin/admin123)

### Step 1: Get Authentication Token

```bash
TOKEN=$(curl -s -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"npa":"admin","password":"admin123"}' | \
  jq -r '.data.accessToken')

echo "Token: $TOKEN"
```

**Expected**: Token string displayed

### Step 2: Test Basic Export (All Records)

```bash
curl -X GET "http://localhost:8080/api/v1/anggota/export/excel" \
  -H "Authorization: Bearer $TOKEN" \
  --output Data_Anggota_All.xlsx

# Check file size
ls -lh Data_Anggota_All.xlsx
```

**Expected**:

- ✅ File downloaded successfully
- ✅ File size > 0 bytes
- ✅ Filename format: `Data_Anggota_DDMMYY_HHMMSS.xlsx`

### Step 3: Open and Verify Excel File

```bash
# macOS
open Data_Anggota_All.xlsx

# Linux
xdg-open Data_Anggota_All.xlsx

# Windows
start Data_Anggota_All.xlsx
```

**Verify in Excel**:

- ✅ Sheet name is "Data Anggota"
- ✅ Header row has gray background and bold text
- ✅ 27 columns present (No, NPA, Nama Lengkap, ... Level PKP)
- ✅ Data rows populated correctly
- ✅ Dates formatted as dd-MM-yyyy (e.g., 15-05-1995)
- ✅ No "null" or "undefined" text in cells
- ✅ Columns are readable (auto-sized)

### Step 4: Test Filtered Export (Active Only)

```bash
curl -X GET "http://localhost:8080/api/v1/anggota/export/excel?statusAktif=ACTIVE" \
  -H "Authorization: Bearer $TOKEN" \
  --output Data_Anggota_Active.xlsx

ls -lh Data_Anggota_Active.xlsx
```

**Expected**:

- ✅ File downloaded
- ✅ Only ACTIVE members in the file
- ✅ File size smaller than all records export

### Step 5: Test Export with Multiple Filters

```bash
curl -X GET "http://localhost:8080/api/v1/anggota/export/excel?statusAktif=ACTIVE&levelPkp=3&sort=nama,asc" \
  -H "Authorization: Bearer $TOKEN" \
  --output Data_Anggota_Active_PKP3.xlsx

ls -lh Data_Anggota_Active_PKP3.xlsx
```

**Expected**:

- ✅ File downloaded
- ✅ Only ACTIVE members with PKP level 3
- ✅ Records sorted by name (ascending)

### Step 6: Test Export with Name Filter

```bash
curl -X GET "http://localhost:8080/api/v1/anggota/export/excel?nama=Nur" \
  -H "Authorization: Bearer $TOKEN" \
  --output Data_Anggota_Nur.xlsx

ls -lh Data_Anggota_Nur.xlsx
```

**Expected**:

- ✅ File downloaded
- ✅ Only members with "Nur" in their name

### Step 7: Test Empty Result Export

```bash
curl -X GET "http://localhost:8080/api/v1/anggota/export/excel?npa=99.NOTEXIST" \
  -H "Authorization: Bearer $TOKEN" \
  --output Data_Anggota_Empty.xlsx

ls -lh Data_Anggota_Empty.xlsx
```

**Expected**:

- ✅ File downloaded
- ✅ File contains headers only (no data rows)
- ✅ File size is small (< 10 KB)

### Step 8: Test File Naming Format

```bash
# Export twice within same minute
curl -X GET "http://localhost:8080/api/v1/anggota/export/excel?statusAktif=ACTIVE" \
  -H "Authorization: Bearer $TOKEN" \
  --output Test1.xlsx

sleep 2

curl -X GET "http://localhost:8080/api/v1/anggota/export/excel?statusAktif=ACTIVE" \
  -H "Authorization: Bearer $TOKEN" \
  --output Test2.xlsx

# Check that filenames would be different (check headers)
```

**Expected**:

- ✅ Both files downloaded
- ✅ Timestamps would differ if checked via Content-Disposition header

### Step 9: Test Large Export (Performance)

```bash
# Export all records and measure time
time curl -X GET "http://localhost:8080/api/v1/anggota/export/excel" \
  -H "Authorization: Bearer $TOKEN" \
  --output Data_Anggota_Performance.xlsx
```

**Expected**:

- ✅ For ~2,000 records: < 10 seconds
- ✅ For ~10,000 records: < 30 seconds
- ✅ File size appropriate for record count

## Checklist

### Excel File Quality

- [ ] All 27 columns present and correctly labeled
- [ ] Header row properly formatted (gray background, bold, centered)
- [ ] Row numbers sequential (1, 2, 3, ...)
- [ ] NPA values correct and not truncated
- [ ] Names display correctly (no encoding issues)
- [ ] Dates in dd-MM-yyyy format (Indonesian standard)
- [ ] Enum values displayed as text (e.g., "ACTIVE", "SINGLE", "A")
- [ ] Nested objects displayed correctly (PW, PD, PC names)
- [ ] No "null" text appears (empty cells instead)
- [ ] All columns readable without scrolling horizontally
- [ ] No #REF or #VALUE errors in Excel

### Functionality

- [ ] Export without filters works
- [ ] Export with single filter works
- [ ] Export with multiple filters works
- [ ] Export with sorting works
- [ ] Empty results handled gracefully
- [ ] Soft-deleted records NOT included
- [ ] File downloads with correct MIME type
- [ ] Filename format correct: Data_Anggota_DDMMYY_HHMMSS.xlsx

### Performance

- [ ] Export completes in reasonable time
- [ ] Server doesn't run out of memory
- [ ] Concurrent exports don't crash server
- [ ] File size appropriate for data volume

### Error Handling

- [ ] Invalid token returns 401
- [ ] Invalid filter values handled
- [ ] Server errors logged properly
- [ ] User-friendly error messages

## Common Issues and Solutions

### Issue 1: File is 0 bytes

**Cause**: Authentication failed or server error

**Solution**:

```bash
# Check token
echo $TOKEN

# Check server logs
tail -f logs/application.log
```

### Issue 2: Excel says "File is corrupted"

**Cause**: Downloaded as text instead of binary

**Solution**:

```bash
# Ensure you're using --output or -o flag
curl ... --output file.xlsx  # Correct
curl ... > file.xlsx          # May cause issues
```

### Issue 3: Non-ASCII characters garbled

**Cause**: Encoding issue

**Solution**: This should not happen with POI. If it does, check:

- Database charset is UTF-8
- Application charset is UTF-8
- Excel is set to correct locale

### Issue 4: Export takes too long

**Cause**: Too many records

**Solution**:

```bash
# Use filters to reduce record count
curl ... "?statusAktif=ACTIVE&levelPkp=3"

# Or export in batches
curl ... "?page=0&size=1000"
curl ... "?page=1&size=1000"
```

### Issue 5: Some columns show "null"

**Cause**: Bug in null handling

**Solution**: This should be fixed by the `safeString()` method. Report if still occurs.

## Server Logs to Check

```bash
# Check for successful exports
grep "Excel export completed" logs/application.log

# Check for errors
grep "ERROR" logs/application.log | grep -i excel

# Check export durations
grep "Excel export" logs/application.log
```

## Expected Log Output

```
2025-10-27 14:30:25 INFO  [http-nio-8080-exec-5] ExcelExportService: Starting Excel export for 2017 anggota records
2025-10-27 14:30:27 INFO  [http-nio-8080-exec-5] ExcelExportService: Successfully exported 2017 anggota records to Excel
2025-10-27 14:30:27 INFO  [http-nio-8080-exec-5] AnggotaController: Excel export completed - 2017 records exported to Data_Anggota_271025_143025.xlsx
```

## Performance Benchmarks

| Records | Expected Time | File Size |
|---------|---------------|-----------|
| 100     | < 1s          | ~50 KB    |
| 1,000   | < 3s          | ~400 KB   |
| 2,000   | < 5s          | ~800 KB   |
| 5,000   | < 12s         | ~2 MB     |
| 10,000  | < 25s         | ~4 MB     |

## Swagger UI Testing

1. Open Swagger UI: http://localhost:8080/swagger-ui.html
2. Navigate to "Anggota" section
3. Find "GET /api/v1/anggota/export/excel"
4. Click "Try it out"
5. Add filters (optional)
6. Click "Execute"
7. Click "Download file" button
8. Verify downloaded file

## Automated Testing Script

Save as `test-excel-export.sh`:

```bash
#!/bin/bash

echo "=== Excel Export Testing ==="

# Get token
TOKEN=$(curl -s -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"npa":"admin","password":"admin123"}' | \
  jq -r '.data.accessToken')

if [ -z "$TOKEN" ]; then
  echo "❌ Failed to get token"
  exit 1
fi
echo "✅ Token obtained"

# Test 1: Basic export
echo "Test 1: Basic export..."
curl -s -X GET "http://localhost:8080/api/v1/anggota/export/excel" \
  -H "Authorization: Bearer $TOKEN" \
  --output test1.xlsx

if [ -s test1.xlsx ]; then
  echo "✅ Test 1 passed"
else
  echo "❌ Test 1 failed"
fi

# Test 2: Filtered export
echo "Test 2: Filtered export..."
curl -s -X GET "http://localhost:8080/api/v1/anggota/export/excel?statusAktif=ACTIVE" \
  -H "Authorization: Bearer $TOKEN" \
  --output test2.xlsx

if [ -s test2.xlsx ]; then
  echo "✅ Test 2 passed"
else
  echo "❌ Test 2 failed"
fi

# Clean up
rm test*.xlsx

echo "=== Testing Complete ==="
```

Run:

```bash
chmod +x test-excel-export.sh
./test-excel-export.sh
```

## Summary

If all tests pass:

- ✅ Excel export is working correctly
- ✅ All filters are functional
- ✅ File format is correct
- ✅ Data quality is good
- ✅ Ready for production use

Any failures should be investigated and fixed before deployment.
