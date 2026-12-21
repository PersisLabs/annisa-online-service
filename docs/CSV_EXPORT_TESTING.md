# CSV Export Testing Guide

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

### Step 2: Test Basic CSV Export

```bash
curl -X GET "http://localhost:8080/api/v1/anggota/export/csv" \
  -H "Authorization: Bearer $TOKEN" \
  --output Data_Anggota.csv

# Check file size
ls -lh Data_Anggota.csv
```

**Expected**:

- ✅ File downloaded successfully
- ✅ File size > 0 bytes
- ✅ Filename format: `DATA_ANGGOTA_DDMMYYYY_HHMMSS.CSV`

### Step 3: Verify File Contents

```bash
# View first 5 lines (header + 4 data rows)
head -5 Data_Anggota.csv

# Count total rows (including header)
wc -l Data_Anggota.csv

# Verify UTF-8 encoding
file -I Data_Anggota.csv
```

**Expected**:

- ✅ Header row with 27 columns
- ✅ Data rows populated
- ✅ Encoding is UTF-8
- ✅ Proper CSV format with commas

### Step 4: Test CSV Structure

```bash
# Check header (should be exactly 27 columns)
head -1 Data_Anggota.csv | awk -F, '{print NF}'

# Check first data row column count
head -2 Data_Anggota.csv | tail -1 | awk -F, '{print NF}'
```

**Expected**:

- ✅ Header has 27 columns
- ✅ Data rows have 27 columns
- ✅ Column count is consistent

### Step 5: Test Date Format

```bash
# Extract dates from Tanggal Lahir column (column 5)
head -10 Data_Anggota.csv | tail -9 | cut -d, -f5
```

**Expected**:

- ✅ Dates in dd-MM-yyyy format (e.g., 15-05-1995)
- ✅ No invalid date formats

### Step 6: Test Special Characters

```bash
# Check for properly escaped fields (fields with commas should be quoted)
grep '",.*,"' Data_Anggota.csv | head -3
```

**Expected**:

- ✅ Fields containing commas are quoted
- ✅ No broken CSV structure

### Step 7: Test File Naming Format

```bash
# Export twice and check filenames
curl -X GET "http://localhost:8080/api/v1/anggota/export/csv" \
  -H "Authorization: Bearer $TOKEN" \
  -D headers1.txt \
  --output Test1.csv

sleep 2

curl -X GET "http://localhost:8080/api/v1/anggota/export/csv" \
  -H "Authorization: Bearer $TOKEN" \
  -D headers2.txt \
  --output Test2.csv

# Check Content-Disposition headers
grep -i "content-disposition" headers1.txt
grep -i "content-disposition" headers2.txt
```

**Expected**:

- ✅ Both files downloaded
- ✅ Filename format: DATA_ANGGOTA_DDMMYYYY_HHMMSS.CSV
- ✅ Timestamps differ between the two exports

### Step 8: Import to Spreadsheet

```bash
# Open in default spreadsheet application (macOS)
open Data_Anggota.csv

# Or specify application
open -a "Microsoft Excel" Data_Anggota.csv
open -a "Numbers" Data_Anggota.csv
```

**Verify in Spreadsheet**:

- ✅ All 27 columns visible
- ✅ Data properly aligned
- ✅ No encoding issues (Indonesian characters display correctly)
- ✅ Dates display properly
- ✅ No "null" text in cells

### Step 9: Compare with Excel Export

```bash
# Export both formats
curl -X GET "http://localhost:8080/api/v1/anggota/export/csv" \
  -H "Authorization: Bearer $TOKEN" \
  --output Test_CSV.csv

curl -X GET "http://localhost:8080/api/v1/anggota/export/excel" \
  -H "Authorization: Bearer $TOKEN" \
  --output Test_Excel.xlsx

# Compare file sizes
ls -lh Test_CSV.csv Test_Excel.xlsx
```

**Expected**:

- ✅ CSV file is smaller (roughly 50-60% of Excel size)
- ✅ Both files download successfully
- ✅ Content should be identical (same records)

### Step 10: Test Performance

```bash
# Measure export time
time curl -X GET "http://localhost:8080/api/v1/anggota/export/csv" \
  -H "Authorization: Bearer $TOKEN" \
  --output Performance_Test.csv
```

**Expected**:

- ✅ For ~2,000 records: < 5 seconds
- ✅ For ~10,000 records: < 20 seconds
- ✅ CSV export is faster than Excel export

## Checklist

### CSV File Quality

- [ ] Header row with all 27 column names
- [ ] Row numbers sequential (1, 2, 3, ...)
- [ ] NPA values correct and not truncated
- [ ] Names display correctly (no encoding issues)
- [ ] Dates in dd-MM-yyyy format
- [ ] Enum values displayed as text (e.g., "ACTIVE", "SINGLE")
- [ ] Nested objects displayed correctly (PW, PD, PC names)
- [ ] No "null" text appears (empty fields instead)
- [ ] Fields with commas are properly quoted
- [ ] Fields with quotes are properly escaped (doubled)
- [ ] UTF-8 encoding preserved

### Functionality

- [ ] Export completes successfully
- [ ] File downloads with correct MIME type (text/csv)
- [ ] Filename format correct: DATA_ANGGOTA_DDMMYYYY_HHMMSS.CSV
- [ ] Soft-deleted records NOT included
- [ ] All relationships loaded (PW, PD, PC, Provinsi, etc.)

### Performance

- [ ] Export completes in reasonable time
- [ ] CSV is faster than Excel
- [ ] File size smaller than Excel
- [ ] Server doesn't run out of memory

### Compatibility

- [ ] Opens correctly in Microsoft Excel
- [ ] Opens correctly in Google Sheets
- [ ] Opens correctly in LibreOffice Calc
- [ ] Opens correctly in text editor (UTF-8)
- [ ] Can be imported to database

### Error Handling

- [ ] Invalid token returns 401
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

### Issue 2: Special Characters Garbled

**Cause**: Not opened with UTF-8 encoding

**Solution**:

- Excel: Use **Data > From Text/CSV** instead of double-clicking
- Text editor: Set encoding to UTF-8
- Verify with: `file -I Data_Anggota.csv`

### Issue 3: Extra Quotes in Text Editor

**Cause**: Fields are escaped per RFC 4180

**Solution**: This is normal for CSV files. Fields containing commas, quotes, or newlines are quoted. Import to
spreadsheet application for proper display.

### Issue 4: Leading Zeros Missing (Phone/NIK)

**Cause**: Spreadsheet interpreting as number

**Solution**: Phone numbers and NIK are exported as text. In Excel, select column and format as Text before importing.

### Issue 5: Dates Show as Text

**Cause**: CSV stores dates as text strings

**Solution**: In Excel/Sheets, select date column and format as Date.

## Server Logs to Check

```bash
# Check for successful exports
grep "CSV export completed" logs/application.log

# Check for errors
grep "ERROR" logs/application.log | grep -i csv

# Check export performance
grep "CSV export" logs/application.log
```

## Expected Log Output

```
2025-10-28 06:55:48 INFO  [http-nio-8080-exec-5] CsvExportService: Starting CSV export for 2017 anggota records
2025-10-28 06:55:49 INFO  [http-nio-8080-exec-5] CsvExportService: Successfully exported 2017 anggota records to CSV
2025-10-28 06:55:49 INFO  [http-nio-8080-exec-5] AnggotaController: CSV export completed - 2017 records exported to DATA_ANGGOTA_28102025_065548.CSV
```

## Performance Benchmarks

| Records | CSV Time | CSV Size | Excel Time | Excel Size |
|---------|----------|----------|------------|------------|
| 100     | < 1s     | ~30 KB   | < 1s       | ~50 KB     |
| 1,000   | < 2s     | ~250 KB  | < 3s       | ~400 KB    |
| 2,000   | < 3s     | ~500 KB  | < 5s       | ~800 KB    |
| 5,000   | < 8s     | ~1.2 MB  | < 12s      | ~2 MB      |
| 10,000  | < 15s    | ~2.5 MB  | < 25s      | ~4 MB      |

## Data Validation Tests

### Test 1: Column Count

```bash
# All rows should have exactly 27 columns
awk -F, 'NF != 27 {print "Line " NR " has " NF " columns"}' Data_Anggota.csv
```

**Expected**: No output (all rows have 27 columns)

### Test 2: No Null Text

```bash
# Check for literal "null" text
grep -i ",null," Data_Anggota.csv
```

**Expected**: No matches (nulls should be empty fields)

### Test 3: Date Format Validation

```bash
# Extract dates and validate format (dd-MM-yyyy)
awk -F, '{print $5}' Data_Anggota.csv | tail -n +2 | grep -Ev '^([0-3][0-9]-[0-1][0-9]-[0-9]{4}|)$'
```

**Expected**: No output (all dates are valid or empty)

### Test 4: Email Format Validation

```bash
# Check email column (column 18) for @ symbol
awk -F, '$18 != "" && $18 !~ /@/ {print "Invalid email at line " NR ": " $18}' Data_Anggota.csv
```

**Expected**: No invalid emails

## Swagger UI Testing

1. Open Swagger UI: http://localhost:8080/swagger-ui.html
2. Navigate to "Anggota" section
3. Find "GET /api/v1/anggota/export/csv"
4. Click "Try it out"
5. Click "Execute"
6. Click "Download file" button
7. Verify downloaded file

## Automated Testing Script

Save as `test-csv-export.sh`:

```bash
#!/bin/bash

echo "=== CSV Export Testing ==="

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
curl -s -X GET "http://localhost:8080/api/v1/anggota/export/csv" \
  -H "Authorization: Bearer $TOKEN" \
  --output test.csv

if [ -s test.csv ]; then
  echo "✅ Test 1 passed"
else
  echo "❌ Test 1 failed"
  exit 1
fi

# Test 2: Verify column count
echo "Test 2: Column count..."
COL_COUNT=$(head -1 test.csv | awk -F, '{print NF}')
if [ "$COL_COUNT" -eq 27 ]; then
  echo "✅ Test 2 passed (27 columns)"
else
  echo "❌ Test 2 failed (expected 27 columns, got $COL_COUNT)"
fi

# Test 3: Verify UTF-8 encoding
echo "Test 3: UTF-8 encoding..."
ENCODING=$(file -I test.csv | grep -o 'charset=.*' | cut -d'=' -f2)
if [[ "$ENCODING" == *"utf-8"* ]]; then
  echo "✅ Test 3 passed (UTF-8 encoding)"
else
  echo "⚠️  Test 3 warning (encoding: $ENCODING)"
fi

# Test 4: Check for null values
echo "Test 4: No null text..."
NULL_COUNT=$(grep -c ",null," test.csv)
if [ "$NULL_COUNT" -eq 0 ]; then
  echo "✅ Test 4 passed (no null text)"
else
  echo "⚠️  Test 4 warning ($NULL_COUNT occurrences of 'null')"
fi

# Test 5: Performance check
echo "Test 5: Performance test..."
START=$(date +%s)
curl -s -X GET "http://localhost:8080/api/v1/anggota/export/csv" \
  -H "Authorization: Bearer $TOKEN" \
  --output perf_test.csv
END=$(date +%s)
DURATION=$((END - START))
echo "Export took ${DURATION}s"
if [ "$DURATION" -lt 10 ]; then
  echo "✅ Test 5 passed (< 10 seconds)"
else
  echo "⚠️  Test 5 warning (took ${DURATION} seconds)"
fi

# Clean up
rm test.csv perf_test.csv 2>/dev/null

echo "=== Testing Complete ==="
```

Run:

```bash
chmod +x test-csv-export.sh
./test-csv-export.sh
```

## Summary

If all tests pass:

- ✅ CSV export is working correctly
- ✅ File format is correct
- ✅ Data quality is good
- ✅ UTF-8 encoding works
- ✅ Performance is acceptable
- ✅ Ready for production use

Any failures should be investigated and fixed before deployment.
