package id.or.persis.pemudi.annisaservice.service.muktamar13;

import id.or.persis.pemudi.annisaservice.dto.muktamar13.Muktamar13Dto;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.util.Akses;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 07.50
 */

/** Admin penggembira & tamu undangan Muktamar XIII (port Muktamar13PenggembiraAdminController & Muktamar13UndanganAdminController). */
@Service
@Transactional
public class KelompokMuktamar13Service {

    private static final DateTimeFormatter TANGGAL = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm", Locale.forLanguageTag("id"))
            .withZone(ZoneId.of("Asia/Jakarta"));

    private final JdbcTemplate jdbc;

    public KelompokMuktamar13Service(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public List<Muktamar13Dto.Penggembira> penggembira(Jwt jwt) {
        Akses.wajib(jwt, "muktamar13.read");
        return jdbc.query("select * from " + PendaftaranMuktamar13Service.PENGGEMBIRA + " order by created_at desc, id desc", (rs, i) ->
                new Muktamar13Dto.Penggembira(rs.getLong("id"), rs.getString("kode_tiket"), rs.getString("kategori"), rs.getString("npa"),
                        rs.getString("nama_lengkap"), rs.getString("no_hp"), rs.getString("email"), rs.getString("nama_pc"), rs.getString("nama_pd"),
                        rs.getString("nama_pw"), iso(rs.getTimestamp("checked_in_at")), iso(rs.getTimestamp("created_at"))));
    }

    @Transactional(readOnly = true)
    public List<Muktamar13Dto.Undangan> undangan(Jwt jwt) {
        Akses.wajib(jwt, "muktamar13.read");
        return jdbc.query("select * from " + PendaftaranMuktamar13Service.UNDANGAN + " order by created_at desc, id desc", (rs, i) ->
                new Muktamar13Dto.Undangan(rs.getLong("id"), rs.getString("kode_tiket"), rs.getString("kategori"), rs.getString("npa_niat"),
                        rs.getString("nama_lengkap"), rs.getString("delegasi"), rs.getString("no_hp"), rs.getString("email"),
                        iso(rs.getTimestamp("checked_in_at")), iso(rs.getTimestamp("created_at"))));
    }

    /** kategori: ANGGOTA / SIMPATISAN, kosong = semua. */
    @Transactional(readOnly = true)
    public byte[] eksporPenggembira(Jwt jwt, String kategori) {
        String k = kategori == null ? "" : kategori.strip().toUpperCase(Locale.ROOT);
        List<Object[]> baris = new ArrayList<>();
        int n = 1;
        for (var p : terurut(penggembira(jwt))) {
            if (!k.isEmpty() && !k.equals(p.kategori())) {
                continue;
            }
            baris.add(new Object[]{n++, PendaftaranMuktamar13Service.ANGGOTA.equals(p.kategori()) ? "Anggota" : "Simpatisan", p.npa(), p.nama(),
                    p.noHp(), p.email(), p.pc(), p.pd(), p.pw(), tanggal(p.createdAt())});
        }
        return xlsx("Penggembira", new String[]{"No", "Kategori", "NPA", "Nama Lengkap", "WhatsApp", "Email", "PC", "PD", "PW", "Tanggal Daftar"}, baris);
    }

    @Transactional(readOnly = true)
    public byte[] eksporUndangan(Jwt jwt, String kategori) {
        String k = kategori == null ? "" : kategori.strip().toUpperCase(Locale.ROOT);
        List<Object[]> baris = new ArrayList<>();
        int n = 1;
        for (var u : terurutUndangan(undangan(jwt))) {
            if (!k.isEmpty() && !k.equals(u.kategori())) {
                continue;
            }
            baris.add(new Object[]{n++, PendaftaranMuktamar13Service.OTONOM.equals(u.kategori()) ? "Otonom" : "Umum", u.npaNiat(), u.nama(),
                    u.delegasi(), u.noHp(), u.email(), tanggal(u.createdAt())});
        }
        return xlsx("Undangan", new String[]{"No", "Kategori", "NPA/NIAT", "Nama Lengkap", "Delegasi", "WhatsApp", "Email", "Tanggal Daftar"}, baris);
    }

    public void hapusPenggembira(Jwt jwt, long id) {
        hapus(jwt, PendaftaranMuktamar13Service.PENGGEMBIRA, id);
    }

    public void hapusUndangan(Jwt jwt, long id) {
        hapus(jwt, PendaftaranMuktamar13Service.UNDANGAN, id);
    }

    private void hapus(Jwt jwt, String tabel, long id) {
        Akses.wajib(jwt, "muktamar13.delete");
        if (jdbc.update("delete from " + tabel + " where id = ?", id) == 0) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "TIDAK_ADA", "Data tidak ditemukan.");
        }
    }

    private static List<Muktamar13Dto.Penggembira> terurut(List<Muktamar13Dto.Penggembira> l) {
        List<Muktamar13Dto.Penggembira> s = new ArrayList<>(l);
        s.sort((a, b) -> Long.compare(a.id(), b.id()));
        return s;
    }

    private static List<Muktamar13Dto.Undangan> terurutUndangan(List<Muktamar13Dto.Undangan> l) {
        List<Muktamar13Dto.Undangan> s = new ArrayList<>(l);
        s.sort((a, b) -> Long.compare(a.id(), b.id()));
        return s;
    }

    static byte[] xlsx(String sheet, String[] judul, List<Object[]> baris) {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sh = wb.createSheet(sheet);
            Row h = sh.createRow(0);
            for (int i = 0; i < judul.length; i++) {
                h.createCell(i).setCellValue(judul[i]);
            }
            int r = 1;
            for (Object[] v : baris) {
                Row row = sh.createRow(r++);
                for (int i = 0; i < v.length; i++) {
                    if (v[i] instanceof Number num) {
                        row.createCell(i).setCellValue(num.doubleValue());
                    } else if (v[i] != null) {
                        row.createCell(i).setCellValue(v[i].toString());
                    }
                }
            }
            for (int i = 0; i < judul.length; i++) {
                sh.autoSizeColumn(i);
            }
            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "EKSPOR_GAGAL", "Ekspor gagal dibuat.");
        }
    }

    private static String iso(Timestamp t) {
        return t == null ? null : t.toInstant().toString();
    }

    private static String tanggal(String iso) {
        return iso == null ? null : TANGGAL.format(Instant.parse(iso));
    }
}
