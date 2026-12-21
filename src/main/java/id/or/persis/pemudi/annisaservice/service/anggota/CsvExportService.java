package id.or.persis.pemudi.annisaservice.service.anggota;

import id.or.persis.pemudi.annisaservice.dto.anggota.AnggotaDto;
import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Service for exporting Anggota data to CSV format
 */
@Service
@Log4j2
public class CsvExportService {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd-MM-yyyy");
    private static final String CSV_SEPARATOR = ",";
    private static final String CSV_QUOTE = "\"";

    /**
     * Export list of Anggota to CSV file
     *
     * @param anggotaList list of anggota to export
     * @return ByteArrayInputStream containing CSV file
     * @throws RuntimeException if export fails
     */
    public ByteArrayInputStream exportToCsv(List<AnggotaDto> anggotaList) {
        if (anggotaList == null || anggotaList.isEmpty()) {
            log.warn("Attempting to export empty or null anggota list");
        }

        log.info("Starting CSV export for {} anggota records", anggotaList != null ? anggotaList.size() : 0);

        try (ByteArrayOutputStream out = new ByteArrayOutputStream();
             PrintWriter writer = new PrintWriter(out, false, StandardCharsets.UTF_8)) {

            // Write CSV header
            writer.println(buildCsvHeader());

            // Write data rows
            if (anggotaList != null) {
                for (int i = 0; i < anggotaList.size(); i++) {
                    AnggotaDto anggota = anggotaList.get(i);
                    writer.println(buildCsvRow(i + 1, anggota));
                }
            }

            writer.flush();
            log.info("Successfully exported {} anggota records to CSV", anggotaList != null ? anggotaList.size() : 0);
            return new ByteArrayInputStream(out.toByteArray());

        } catch (IOException e) {
            log.error("Error exporting to CSV", e);
            throw new RuntimeException("Failed to export data to CSV", e);
        }
    }

    /**
     * Build CSV header row with all column names
     */
    private String buildCsvHeader() {
        return String.join(CSV_SEPARATOR,
                "No", "NPA", "Nama Lengkap", "Tempat Lahir", "Tanggal Lahir", "Status Merital",
                "Pekerjaan", "PW", "PD", "PC", "PJ", "Nama PJ",
                "Provinsi", "Kabupaten", "Kecamatan", "Desa",
                "Golongan Darah", "Email", "No. Telpon", "No. Telpon 2", "Alamat",
                "Jenis Keanggotaan", "Status Aktif", "NIK", "KK",
                "Jenjang Pendidikan", "Level PKP"
        );
    }

    /**
     * Build CSV row for a single Anggota
     */
    private String buildCsvRow(int rowNumber, AnggotaDto anggota) {
        return String.join(CSV_SEPARATOR,
                String.valueOf(rowNumber),
                escapeCsv(anggota.getNpa()),
                escapeCsv(anggota.getNama()),
                escapeCsv(anggota.getTempat()),
                anggota.getTanggalLahir() != null ? anggota.getTanggalLahir().format(DATE_FORMATTER) : "",
                anggota.getStatusMerital() != null ? anggota.getStatusMerital().toString() : "",
                escapeCsv(anggota.getPekerjaan()),
                anggota.getPw() != null ? escapeCsv(anggota.getPw().getNamaWilayah()) : "",
                anggota.getPd() != null ? escapeCsv(anggota.getPd().getNamaPd()) : "",
                anggota.getPc() != null ? escapeCsv(anggota.getPc().getNamaPc()) : "",
                escapeCsv(anggota.getPj()),
                escapeCsv(anggota.getNamaPj()),
                anggota.getProvinsi() != null ? escapeCsv(anggota.getProvinsi().getNamaProvinsi()) : "",
                anggota.getKabupaten() != null ? escapeCsv(anggota.getKabupaten().getNama()) : "",
                anggota.getKecamatan() != null ? escapeCsv(anggota.getKecamatan().getNama()) : "",
                anggota.getDesa() != null ? escapeCsv(anggota.getDesa().getNama()) : "",
                anggota.getGolDarah() != null ? anggota.getGolDarah().toString() : "",
                escapeCsv(anggota.getEmail()),
                escapeCsv(anggota.getNoTelpon()),
                escapeCsv(anggota.getNoTelpon2()),
                escapeCsv(anggota.getAlamat()),
                anggota.getJenisKeanggotaan() != null ? anggota.getJenisKeanggotaan().toString() : "",
                anggota.getStatusAktif() != null ? anggota.getStatusAktif().toString() : "",
                escapeCsv(anggota.getNik()),
                escapeCsv(anggota.getKk()),
                anggota.getJenjangPendidikan() != null ? escapeCsv(anggota.getJenjangPendidikan().getPendidikan()) : "",
                String.valueOf(anggota.getLevelPkp())
        );
    }

    /**
     * Escape CSV field value
     * - Wrap in quotes if contains comma, quote, or newline
     * - Double any quotes inside the value
     *
     * @param value field value to escape
     * @return escaped CSV value
     */
    private String escapeCsv(String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }

        // Check if escaping is needed
        if (value.contains(CSV_SEPARATOR) || value.contains(CSV_QUOTE) || value.contains("\n") || value.contains("\r")) {
            // Replace quotes with double quotes
            String escaped = value.replace(CSV_QUOTE, CSV_QUOTE + CSV_QUOTE);
            // Wrap in quotes
            return CSV_QUOTE + escaped + CSV_QUOTE;
        }

        return value;
    }
}
