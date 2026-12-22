package id.or.persis.pemudi.annisaservice.service.ajuan;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 23/12/26
 * Time: 05.23
 */

/**
 * Membaca daftar heregistrasi dari Excel seperti aplikasi lama: setiap sheet, mulai baris ke-2,
 * kolom A = NPA dan kolom C = email.
 */
final class ExcelHeregistrasi {

    private static final Pattern NPA = Pattern.compile("^\\d{2}\\.\\d{4}$");
    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    record Isi(Set<String> npa, Set<String> email) {
    }

    private ExcelHeregistrasi() {
    }

    static Isi baca(byte[] berkas) throws IOException {
        Set<String> npa = new LinkedHashSet<>();
        Set<String> email = new LinkedHashSet<>();
        DataFormatter f = new DataFormatter(Locale.ROOT);
        try (Workbook wb = WorkbookFactory.create(new ByteArrayInputStream(berkas))) {
            for (Sheet s : wb) {
                for (Row r : s) {
                    if (r.getRowNum() == 0) {
                        continue;
                    }
                    String n = npa(r.getCell(0), f);
                    if (n != null) {
                        npa.add(n);
                    }
                    Cell e = r.getCell(2);
                    String em = e == null ? "" : f.formatCellValue(e).trim();
                    if (EMAIL.matcher(em).matches()) {
                        email.add(em);
                    }
                }
            }
        }
        return new Isi(npa, email);
    }

    /** NPA yang tersimpan sebagai angka (mis. 21.0002) diformat ulang ke 00.0000; selain format itu diabaikan. */
    static String npa(Cell c, DataFormatter f) {
        if (c == null) {
            return null;
        }
        String v;
        if (c.getCellType() == CellType.NUMERIC) {
            v = String.format(Locale.ROOT, "%.4f", c.getNumericCellValue());
        } else {
            v = f.formatCellValue(c).trim();
        }
        return NPA.matcher(v).matches() ? v : null;
    }
}
