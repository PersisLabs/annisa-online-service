# CSV Export Guide

## Overview

The Anggota CSV export feature allows you to download member data in CSV format (.csv) with UTF-8 encoding. This is
useful for data analysis, importing to spreadsheet applications, and compatibility with various data processing tools.

## Features

✅ Export all anggota data to CSV format (.csv)
✅ UTF-8 encoding for proper character support
✅ Automatically excludes soft-deleted records
✅ Timestamped filenames
✅ RFC 4180 compliant CSV formatting
✅ Proper escaping for special characters (commas, quotes, newlines)
✅ Same 27 columns as Excel export

## Endpoint

```
GET /api/v1/anggota/export/csv
```

**Authentication**: Required (Bearer Token)

## Request Parameters

This endpoint does not accept any filter parameters. It exports all non-deleted anggota records.

## Response

**Content-Type**: `text/csv; charset=UTF-8`

**File Name Format**: `DATA_ANGGOTA_DDMMYYYY_HHMMSS.CSV`

Example: `DATA_ANGGOTA_28102025_065548.CSV` (28 October 2025, 06:55:48)

## CSV File Structure

### Columns (27 total)

| No | Column Name        | Source Field                 | Format     |
|----|--------------------|------------------------------|------------|
| 1  | No                 | Row number                   | Integer    |
| 2  | NPA                | npa                          | Text       |
| 3  | Nama Lengkap       | nama                         | Text       |
| 4  | Tempat Lahir       | tempat                       | Text       |
| 5  | Tanggal Lahir      | tanggalLahir                 | dd-MM-yyyy |
| 6  | Status Merital     | statusMerital                | Text       |
| 7  | Pekerjaan          | pekerjaan                    | Text       |
| 8  | PW                 | pw.namaWilayah               | Text       |
| 9  | PD                 | pd.namaPd                    | Text       |
| 10 | PC                 | pc.namaPc                    | Text       |
| 11 | PJ                 | pj                           | Text       |
| 12 | Nama PJ            | namaPj                       | Text       |
| 13 | Provinsi           | provinsi.namaProvinsi        | Text       |
| 14 | Kabupaten          | kabupaten.nama               | Text       |
| 15 | Kecamatan          | kecamatan.nama               | Text       |
| 16 | Desa               | desa.nama                    | Text       |
| 17 | Golongan Darah     | golDarah                     | Text       |
| 18 | Email              | email                        | Text       |
| 19 | No. Telpon         | noTelpon                     | Text       |
| 20 | No. Telpon 2       | noTelpon2                    | Text       |
| 21 | Alamat             | alamat                       | Text       |
| 22 | Jenis Keanggotaan  | jenisKeanggotaan             | Text       |
| 23 | Status Aktif       | statusAktif                  | Text       |
| 24 | NIK                | nik                          | Text       |
| 25 | KK                 | kk                           | Text       |
| 26 | Jenjang Pendidikan | jenjangPendidikan.pendidikan | Text       |
| 27 | Level PKP          | levelPkp                     | Integer    |

### CSV Features

- **UTF-8 Encoding**: Full support for Indonesian characters
- **Proper Escaping**: Fields with commas, quotes, or newlines are properly quoted
- **RFC 4180 Compliant**: Standard CSV format
- **Date Format**: dd-MM-yyyy (Indonesian format)
- **Empty Values**: Null values are represented as empty fields

### CSV Escaping Rules

The service follows RFC 4180 standard for CSV formatting:

- Fields containing commas are quoted: `"Jakarta, Indonesia"`
- Fields containing quotes have quotes doubled: `She said "Hello"` becomes `"She said ""Hello"""`
- Fields containing newlines are quoted: `"Line 1\nLine 2"`
- Empty/null values are left as empty fields

## Usage Examples

### Example 1: Export All Anggota to CSV

```bash
# Get authentication token
TOKEN=$(curl -s -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"npa":"admin","password":"admin123"}' | \
  jq -r '.data.accessToken')

# Export to CSV
curl -X GET "http://localhost:8080/api/v1/anggota/export/csv" \
  -H "Authorization: Bearer $TOKEN" \
  --output Data_Anggota.csv
```

### Example 2: Check File Contents

```bash
# View first 5 lines
head -5 Data_Anggota.csv

# Count total records (excluding header)
wc -l Data_Anggota.csv
```

### Example 3: Verify UTF-8 Encoding

```bash
# Check file encoding (macOS/Linux)
file -I Data_Anggota.csv
# Should show: text/csv; charset=utf-8
```

## JavaScript/Frontend Examples

### Using Fetch API

```javascript
async function exportToCsv() {
    try {
        const response = await fetch('/api/v1/anggota/export/csv', {
            method: 'GET',
            headers: {
                'Authorization': `Bearer ${token}`
            }
        });

        if (!response.ok) {
            throw new Error('Export failed');
        }

        // Get filename from Content-Disposition header
        const contentDisposition = response.headers.get('Content-Disposition');
        const filename = contentDisposition
            ? contentDisposition.split('filename=')[1]
            : 'DATA_ANGGOTA.CSV';

        // Download the file
        const blob = await response.blob();
        const url = window.URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = filename;
        document.body.appendChild(a);
        a.click();
        window.URL.revokeObjectURL(url);
        document.body.removeChild(a);

        console.log('CSV export successful:', filename);
    } catch (error) {
        console.error('Export error:', error);
        alert('Failed to export CSV');
    }
}

// Usage
exportToCsv();
```

### Using Axios

```javascript
import axios from 'axios';

async function exportToCsv() {
    try {
        const response = await axios.get('/api/v1/anggota/export/csv', {
            headers: {
                'Authorization': `Bearer ${token}`
            },
            responseType: 'blob'
        });

        // Extract filename
        const contentDisposition = response.headers['content-disposition'];
        const filename = contentDisposition
            ? contentDisposition.split('filename=')[1]
            : 'DATA_ANGGOTA.CSV';

        // Create download link
        const url = window.URL.createObjectURL(new Blob([response.data]));
        const link = document.createElement('a');
        link.href = url;
        link.setAttribute('download', filename);
        document.body.appendChild(link);
        link.click();
        link.remove();
        window.URL.revokeObjectURL(url);

        return {success: true, filename};
    } catch (error) {
        console.error('Export failed:', error);
        return {success: false, error: error.message};
    }
}

// Usage
exportToCsv();
```

### React Component Example

```jsx
import React, {useState} from 'react';
import axios from 'axios';

function CsvExportButton() {
    const [loading, setLoading] = useState(false);

    const handleExport = async () => {
        setLoading(true);

        try {
            const response = await axios.get('/api/v1/anggota/export/csv', {
                headers: {
                    'Authorization': `Bearer ${localStorage.getItem('token')}`
                },
                responseType: 'blob'
            });

            const contentDisposition = response.headers['content-disposition'];
            const filename = contentDisposition?.split('filename=')[1] || 'DATA_ANGGOTA.CSV';

            const url = window.URL.createObjectURL(new Blob([response.data]));
            const link = document.createElement('a');
            link.href = url;
            link.setAttribute('download', filename);
            document.body.appendChild(link);
            link.click();
            link.remove();
            window.URL.revokeObjectURL(url);

            alert(`Successfully exported ${filename}`);
        } catch (error) {
            console.error('Export error:', error);
            alert('Failed to export CSV. Please try again.');
        } finally {
            setLoading(false);
        }
    };

    return (
        <button
            onClick={handleExport}
            disabled={loading}
            className="btn btn-primary"
        >
            {loading ? 'Exporting...' : 'Export to CSV'}
        </button>
    );
}

export default CsvExportButton;
```

## Import to Spreadsheet Applications

### Microsoft Excel

1. Open Excel
2. Go to **Data** > **Get Data** > **From File** > **From Text/CSV**
3. Select the exported CSV file
4. Excel will auto-detect UTF-8 encoding
5. Click **Load** to import the data

### Google Sheets

1. Open Google Sheets
2. Go to **File** > **Import**
3. Upload the CSV file
4. Choose **Replace spreadsheet** or **Insert new sheet(s)**
5. Select **Comma** as separator
6. Choose **UTF-8** encoding
7. Click **Import data**

### LibreOffice Calc

1. Open LibreOffice Calc
2. Go to **File** > **Open**
3. Select the CSV file
4. In the import dialog:
    - Character set: **Unicode (UTF-8)**
    - Separator: **Comma**
    - Click **OK**

## Performance Considerations

### Export Size

| Records | Estimated Time | File Size |
|---------|----------------|-----------|
| < 1,000 | < 3 seconds    | < 300 KB  |
| 1K-10K  | 3-15 seconds   | 300KB-3MB |
| 10K-50K | 15-60 seconds  | 3MB-15MB  |
| > 50K   | > 1 minute     | > 15MB    |

### Advantages of CSV vs Excel

**CSV Advantages:**

- ✅ Smaller file size (~50-60% of Excel size)
- ✅ Faster generation
- ✅ Universal compatibility
- ✅ Easy to process with scripts/code
- ✅ Can be opened in any text editor

**Excel Advantages:**

- ✅ Formatted columns (colors, borders, fonts)
- ✅ Auto-sized columns
- ✅ Better for direct viewing/printing

## Error Handling

### Common Errors

| Status Code | Error                 | Solution                        |
|-------------|-----------------------|---------------------------------|
| 401         | Unauthorized          | Check your authentication token |
| 500         | Internal Server Error | Check server logs               |

### Error Response Example

```json
{
  "timestamp": "28-10-2025 06:55:48",
  "status": "INTERNAL_SERVER_ERROR",
  "statusCode": 500,
  "message": "ERROR",
  "data": null,
  "errors": [
    "Failed to export data to CSV"
  ]
}
```

## Troubleshooting

### Issue: Non-ASCII Characters Display Incorrectly

**Solution**: Ensure the file is opened with UTF-8 encoding:

- In Excel: Use **Data > From Text/CSV** instead of double-clicking
- In text editor: Set encoding to UTF-8

### Issue: Extra Blank Lines in Excel

**Solution**: This is normal for CSV files. Excel may show blank lines between records. The data is still correct.

### Issue: Dates Show as Text

**Solution**: In Excel/Sheets, select the date column and format as Date with dd-MM-yyyy format.

### Issue: Leading Zeros Lost (e.g., Phone Numbers)

**Solution**: Phone numbers and NIK are exported as text (quoted if needed) to preserve leading zeros.

## Comparison: CSV vs Excel Export

| Feature          | CSV Export | Excel Export           |
|------------------|------------|------------------------|
| File Extension   | .csv       | .xlsx                  |
| File Size        | Smaller    | Larger                 |
| Generation Speed | Faster     | Slower                 |
| Formatting       | None       | Colors, borders, fonts |
| Column Width     | Not set    | Auto-sized             |
| Date Format      | Text       | Date cells             |
| Unicode Support  | UTF-8      | Full                   |
| Compatibility    | Universal  | Office apps            |
| Scriptable       | Very easy  | Requires libraries     |
| Direct Viewing   | Plain text | Formatted              |

## Use Cases

**Use CSV When:**

- Importing to database
- Processing with scripts (Python, R, etc.)
- Working with data analysis tools
- Need smaller file size
- Need universal compatibility

**Use Excel When:**

- Creating formatted reports
- Printing
- Sharing with non-technical users
- Need visual formatting
- Direct analysis in spreadsheet

## Security Considerations

- ✅ Authentication required (Bearer token)
- ✅ Only exports non-deleted records
- ⚠️ CSV files are plain text - anyone can read them
- ⚠️ Contains sensitive personal information (email, phone, NIK)
- ⚠️ Ensure proper file permissions when storing exported files

## Quick Reference Commands

```bash
# Get authentication token
TOKEN=$(curl -s -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"npa":"admin","password":"admin123"}' | \
  jq -r '.data.accessToken')

# Export to CSV
curl -X GET "http://localhost:8080/api/v1/anggota/export/csv" \
  -H "Authorization: Bearer $TOKEN" \
  --output DATA_ANGGOTA.csv

# Check file size
ls -lh DATA_ANGGOTA.csv

# View first 10 lines
head -10 DATA_ANGGOTA.csv

# Count records (excluding header)
echo $(($(wc -l < DATA_ANGGOTA.csv) - 1))
```

## Summary

The CSV export feature provides a lightweight, fast, and universally compatible way to export Anggota data.

**Key Points**:

- ✅ UTF-8 encoding for Indonesian characters
- ✅ RFC 4180 compliant formatting
- ✅ Smaller file size than Excel
- ✅ Faster generation
- ✅ Universal compatibility
- ✅ Same 27 columns as Excel export

Choose CSV for data processing and scripting, or Excel for formatted reports and direct viewing!
