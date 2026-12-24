package id.or.persis.pemudi.annisaservice.service.muktamar13;

import id.or.persis.pemudi.annisaservice.dto.muktamar13.Muktamar13Dto;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.service.anggota.StorageService;
import id.or.persis.pemudi.annisaservice.service.berkas.BerkasS3;
import id.or.persis.pemudi.annisaservice.service.berkas.FotoProfil;
import id.or.persis.pemudi.annisaservice.service.publik.PenjagaPublik;
import id.or.persis.pemudi.annisaservice.util.Akses;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static id.or.persis.pemudi.annisaservice.service.muktamar13.PendaftaranMuktamar13Service.EMAIL;
import static id.or.persis.pemudi.annisaservice.service.muktamar13.PendaftaranMuktamar13Service.HP;
import static id.or.persis.pemudi.annisaservice.service.muktamar13.PendaftaranMuktamar13Service.bersih;
import static id.or.persis.pemudi.annisaservice.service.muktamar13.PendaftaranMuktamar13Service.normalisasiHp;
import static id.or.persis.pemudi.annisaservice.service.muktamar13.PendaftaranMuktamar13Service.salah;
import static id.or.persis.pemudi.annisaservice.service.muktamar13.PendaftaranMuktamar13Service.samarkanEmail;
import static id.or.persis.pemudi.annisaservice.service.muktamar13.PendaftaranMuktamar13Service.samarkanHp;
import static id.or.persis.pemudi.annisaservice.service.muktamar13.PendaftaranMuktamar13Service.setelahCommit;
import static id.or.persis.pemudi.annisaservice.service.muktamar13.PendaftaranMuktamar13Service.sudah;
import static id.or.persis.pemudi.annisaservice.service.muktamar13.PendaftaranMuktamar13Service.teks;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 09.58
 */

/** Panitia Muktamar XIII: pendaftaran publik (Pemudi lewat NPA / Non-Pemudi dengan foto), name tag, dan data admin (port Muktamar13Panitia*Controller). */
@Slf4j
@Service
@Transactional
public class PanitiaMuktamar13Service {

    static final String PANITIA = "t_muktamar13_panitia";
    public static final String ANGGOTA = "ANGGOTA";
    public static final String SIMPATISAN = "SIMPATISAN";
    public static final String NON_PEMUDI = "NON_PEMUDI";
    static final String FOLDER_FOTO = "images/muktamar13/panitia/";
    static final int MAKS_FOTO = 5 * 1024 * 1024;

    /** Bagian yang bisa dipilih (urutan sesuai SK panitia). */
    public static final Map<String, String> BAGIAN = new LinkedHashMap<>();
    /** Bagian lama: tidak bisa dipilih lagi, tetapi data lama tetap berlabel. */
    static final Map<String, String> BAGIAN_LAMA = new LinkedHashMap<>();

    static {
        String[][] b = {{"PENASEHAT", "Penasehat"}, {"PENANGGUNG_JAWAB", "Penanggung Jawab"}, {"STEERING_COMMITTEE", "Steering Committee"},
                {"KETUA_OC", "Ketua OC"}, {"SEKRETARIS_OC", "Sekretaris OC"}, {"BENDAHARA", "Bendahara"}, {"SEKRETARIAT", "Kesekretariatan"},
                {"ACARA", "Acara"}, {"AKOMODASI", "Akomodasi"}, {"DANA_USAHA", "Dana Usaha"}, {"PUBDOK", "Publikasi"}, {"KONSUMSI", "Konsumsi"},
                {"BAZZAR", "Bazzar"}, {"PERSIS_LAB", "PERSIS Labs"}, {"PERSIS_TV", "PERSIS TV"}, {"BRIGADE", "Brigade"}, {"BRIGADIS", "Brigadis"},
                {"KESEHATAN", "Petugas Kesehatan"}};
        for (String[] x : b) {
            BAGIAN.put(x[0], x[1]);
        }
        String[][] l = {{"PERSIDANGAN", "Persidangan"}, {"REGISTRASI", "Registrasi & Penerimaan Tamu"}, {"PERLENGKAPAN", "Perlengkapan"},
                {"HUMAS", "Hubungan Masyarakat"}, {"KEAMANAN", "Keamanan"}};
        for (String[] x : l) {
            BAGIAN_LAMA.put(x[0], x[1]);
        }
    }

    private static final DateTimeFormatter TANGGAL = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm", Locale.forLanguageTag("id"))
            .withZone(ZoneId.of("Asia/Jakarta"));

    private final JdbcTemplate jdbc;
    private final PenjagaPublik penjaga;
    private final TiketMuktamar13 tiket;
    private final NotifikasiMuktamar13 notifikasi;
    private final PendaftaranMuktamar13Service pendaftaran;
    private final StorageService storage;
    private final String waktu;
    private final String tempat;

    public PanitiaMuktamar13Service(JdbcTemplate jdbc, PenjagaPublik penjaga, TiketMuktamar13 tiket, NotifikasiMuktamar13 notifikasi,
                                    PendaftaranMuktamar13Service pendaftaran, StorageService storage,
                                    @Value("${annisa.muktamar13.waktu:}") String waktu, @Value("${annisa.muktamar13.tempat:}") String tempat) {
        this.jdbc = jdbc;
        this.penjaga = penjaga;
        this.tiket = tiket;
        this.notifikasi = notifikasi;
        this.pendaftaran = pendaftaran;
        this.storage = storage;
        this.waktu = waktu;
        this.tempat = tempat;
    }

    public static String labelBagian(String kode) {
        return kode == null ? "-" : BAGIAN.getOrDefault(kode, BAGIAN_LAMA.getOrDefault(kode, "-"));
    }

    public static String labelKategori(String kategori) {
        return ANGGOTA.equals(kategori) ? "Pemudi" : NON_PEMUDI.equals(kategori) ? "Non-Pemudi" : "Simpatisan";
    }

    // ------------------------------------------------------------------ publik

    @Transactional(readOnly = true)
    public Muktamar13Dto.InfoPanitia info(String ip) {
        penjaga.periksaCek(ip);
        return new Muktamar13Dto.InfoPanitia(waktu, tempat, BAGIAN.entrySet().stream().map(e -> new Muktamar13Dto.Opsi(e.getKey(), e.getValue())).toList());
    }

    @Transactional(readOnly = true)
    public Muktamar13Dto.CekAnggota cekAnggota(String npa, String ip) {
        penjaga.periksaCek(ip);
        String n = bersih(npa);
        if (n.isEmpty() || n.length() > 20) {
            throw salah("Masukkan NPA yang valid.");
        }
        Map<String, Object> a = pendaftaran.anggota(n);
        boolean terdaftar = pendaftaran.jumlah(PANITIA, " where id_anggota = ?", a.get("id_anggota")) > 0;
        return new Muktamar13Dto.CekAnggota(teks(a.get("npa")), teks(a.get("nama_lengkap")), samarkanHp(teks(a.get("no_telpon"))),
                samarkanEmail(teks(a.get("email"))), teks(a.get("nama_pc")), teks(a.get("nama_pd")), teks(a.get("nama_pw")), terdaftar);
    }

    /** foto: isi berkas unggahan (wajib untuk Non-Pemudi), boleh null untuk Pemudi. */
    public Muktamar13Dto.Hasil daftar(Muktamar13Dto.DaftarPanitia req, byte[] foto, String ip) {
        if (req == null) {
            throw salah("Data pendaftaran kosong.");
        }
        penjaga.periksaKirim(ip, req.captcha(), req.situs());
        String kategori = bersih(req.kategori()).toUpperCase(Locale.ROOT);
        if (kategori.isEmpty()) {
            kategori = ANGGOTA;
        }
        if (!ANGGOTA.equals(kategori) && !NON_PEMUDI.equals(kategori)) {
            throw salah("Silakan pilih Pemudi atau Non-Pemudi.");
        }
        String bagian = bersih(req.bagian()).toUpperCase(Locale.ROOT);
        if (bagian.isEmpty()) {
            throw salah("Silakan pilih bagian kepanitiaan.");
        }
        if (!BAGIAN.containsKey(bagian)) {
            throw salah("Bagian kepanitiaan tidak valid.");
        }
        boolean nonPemudi = NON_PEMUDI.equals(kategori);
        String kode = tiket.buatKode(TiketMuktamar13.PANITIA, PANITIA);
        NotifikasiMuktamar13.Pendaftar p;
        String kunciFoto = null;
        if (nonPemudi) {
            String nama = bersih(req.namaLengkap());
            String npaNiat = bersih(req.npaNiat());
            String email = bersih(req.email());
            List<String> galat = new ArrayList<>();
            if (nama.isEmpty() || nama.length() > 255) {
                galat.add("Silakan isi nama lengkap.");
            }
            if (npaNiat.isEmpty() || npaNiat.length() > 30) {
                galat.add("Silakan isi NPA/NIAT.");
            }
            if (!EMAIL.matcher(email).matches() || email.length() > 100) {
                galat.add("Format email tidak valid.");
            }
            if (!HP.matcher(bersih(req.noHp())).matches()) {
                galat.add("Nomor WhatsApp tidak valid.");
            }
            if (foto == null || foto.length == 0) {
                galat.add("Silakan unggah foto.");
            } else if (foto.length > MAKS_FOTO) {
                galat.add("Ukuran foto maksimal 5 MB.");
            }
            if (!galat.isEmpty()) {
                throw salah("Data belum valid: " + String.join(" ", galat));
            }
            String hp = normalisasiHp(req.noHp());
            if (pendaftaran.jumlah(PANITIA, " where kategori = 'NON_PEMUDI' and no_hp = ?", hp) > 0) {
                throw sudah("Nomor WhatsApp ini sudah terdaftar sebagai panitia.");
            }
            // Foto dinormalisasi ke 900×1200 JPEG supaya tajam di name tag cetak.
            byte[] isi = FotoProfil.olah(foto);
            kunciFoto = FOLDER_FOTO + UUID.randomUUID() + ".jpg";
            BerkasS3.simpan(storage, kunciFoto, isi, "image/jpeg");
            try {
                jdbc.update("insert into " + PANITIA + " (kode_tiket, kategori, npa_niat, nama_lengkap, no_hp, email, foto, bagian, hak_suara, "
                        + "created_at, updated_at) values (?, ?, ?, ?, ?, ?, ?, ?, 0, now(), now())", kode, NON_PEMUDI, npaNiat, nama, hp, email,
                        kunciFoto, bagian);
            } catch (RuntimeException e) {
                hapusFoto(kunciFoto);
                throw e;
            }
            p = new NotifikasiMuktamar13.Pendaftar(kode, nama, "Non-Pemudi", npaNiat, null, null, null, null, hp, email);
        } else {
            if (bersih(req.npa()).isEmpty()) {
                throw salah("Silakan isi NPA.");
            }
            Map<String, Object> a = pendaftaran.anggota(bersih(req.npa()));
            if (pendaftaran.jumlah(PANITIA, " where id_anggota = ?", a.get("id_anggota")) > 0) {
                throw sudah("NPA ini sudah terdaftar sebagai panitia.");
            }
            try {
                jdbc.update("insert into " + PANITIA + " (kode_tiket, kategori, id_anggota, npa, nama_lengkap, no_hp, email, kd_pw, nama_pw, "
                                + "kd_pd, nama_pd, kd_pc, nama_pc, bagian, hak_suara, created_at, updated_at) "
                                + "values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0, now(), now())", kode, ANGGOTA, a.get("id_anggota"), a.get("npa"),
                        a.get("nama_lengkap"), a.get("no_telpon"), a.get("email"), a.get("pw"), a.get("nama_pw"), a.get("pd"), a.get("nama_pd"),
                        a.get("pc"), a.get("nama_pc"), bagian);
            } catch (DuplicateKeyException e) {
                throw sudah("NPA ini sudah terdaftar sebagai panitia.");
            }
            p = new NotifikasiMuktamar13.Pendaftar(kode, teks(a.get("nama_lengkap")), "Pemudi", teks(a.get("npa")), null, teks(a.get("nama_pc")),
                    teks(a.get("nama_pd")), teks(a.get("nama_pw")), teks(a.get("no_telpon")), teks(a.get("email")));
        }
        String labelBagian = labelBagian(bagian);
        log.info("Panitia Muktamar XIII {} ({}, {}, {})", kode, kategori, bagian, ip);
        setelahCommit(() -> notifikasi.panitia(p, labelBagian, nonPemudi ? "NPA/NIAT" : "NPA"));
        return new Muktamar13Dto.Hasil(kode, p.nama(), "Alhamdulillah, " + p.nama() + " terdaftar sebagai panitia Muktamar XIII (" + labelBagian
                + "). E-tiket & name tag dengan kode " + kode + " telah dikirim melalui Email & WhatsApp.");
    }

    /** Name tag publik dari halaman e-tiket (hanya kode panitia; peserta menyusul di modul peserta). */
    @Transactional(readOnly = true)
    public BerkasS3.Unduhan kartu(String kode, String ip) {
        penjaga.periksaCek(ip);
        String k = TiketMuktamar13.rapikan(kode);
        List<Map<String, Object>> l = k == null || !k.startsWith(TiketMuktamar13.PANITIA) ? List.of() : baris(" where p.kode_tiket = ?", k);
        if (l.isEmpty()) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "TIKET_TIDAK_ADA", "Tiket tidak ditemukan. Mohon periksa kembali kode tiket.");
        }
        return new BerkasS3.Unduhan("kartu-panitia-muktamar13-" + k + ".pdf", "application/pdf", NameTagMuktamar13Pdf.buat(List.of(kartu(l.getFirst()))));
    }

    // ------------------------------------------------------------------ admin

    @Transactional(readOnly = true)
    public List<Muktamar13Dto.Panitia> daftarAdmin(Jwt jwt) {
        Akses.wajib(jwt, "muktamar13.read");
        return jdbc.query("select * from " + PANITIA + " order by created_at desc, id desc", (rs, i) -> panitia(rs));
    }

    /** bagian: kode bagian; hadir: sudah / belum; kosong = semua. */
    @Transactional(readOnly = true)
    public byte[] ekspor(Jwt jwt, String bagian, String hadir) {
        Akses.wajib(jwt, "muktamar13.read");
        Filter f = filter(bagian, hadir);
        List<Object[]> baris = new ArrayList<>();
        int n = 1;
        for (var p : jdbc.query("select * from " + PANITIA + " p" + f.where() + " order by p.id", (rs, i) -> panitia(rs), f.args())) {
            baris.add(new Object[]{n++, p.labelBagian(), labelKategori(p.kategori()), p.npa() != null ? p.npa() : p.npaNiat() != null ? p.npaNiat() : "-",
                    p.nama(), p.noHp(), p.email(), p.pc(), p.pd(), p.pw(), p.kode(), p.checkedInAt() == null ? "Belum hadir" : tanggal(p.checkedInAt()),
                    tanggal(p.createdAt())});
        }
        return KelompokMuktamar13Service.xlsx("Panitia", new String[]{"No", "Bagian", "Kategori", "NPA / NPA-NIAT", "Nama Lengkap", "WhatsApp", "Email",
                "PC", "PD", "PW", "Kode Tiket", "Check-in", "Tanggal Daftar"}, baris);
    }

    @Transactional(readOnly = true)
    public BerkasS3.Unduhan nameTag(Jwt jwt, long id) {
        Akses.wajib(jwt, "muktamar13.read");
        List<Map<String, Object>> l = baris(" where p.id = ?", id);
        if (l.isEmpty()) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "TIDAK_ADA", "Data tidak ditemukan.");
        }
        Map<String, Object> r = l.getFirst();
        String slug = ((r.get("npa") == null ? "" : r.get("npa") + " ") + r.get("nama_lengkap")).toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
        return new BerkasS3.Unduhan("name-tag-" + slug + ".pdf", "application/pdf", NameTagMuktamar13Pdf.buat(List.of(kartu(r))));
    }

    /** Semua name tag (ikut filter): sampai 25 orang satu PDF, lebih dari itu ZIP berisi PDF per 25 orang. */
    @Transactional(readOnly = true)
    public BerkasS3.Unduhan nameTagSemua(Jwt jwt, String bagian, String hadir) {
        Akses.wajib(jwt, "muktamar13.read");
        Filter f = filter(bagian, hadir);
        String where = (f.where().isEmpty() ? " where " : f.where() + " and ") + "p.kode_tiket is not null";
        List<Map<String, Object>> semua = jdbc.queryForList(SELECT_KARTU + where + " order by p.bagian, p.nama_lengkap", f.args());
        if (semua.isEmpty()) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "TIDAK_ADA", "Belum ada panitia.");
        }
        String dasar = "name-tag-panitia-muktamar13" + (f.bagian() == null ? "" : "-" + f.bagian().toLowerCase(Locale.ROOT))
                + (f.hadir() == null ? "" : "-" + f.hadir() + "-hadir");
        if (semua.size() <= NameTagMuktamar13Pdf.PER_PDF) {
            return new BerkasS3.Unduhan(dasar + ".pdf", "application/pdf", NameTagMuktamar13Pdf.buat(semua.stream().map(this::kartu).toList()));
        }
        int lebarNomor = String.valueOf(semua.size()).length();
        try (ByteArrayOutputStream out = new ByteArrayOutputStream(); ZipOutputStream zip = new ZipOutputStream(out)) {
            for (int dari = 0; dari < semua.size(); dari += NameTagMuktamar13Pdf.PER_PDF) {
                List<Map<String, Object>> kelompok = semua.subList(dari, Math.min(semua.size(), dari + NameTagMuktamar13Pdf.PER_PDF));
                String nama = "name-tag-" + nol(dari + 1, lebarNomor) + "-" + nol(dari + kelompok.size(), lebarNomor) + ".pdf";
                zip.putNextEntry(new ZipEntry(nama));
                zip.write(NameTagMuktamar13Pdf.buat(kelompok.stream().map(this::kartu).toList()));
                zip.closeEntry();
            }
            zip.finish();
            return new BerkasS3.Unduhan(dasar + ".zip", "application/zip", out.toByteArray());
        } catch (IOException e) {
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "NAME_TAG_GAGAL", "Name tag gagal dibuat.");
        }
    }

    /** Hapus panitia; foto unggahan Non-Pemudi ikut dihapus dari S3 (foto profil anggota tidak disentuh). */
    public void hapus(Jwt jwt, long id) {
        Akses.wajib(jwt, "muktamar13.delete");
        List<String> foto = jdbc.queryForList("select foto from " + PANITIA + " where id = ?", String.class, id);
        if (foto.isEmpty() || jdbc.update("delete from " + PANITIA + " where id = ?", id) == 0) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "TIDAK_ADA", "Data tidak ditemukan.");
        }
        String kunci = foto.getFirst();
        if (kunci != null && !kunci.isBlank()) {
            setelahCommit(() -> hapusFoto(kunci));
        }
    }

    // ------------------------------------------------------------------ bantuan

    private static final String SELECT_KARTU = "select p.*, a.foto as foto_anggota from " + PANITIA + " p left join t_anggota a on a.id_anggota = p.id_anggota";

    private List<Map<String, Object>> baris(String where, Object... args) {
        return jdbc.queryForList(SELECT_KARTU + where, args);
    }

    private NameTagMuktamar13Pdf.Kartu kartu(Map<String, Object> r) {
        String kode = teks(r.get("kode_tiket"));
        return new NameTagMuktamar13Pdf.Kartu(NameTagMuktamar13Pdf.Jenis.PANITIA, kode, teks(r.get("nama_lengkap")), teks(r.get("npa")),
                labelBagian(teks(r.get("bagian"))), foto(teks(r.get("foto")), teks(r.get("foto_anggota"))), tiket.urlCheckin(kode));
    }

    /** Foto unggahan Non-Pemudi didahulukan, selain itu foto profil anggota; gagal diambil = null (diganti inisial). */
    private byte[] foto(String fotoPanitia, String fotoAnggota) {
        String kunci = fotoPanitia != null && !fotoPanitia.isBlank() ? fotoPanitia
                : fotoAnggota != null && !fotoAnggota.isBlank() && !"-".equals(fotoAnggota) && !"default.png".equals(fotoAnggota)
                ? "images/anggota/" + fotoAnggota : null;
        if (kunci == null) {
            return null;
        }
        try {
            return storage.downloadFile(kunci);
        } catch (Exception e) {
            log.info("Foto name tag {} tidak dapat diambil: {}", kunci, e.getMessage());
            return null;
        }
    }

    private void hapusFoto(String kunci) {
        try {
            BerkasS3.hapus(storage, kunci);
        } catch (Exception e) {
            log.warn("Gagal menghapus foto panitia {}: {}", kunci, e.getMessage());
        }
    }

    private record Filter(String where, Object[] args, String bagian, String hadir) {
    }

    private static Filter filter(String bagian, String hadir) {
        String b = bagian == null ? "" : bagian.strip().toUpperCase(Locale.ROOT);
        String h = hadir == null ? "" : hadir.strip().toLowerCase(Locale.ROOT);
        List<String> syarat = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        String kodeBagian = BAGIAN.containsKey(b) || BAGIAN_LAMA.containsKey(b) ? b : null;
        if (kodeBagian != null) {
            syarat.add("p.bagian = ?");
            args.add(kodeBagian);
        }
        String kodeHadir = "sudah".equals(h) || "belum".equals(h) ? h : null;
        if ("sudah".equals(kodeHadir)) {
            syarat.add("p.checked_in_at is not null");
        } else if ("belum".equals(kodeHadir)) {
            syarat.add("p.checked_in_at is null");
        }
        return new Filter(syarat.isEmpty() ? "" : " where " + String.join(" and ", syarat), args.toArray(), kodeBagian, kodeHadir);
    }

    private static Muktamar13Dto.Panitia panitia(ResultSet rs) throws SQLException {
        String foto = rs.getString("foto");
        return new Muktamar13Dto.Panitia(rs.getLong("id"), rs.getString("kode_tiket"), rs.getString("kategori"), rs.getString("bagian"),
                labelBagian(rs.getString("bagian")), rs.getString("npa"), rs.getString("npa_niat"), rs.getString("nama_lengkap"), rs.getString("no_hp"),
                rs.getString("email"), rs.getString("nama_pc"), rs.getString("nama_pd"), rs.getString("nama_pw"), foto != null && !foto.isBlank(),
                iso(rs.getTimestamp("checked_in_at")), iso(rs.getTimestamp("created_at")));
    }

    static String iso(java.sql.Timestamp t) {
        return t == null ? null : t.toInstant().toString();
    }

    static String tanggal(String iso) {
        return iso == null ? null : TANGGAL.format(Instant.parse(iso));
    }

    private static String nol(int n, int lebar) {
        return String.format("%0" + lebar + "d", n);
    }
}
