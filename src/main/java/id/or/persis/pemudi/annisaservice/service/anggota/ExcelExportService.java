package id.or.persis.pemudi.annisaservice.service.anggota;

import id.or.persis.pemudi.annisaservice.dto.anggota.AnggotaDto;
import lombok.extern.log4j.Log4j2;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Service for exporting Anggota data to Excel format
 */
@Service
@Log4j2
public class ExcelExportService {

    private static final String SHEET_NAME = "Data Anggota";
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd-MM-yyyy");

    /**
     * Export list of Anggota to Excel file
     *
     * @param anggotaList list of anggota to export
     * @return ByteArrayInputStream containing Excel file
     * @throws RuntimeException if export fails
     */
    public ByteArrayInputStream exportToExcel(List<AnggotaDto> anggotaList) {
        if (anggotaList == null || anggotaList.isEmpty()) {
            log.warn("Attempting to export empty or null anggota list");
            // Return empty Excel with just headers
        }

        log.info("Starting Excel export for {} anggota records", anggotaList != null ? anggotaList.size() : 0);

        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            Sheet sheet = workbook.createSheet(SHEET_NAME);

            // Create header style
            CellStyle headerStyle = createHeaderStyle(workbook);

            // Create header row
            Row headerRow = sheet.createRow(0);
            String[] columns = {
                    "No", "NPA", "Nama Lengkap", "Tempat Lahir", "Tanggal Lahir", "Status Merital",
                    "Pekerjaan", "PW", "PD", "PC", "PJ", "Nama PJ",
                    "Provinsi", "Kabupaten", "Kecamatan", "Desa",
                    "Golongan Darah", "Email", "No. Telpon", "No. Telpon 2", "Alamat",
                    "Jenis Keanggotaan", "Status Aktif", "NIK", "KK",
                    "Jenjang Pendidikan", "Level PKP"
            };

            for (int i = 0; i < columns.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(columns[i]);
                cell.setCellStyle(headerStyle);
            }

            // Create data rows
            int rowNum = 1;
            if (anggotaList != null) {
                for (AnggotaDto anggota : anggotaList) {
                    Row row = sheet.createRow(rowNum++);
                    int colNum = 0;

                    row.createCell(colNum++).setCellValue(rowNum - 1); // No
                    row.createCell(colNum++).setCellValue(safeString(anggota.getNpa()));
                    row.createCell(colNum++).setCellValue(safeString(anggota.getNama()));
                    row.createCell(colNum++).setCellValue(safeString(anggota.getTempat()));

                    // Tanggal Lahir
                    if (anggota.getTanggalLahir() != null) {
                        row.createCell(colNum++).setCellValue(anggota.getTanggalLahir().format(DATE_FORMATTER));
                    } else {
                        row.createCell(colNum++).setCellValue("");
                    }

                    // Status Merital
                    row.createCell(colNum++).setCellValue(anggota.getStatusMerital() != null ? anggota.getStatusMerital().toString() : "");

                    row.createCell(colNum++).setCellValue(safeString(anggota.getPekerjaan()));

                    // PW
                    row.createCell(colNum++).setCellValue(anggota.getPw() != null ? anggota.getPw().getNamaWilayah() : "");

                    // PD
                    row.createCell(colNum++).setCellValue(anggota.getPd() != null ? anggota.getPd().getNamaPd() : "");

                    // PC
                    row.createCell(colNum++).setCellValue(anggota.getPc() != null ? anggota.getPc().getNamaPc() : "");

                    row.createCell(colNum++).setCellValue(safeString(anggota.getPj()));
                    row.createCell(colNum++).setCellValue(safeString(anggota.getNamaPj()));

                    // Provinsi
                    row.createCell(colNum++).setCellValue(anggota.getProvinsi() != null ? anggota.getProvinsi().getNamaProvinsi() : "");

                    // Kabupaten
                    row.createCell(colNum++).setCellValue(anggota.getKabupaten() != null ? anggota.getKabupaten().getNama() : "");

                    // Kecamatan
                    row.createCell(colNum++).setCellValue(anggota.getKecamatan() != null ? anggota.getKecamatan().getNama() : "");

                    // Desa
                    row.createCell(colNum++).setCellValue(anggota.getDesa() != null ? anggota.getDesa().getNama() : "");

                    // Golongan Darah
                    row.createCell(colNum++).setCellValue(anggota.getGolDarah() != null ? anggota.getGolDarah().toString() : "");

                    row.createCell(colNum++).setCellValue(safeString(anggota.getEmail()));
                    row.createCell(colNum++).setCellValue(safeString(anggota.getNoTelpon()));
                    row.createCell(colNum++).setCellValue(safeString(anggota.getNoTelpon2()));
                    row.createCell(colNum++).setCellValue(safeString(anggota.getAlamat()));

                    // Jenis Keanggotaan
                    row.createCell(colNum++).setCellValue(anggota.getJenisKeanggotaan() != null ? anggota.getJenisKeanggotaan().toString() : "");

                    // Status Aktif
                    row.createCell(colNum++).setCellValue(anggota.getStatusAktif() != null ? anggota.getStatusAktif().toString() : "");

                    row.createCell(colNum++).setCellValue(safeString(anggota.getNik()));
                    row.createCell(colNum++).setCellValue(safeString(anggota.getKk()));

                    // Jenjang Pendidikan
                    row.createCell(colNum++).setCellValue(anggota.getJenjangPendidikan() != null ? anggota.getJenjangPendidikan().getPendidikan() : "");

                    // Level PKP
                    row.createCell(colNum++).setCellValue(anggota.getLevelPkp());
                }
            }

            // Auto-size columns
            for (int i = 0; i < columns.length; i++) {
                sheet.autoSizeColumn(i);
                // Add extra width for better readability
                sheet.setColumnWidth(i, sheet.getColumnWidth(i) + 1000);
            }

            workbook.write(out);
            log.info("Successfully exported {} anggota records to Excel", anggotaList != null ? anggotaList.size() : 0);
            return new ByteArrayInputStream(out.toByteArray());

        } catch (IOException e) {
            log.error("Error exporting to Excel", e);
            throw new RuntimeException("Failed to export data to Excel", e);
        }
    }

    /**
     * Create header style with background color and bold font
     */
    private CellStyle createHeaderStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();

        // Set background color
        style.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);

        // Set borders
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);

        // Set font to bold
        Font font = workbook.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 11);
        style.setFont(font);

        // Center align
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);

        return style;
    }

    /**
     * Safely convert string to non-null value
     *
     * @param value string value (may be null)
     * @return empty string if null, otherwise the value
     */
    private String safeString(String value) {
        return value != null ? value : "";
    }
}
