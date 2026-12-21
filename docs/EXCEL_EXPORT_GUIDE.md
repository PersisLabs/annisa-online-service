# Excel Export Guide

## Overview

The Anggota Excel export feature allows you to download member data in Excel format (.xlsx) with comprehensive filtering
options. This is useful for reporting, data analysis, and offline record keeping.

## Features

✅ Export all anggota data to Excel format (.xlsx)
✅ Apply same filters as the list endpoint
✅ Automatically excludes soft-deleted records
✅ Professional Excel formatting with headers
✅ Timestamped filenames
✅ Support for up to Integer.MAX_VALUE records per export

## Endpoint

```
GET /api/v1/anggota/export/excel
```

**Authentication**: Required (Bearer Token)

## Request Parameters

All parameters are optional. If no parameters are provided, all non-deleted anggota will be exported.

| Parameter     | Type    | Description               | Example        |
|---------------|---------|---------------------------|----------------|
| npa           | String  | Filter by NPA (exact)     | `20.1133`      |
| nama          | String  | Filter by name (partial)  | `Nur`          |
| statusMerital | Enum    | Filter by marital status  | `SINGLE`       |
| golDarah      | Enum    | Filter by blood type      | `A`            |
| email         | String  | Filter by email (partial) | `@example.com` |
| noTelpon      | String  | Filter by phone (partial) | `0812`         |
| statusAktif   | Enum    | Filter by active status   | `ACTIVE`       |
| levelPkp      | Short   | Filter by PKP level       | `3`            |
| page          | Integer | Page number (default: 0)  | `0`            |
| size          | Integer | Records per page          | `1000`         |
| sort          | String  | Sort field and direction  | `nama,asc`     |

### Enum Values

**statusMerital**: `SINGLE`, `MARRIED`, `DIVORCED`, `WIDOWED`

**golDarah**: `A`, `B`, `AB`, `O`

**statusAktif**: `ACTIVE`, `INACTIVE`, `SUSPENDED`

## Response

**Content-Type**: `application/vnd.openxmlformats-officedocument.spreadsheetml.sheet`

**File Name Format**: `Data_Anggota_DDMMYY_HHMMSS.xlsx`

Example: `Data_Anggota_271025_143025.xlsx` (27 October 2025, 14:30:25)

## Excel File Structure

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
| 14 | Kabupaten          | kabupaten.namaKabupaten      | Text       |
| 15 | Kecamatan          | kecamatan.namaKecamatan      | Text       |
| 16 | Desa               | desa.namaDesa                | Text       |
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

### Excel Features

- **Header Row**: Gray background, bold font, centered alignment
- **Auto-sized Columns**: All columns automatically adjusted for readability
- **Borders**: Thin borders on header cells
- **Date Format**: dd-MM-yyyy (Indonesian format)
- **Sheet Name**: "Data Anggota"

## Usage Examples

### Example 1: Export All Active Anggota

```bash
curl -X GET "http://localhost:8080/api/v1/anggota/export/excel?statusAktif=ACTIVE" \
  -H "Authorization: Bearer $TOKEN" \
  --output Data_Anggota_Active.xlsx
```

### Example 2: Export by Blood Type

```bash
curl -X GET "http://localhost:8080/api/v1/anggota/export/excel?golDarah=A" \
  -H "Authorization: Bearer $TOKEN" \
  --output Data_Anggota_GolDarah_A.xlsx
```

### Example 3: Export with Multiple Filters

```bash
curl -X GET "http://localhost:8080/api/v1/anggota/export/excel?statusAktif=ACTIVE&levelPkp=3&sort=nama,asc" \
  -H "Authorization: Bearer $TOKEN" \
  --output Data_Anggota_Active_PKP3.xlsx
```

### Example 4: Export Specific PW (Wilayah)

```bash
# Note: This requires adding PW filter to the endpoint
# For now, export all and filter in Excel
curl -X GET "http://localhost:8080/api/v1/anggota/export/excel" \
  -H "Authorization: Bearer $TOKEN" \
  --output Data_Anggota_All.xlsx
```

### Example 5: Export Single Members Only

```bash
curl -X GET "http://localhost:8080/api/v1/anggota/export/excel?statusMerital=SINGLE" \
  -H "Authorization: Bearer $TOKEN" \
  --output Data_Anggota_Single.xlsx
```

### Example 6: Export with Name Search

```bash
curl -X GET "http://localhost:8080/api/v1/anggota/export/excel?nama=Siti" \
  -H "Authorization: Bearer $TOKEN" \
  --output Data_Anggota_Siti.xlsx
```

## JavaScript/Frontend Examples

### Using Fetch API

```javascript
async function exportToExcel(filters = {}) {
    const params = new URLSearchParams(filters);

    try {
        const response = await fetch(
            `/api/v1/anggota/export/excel?${params}`,
            {
                method: 'GET',
                headers: {
                    'Authorization': `Bearer ${token}`
                }
            }
        );

        if (!response.ok) {
            throw new Error('Export failed');
        }

        // Get filename from Content-Disposition header
        const contentDisposition = response.headers.get('Content-Disposition');
        const filename = contentDisposition
            ? contentDisposition.split('filename=')[1]
            : 'Data_Anggota.xlsx';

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

        console.log('Export successful:', filename);
    } catch (error) {
        console.error('Export error:', error);
        alert('Failed to export data');
    }
}

// Usage
exportToExcel({statusAktif: 'ACTIVE', levelPkp: 3});
```

### Using Axios

```javascript
import axios from 'axios';

async function exportToExcel(filters = {}) {
    try {
        const response = await axios.get('/api/v1/anggota/export/excel', {
            params: filters,
            headers: {
                'Authorization': `Bearer ${token}`
            },
            responseType: 'blob'
        });

        // Extract filename
        const contentDisposition = response.headers['content-disposition'];
        const filename = contentDisposition
            ? contentDisposition.split('filename=')[1]
            : 'Data_Anggota.xlsx';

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

// Usage with filters
exportToExcel({
    statusAktif: 'ACTIVE',
    levelPkp: 3,
    sort: 'nama,asc'
});
```

### React Component Example

```jsx
import React, {useState} from 'react';
import axios from 'axios';

function ExcelExportButton({filters}) {
    const [loading, setLoading] = useState(false);

    const handleExport = async () => {
        setLoading(true);

        try {
            const response = await axios.get('/api/v1/anggota/export/excel', {
                params: filters,
                headers: {
                    'Authorization': `Bearer ${localStorage.getItem('token')}`
                },
                responseType: 'blob'
            });

            const contentDisposition = response.headers['content-disposition'];
            const filename = contentDisposition?.split('filename=')[1] || 'Data_Anggota.xlsx';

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
            alert('Failed to export data. Please try again.');
        } finally {
            setLoading(false);
        }
    };

    return (
        <button
            onClick={handleExport}
            disabled={loading}
            className="btn btn-success"
        >
            {loading ? 'Exporting...' : 'Export to Excel'}
        </button>
    );
}

// Usage
<ExcelExportButton filters={{statusAktif: 'ACTIVE'}}/>
```

## Performance Considerations

### Export Size Limits

| Records | Estimated Time | File Size | Recommendation                 |
|---------|----------------|-----------|--------------------------------|
| < 1,000 | < 5 seconds    | < 500 KB  | ✅ Excellent                    |
| 1K-10K  | 5-30 seconds   | 500KB-5MB | ✅ Good                         |
| 10K-50K | 30-120 seconds | 5MB-25MB  | ⚠️ Use filters if possible     |
| > 50K   | > 2 minutes    | > 25MB    | ❌ Highly recommended to filter |

### Best Practices

1. **Use Filters**: Always apply filters when possible to reduce export size
2. **Scheduled Exports**: For large datasets, consider scheduling exports during off-peak hours
3. **Progressive Downloads**: For very large exports, consider splitting by filters (e.g., by PW, PD, or levelPkp)
4. **Server Resources**: Large exports consume server memory and CPU

### Optimization Tips

```bash
# Good: Export with filters
curl -X GET "http://localhost:8080/api/v1/anggota/export/excel?statusAktif=ACTIVE&levelPkp=3" \
  -H "Authorization: Bearer $TOKEN" \
  --output filtered_export.xlsx

# Avoid: Export everything without filters (if you have > 10K records)
# curl -X GET "http://localhost:8080/api/v1/anggota/export/excel" \
#   -H "Authorization: Bearer $TOKEN" \
#   --output all_records.xlsx
```

## Error Handling

### Common Errors

| Status Code | Error                 | Solution                              |
|-------------|-----------------------|---------------------------------------|
| 401         | Unauthorized          | Check your authentication token       |
| 500         | Internal Server Error | Reduce export size, check server logs |
| 503         | Service Unavailable   | Server is busy, try again later       |

### Error Response Example

```json
{
  "timestamp": "27-10-2025 14:30:25",
  "status": "INTERNAL_SERVER_ERROR",
  "statusCode": 500,
  "message": "ERROR",
  "data": null,
  "errors": [
    "Failed to export data to Excel"
  ]
}
```

## Troubleshooting

### Issue: Export Takes Too Long

**Solution**:

- Apply more filters to reduce record count
- Check server resources
- Consider exporting in smaller batches

### Issue: Downloaded File is Corrupted

**Solution**:

- Ensure you're using `responseType: 'blob'` in JavaScript
- Check that `--output` is used in curl commands
- Verify Content-Type header is correct

### Issue: Some Data is Missing in Excel

**Solution**:

- Check if records are soft-deleted
- Verify filters are not too restrictive
- Confirm all required references (PW, PD, PC) exist

## Security Considerations

- ✅ Authentication required (Bearer token)
- ✅ Only exports non-deleted records
- ✅ Respects user permissions
- ⚠️ Be careful not to share exported files with unauthorized persons
- ⚠️ Exported files contain sensitive personal information (email, phone, NIK)

## Limitations

1. **Maximum Records**: While technically Integer.MAX_VALUE, practical limit is ~100K records due to:
    - Server memory constraints
    - Excel file size limits
    - Download timeout issues

2. **Concurrent Exports**: Server may limit concurrent export operations to preserve resources

3. **No Pagination in Excel**: All records are in a single sheet (not split across multiple sheets)

## Future Enhancements

Potential improvements for future versions:

- [ ] Export to CSV format
- [ ] Custom column selection
- [ ] Multiple sheets for large exports
- [ ] Export templates with formulas
- [ ] Schedule automatic exports
- [ ] Email export file
- [ ] Progress indicator for large exports
- [ ] Export history/audit log

## Support

For issues or questions about Excel export:

1. Check server logs for errors
2. Verify filters are correct
3. Test with smaller dataset first
4. Contact system administrator if problems persist

## Quick Reference Commands

```bash
# Get authentication token
TOKEN=$(curl -s -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"npa":"admin","password":"admin123"}' | \
  jq -r '.data.accessToken')

# Export all active anggota
curl -X GET "http://localhost:8080/api/v1/anggota/export/excel?statusAktif=ACTIVE" \
  -H "Authorization: Bearer $TOKEN" \
  --output Data_Anggota_Active.xlsx

# Export with multiple filters
curl -X GET "http://localhost:8080/api/v1/anggota/export/excel?statusAktif=ACTIVE&levelPkp=3&golDarah=A" \
  -H "Authorization: Bearer $TOKEN" \
  --output Data_Anggota_Filtered.xlsx

# Check export result
ls -lh Data_Anggota_*.xlsx
```

## Summary

The Excel export feature provides a powerful way to extract and analyze Anggota data. By leveraging the same filtering
capabilities as the list endpoint, you can create focused reports and maintain offline records efficiently.

**Key Points**:

- ✅ Same filters as list endpoint
- ✅ Professional Excel formatting
- ✅ Excludes soft-deleted records
- ✅ Timestamped filenames
- ✅ Easy to use from frontend or command line

For optimal performance, always use filters to limit the export size!
