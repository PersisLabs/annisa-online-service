package id.or.persis.pemudi.annisaservice.service.muktamar13;

import id.or.persis.pemudi.annisaservice.dto.muktamar13.SuaraMuktamar13Dto;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.service.anggota.StorageService;
import id.or.persis.pemudi.annisaservice.service.berkas.BerkasS3;
import id.or.persis.pemudi.annisaservice.util.Akses;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static id.or.persis.pemudi.annisaservice.service.muktamar13.PendaftaranMuktamar13Service.salah;
import static id.or.persis.pemudi.annisaservice.service.muktamar13.PendaftaranMuktamar13Service.setelahCommit;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 11.16
 */

/** Perhitungan suara Muktamar XIII (port Muktamar13SuaraController & Muktamar13Kandidat). */
@Slf4j
@Service
@Transactional
public class SuaraMuktamar13Service {

    static final String KANDIDAT = "t_muktamar13_kandidat";
    static final String LOG = "t_muktamar13_suara_log";
    static final String FOLDER_FOTO = "muktamar13/kandidat/";
    static final int MAKS_FOTO = 2 * 1024 * 1024;
    private static final String PERMISSION = "muktamar13.suara";

    /** Satu baris kandidat. */
    record Baris(long id, Integer nomorUrut, String nama, String fotoPath, int suara, Timestamp diubah) {
        String label() {
            return nomorUrut != null ? nomorUrut + ". " + nama : nama;
        }
    }

    /** Jenis gambar menurut isi berkas (bukan nama/Content-Type kiriman). */
    record Gambar(String ekstensi, String tipe) {
    }

    private final JdbcTemplate jdbc;
    private final StorageService storage;

    public SuaraMuktamar13Service(JdbcTemplate jdbc, StorageService storage) {
        this.jdbc = jdbc;
        this.storage = storage;
    }

    // ------------------------------------------------------------------ publik

    @Transactional(readOnly = true)
    public SuaraMuktamar13Dto.Hasil hasil() {
        return hasil(semua());
    }

    /** Foto kandidat: [isi, tipe]. */
    @Transactional(readOnly = true)
    public BerkasS3.Unduhan foto(long id) {
        Baris k = baris(id);
        if (k.fotoPath() == null || k.fotoPath().isBlank()) {
            throw BerkasS3.tidakAda();
        }
        byte[] isi = BerkasS3.ambil(storage, k.fotoPath());
        Gambar g = jenis(isi);
        return new BerkasS3.Unduhan("kandidat-" + id + "." + (g == null ? "jpg" : g.ekstensi()), g == null ? "image/jpeg" : g.tipe(), isi);
    }

    // ------------------------------------------------------------------ panel panitia

    @Transactional(readOnly = true)
    public SuaraMuktamar13Dto.Hasil panel(Jwt jwt) {
        Akses.wajib(jwt, PERMISSION);
        return hasil();
    }

    public String tambahKandidat(Jwt jwt, String nomorUrut, String nama, byte[] foto) {
        Akses.wajib(jwt, PERMISSION);
        String n = nama == null ? "" : nama.strip();
        if (n.isEmpty()) {
            throw salah("Nama kandidat wajib diisi.");
        }
        if (n.length() > 150) {
            throw salah("Nama kandidat maksimal 150 karakter.");
        }
        Integer urut = null;
        if (nomorUrut != null && !nomorUrut.isBlank()) {
            try {
                urut = Integer.valueOf(nomorUrut.strip());
            } catch (NumberFormatException e) {
                throw salah("No. urut harus berupa angka 1–99.");
            }
            if (urut < 1 || urut > 99) {
                throw salah("No. urut harus berupa angka 1–99.");
            }
        }
        String kunci = null;
        if (foto != null && foto.length > 0) {
            if (foto.length > MAKS_FOTO) {
                throw salah("Ukuran foto maksimal 2 MB.");
            }
            Gambar g = jenis(foto);
            if (g == null) {
                throw salah("Foto harus berupa gambar JPG, PNG, atau WEBP.");
            }
            kunci = FOLDER_FOTO + UUID.randomUUID() + "." + g.ekstensi();
            BerkasS3.simpan(storage, kunci, foto, g.tipe());
        }
        try {
            jdbc.update("insert into " + KANDIDAT + " (nomor_urut, nama, foto_path, suara, created_at, updated_at) values (?, ?, ?, 0, now(), now())",
                    urut, n, kunci);
        } catch (RuntimeException e) {
            if (kunci != null) {
                hapusFoto(kunci);
            }
            throw e;
        }
        log.info("Kandidat Muktamar XIII {} ditambahkan oleh {}", n, jwt.getSubject());
        return "Kandidat " + (urut != null ? urut + ". " + n : n) + " ditambahkan.";
    }

    /** +1 suara: satu kali tekan untuk satu kertas suara. */
    public SuaraMuktamar13Dto.Hasil tambah(Jwt jwt, long id) {
        Akses.wajib(jwt, PERMISSION);
        baris(id);
        jdbc.update("update " + KANDIDAT + " set suara = suara + 1, updated_at = now() where id = ?", id);
        catat(baris(id), "tambah", jwt.getSubject());
        return hasil();
    }

    /** Koreksi −1 kalau panitia salah tekan; tidak pernah di bawah nol. */
    public SuaraMuktamar13Dto.Hasil kurang(Jwt jwt, long id) {
        Akses.wajib(jwt, PERMISSION);
        baris(id);
        if (jdbc.update("update " + KANDIDAT + " set suara = suara - 1, updated_at = now() where id = ? and suara > 0", id) > 0) {
            catat(baris(id), "kurang", jwt.getSubject());
        }
        return hasil();
    }

    public String hapus(Jwt jwt, long id) {
        Akses.wajib(jwt, PERMISSION);
        Baris k = baris(id);
        catat(k, "hapus", jwt.getSubject());
        jdbc.update("delete from " + KANDIDAT + " where id = ?", id);
        if (k.fotoPath() != null && !k.fotoPath().isBlank()) {
            setelahCommit(() -> hapusFoto(k.fotoPath()));
        }
        log.info("Kandidat Muktamar XIII {} dihapus oleh {}", k.label(), jwt.getSubject());
        return "Kandidat " + k.label() + " dihapus.";
    }

    public String reset(Jwt jwt, SuaraMuktamar13Dto.Reset req) {
        Akses.wajib(jwt, PERMISSION);
        String k = req == null ? null : req.konfirmasi();
        if (k == null || k.isBlank()) {
            throw salah("Ketik RESET untuk mengosongkan semua suara.");
        }
        if (!"RESET".equals(k.strip())) {
            throw salah("Ketik RESET (huruf besar) untuk mengosongkan semua suara.");
        }
        jdbc.update("update " + KANDIDAT + " set suara = 0, updated_at = now()");
        catat(null, "reset", jwt.getSubject());
        log.info("Suara Muktamar XIII dikosongkan oleh {}", jwt.getSubject());
        return "Semua suara sudah dikosongkan.";
    }

    // ------------------------------------------------------------------ bantuan

    static SuaraMuktamar13Dto.Hasil hasil(List<Baris> semua) {
        int total = semua.stream().mapToInt(Baris::suara).sum();
        int tertinggi = semua.stream().mapToInt(Baris::suara).max().orElse(0);
        long jumlahTertinggi = semua.stream().filter(b -> b.suara() == tertinggi).count();
        String unggul = tertinggi > 0 && jumlahTertinggi == 1
                ? semua.stream().filter(b -> b.suara() == tertinggi).findFirst().map(Baris::label).orElse(null) : null;
        List<SuaraMuktamar13Dto.Kandidat> kandidat = new ArrayList<>();
        for (Baris b : semua) {
            double persen = total == 0 ? 0 : Math.round(b.suara() * 1000.0 / total) / 10.0;
            String foto = b.fotoPath() == null || b.fotoPath().isBlank() ? null
                    : "/api/v1/publik/muktamar13/suara/kandidat/" + b.id() + "/foto?v=" + (b.diubah() == null ? 0 : b.diubah().getTime() / 1000);
            kandidat.add(new SuaraMuktamar13Dto.Kandidat(b.id(), b.nomorUrut(), b.nama(), b.label(), foto, b.suara(), persen,
                    tertinggi > 0 && b.suara() == tertinggi));
        }
        return new SuaraMuktamar13Dto.Hasil(total, semua.size(), unggul, tertinggi > 0 && jumlahTertinggi > 1, kandidat,
                LocalTime.now(ZoneId.of("Asia/Jakarta")).format(DateTimeFormatter.ofPattern("HH:mm:ss")));
    }

    /** Kenali JPG/PNG/WEBP dari magic bytes. */
    static Gambar jenis(byte[] b) {
        if (b == null || b.length < 12) {
            return null;
        }
        if ((b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) {
            return new Gambar("jpg", "image/jpeg");
        }
        if ((b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G') {
            return new Gambar("png", "image/png");
        }
        if (b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F' && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') {
            return new Gambar("webp", "image/webp");
        }
        return null;
    }

    private List<Baris> semua() {
        return jdbc.query("select id, nomor_urut, nama, foto_path, suara, updated_at from " + KANDIDAT
                + " order by nomor_urut is null, nomor_urut, id", (rs, i) -> new Baris(rs.getLong("id"),
                rs.getObject("nomor_urut") == null ? null : rs.getInt("nomor_urut"), rs.getString("nama"), rs.getString("foto_path"),
                rs.getInt("suara"), rs.getTimestamp("updated_at")));
    }

    private Baris baris(long id) {
        List<Baris> l = jdbc.query("select id, nomor_urut, nama, foto_path, suara, updated_at from " + KANDIDAT + " where id = ?",
                (rs, i) -> new Baris(rs.getLong("id"), rs.getObject("nomor_urut") == null ? null : rs.getInt("nomor_urut"), rs.getString("nama"),
                        rs.getString("foto_path"), rs.getInt("suara"), rs.getTimestamp("updated_at")), id);
        if (l.isEmpty()) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "TIDAK_ADA", "Kandidat tidak ditemukan.");
        }
        return l.getFirst();
    }

    private void catat(Baris k, String aksi, String oleh) {
        jdbc.update("insert into " + LOG + " (kandidat_id, nama_kandidat, aksi, suara_setelah, oleh, created_at) values (?, ?, ?, ?, ?, now())",
                k == null ? null : k.id(), k == null ? null : k.label(), aksi, k == null ? null : k.suara(), oleh);
    }

    private void hapusFoto(String kunci) {
        try {
            BerkasS3.hapus(storage, kunci);
        } catch (RuntimeException e) {
            log.warn("Foto kandidat {} gagal dihapus: {}", kunci, e.getMessage());
        }
    }
}
