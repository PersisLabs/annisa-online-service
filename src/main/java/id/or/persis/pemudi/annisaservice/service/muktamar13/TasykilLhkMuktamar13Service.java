package id.or.persis.pemudi.annisaservice.service.muktamar13;

import id.or.persis.pemudi.annisaservice.dto.muktamar13.Muktamar13Dto;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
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

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static id.or.persis.pemudi.annisaservice.service.muktamar13.PanitiaMuktamar13Service.iso;
import static id.or.persis.pemudi.annisaservice.service.muktamar13.PanitiaMuktamar13Service.tanggal;
import static id.or.persis.pemudi.annisaservice.service.muktamar13.PendaftaranMuktamar13Service.EMAIL;
import static id.or.persis.pemudi.annisaservice.service.muktamar13.PendaftaranMuktamar13Service.HP;
import static id.or.persis.pemudi.annisaservice.service.muktamar13.PendaftaranMuktamar13Service.bersih;
import static id.or.persis.pemudi.annisaservice.service.muktamar13.PendaftaranMuktamar13Service.normalisasiHp;
import static id.or.persis.pemudi.annisaservice.service.muktamar13.PendaftaranMuktamar13Service.salah;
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

/** Tasykil LHK Muktamar XIII: pendaftaran publik (anggota lewat NPA / alumni Pemudi) dengan kuota, dan data admin (port Muktamar13TasykilLhk*Controller). */
@Slf4j
@Service
@Transactional
public class TasykilLhkMuktamar13Service {

    static final String TASYKIL = "t_muktamar13_tasykil_lhk";
    public static final String ANGGOTA = "ANGGOTA";
    public static final String ALUMNI = "ALUMNI";
    public static final List<String> DAFTAR_LHK = List.of("HIPPI", "Tim Instruktur", "SPASI", "KOPCA", "Kompilasi", "Litbang");

    private final JdbcTemplate jdbc;
    private final PenjagaPublik penjaga;
    private final TiketMuktamar13 tiket;
    private final NotifikasiMuktamar13 notifikasi;
    private final PendaftaranMuktamar13Service pendaftaran;
    private final String waktu;
    private final String tempat;
    private final int kuota;

    public TasykilLhkMuktamar13Service(JdbcTemplate jdbc, PenjagaPublik penjaga, TiketMuktamar13 tiket, NotifikasiMuktamar13 notifikasi,
                                       PendaftaranMuktamar13Service pendaftaran,
                                       @Value("${annisa.muktamar13.waktu:}") String waktu, @Value("${annisa.muktamar13.tempat:}") String tempat,
                                       @Value("${annisa.muktamar13.kuota-tasykil-lhk:28}") int kuota) {
        this.jdbc = jdbc;
        this.penjaga = penjaga;
        this.tiket = tiket;
        this.notifikasi = notifikasi;
        this.pendaftaran = pendaftaran;
        this.waktu = waktu;
        this.tempat = tempat;
        this.kuota = kuota;
    }

    public static String labelKategori(String kategori) {
        return ANGGOTA.equals(kategori) ? "Anggota" : "Alumni Pemudi";
    }

    // ------------------------------------------------------------------ publik

    @Transactional(readOnly = true)
    public Muktamar13Dto.InfoTasykil info(String ip) {
        penjaga.periksaCek(ip);
        int terisi = pendaftaran.jumlah(TASYKIL, "");
        return new Muktamar13Dto.InfoTasykil(waktu, tempat, kuota, terisi, Math.max(0, kuota - terisi), DAFTAR_LHK);
    }

    /** Cek NPA; kontak tidak ditampilkan karena halaman ini publik. */
    @Transactional(readOnly = true)
    public Muktamar13Dto.CekAnggota cekAnggota(String npa, String ip) {
        penjaga.periksaCek(ip);
        String n = bersih(npa);
        if (n.isEmpty() || n.length() > 20) {
            throw salah("Masukkan NPA yang valid.");
        }
        Map<String, Object> a = pendaftaran.anggota(n);
        boolean terdaftar = pendaftaran.jumlah(TASYKIL, " where id_anggota = ?", a.get("id_anggota")) > 0;
        return new Muktamar13Dto.CekAnggota(teks(a.get("npa")), teks(a.get("nama_lengkap")), null, null, teks(a.get("nama_pc")),
                teks(a.get("nama_pd")), teks(a.get("nama_pw")), terdaftar);
    }

    public Muktamar13Dto.Hasil daftar(Muktamar13Dto.DaftarTasykil req, String ip) {
        if (req == null) {
            throw salah("Data pendaftaran kosong.");
        }
        penjaga.periksaKirim(ip, req.captcha(), req.situs());
        if (sisa() == 0) {
            throw kuotaPenuh();
        }
        String kategori = bersih(req.kategori()).toUpperCase(Locale.ROOT);
        String lhk = bersih(req.namaLhk());
        String amanah = bersih(req.amanah());
        String email = bersih(req.email());
        List<String> galat = new ArrayList<>();
        if (!ANGGOTA.equals(kategori) && !ALUMNI.equals(kategori)) {
            galat.add("Silakan pilih Anggota atau Alumni Pemudi.");
        }
        if (!DAFTAR_LHK.contains(lhk)) {
            galat.add(lhk.isEmpty() ? "Silakan pilih nama LHK." : "Pilihan LHK tidak valid.");
        }
        if (amanah.isEmpty()) {
            galat.add("Silakan isi amanah di LHK.");
        } else if (amanah.length() > 150) {
            galat.add("Amanah di LHK maksimal 150 karakter.");
        }
        if (!HP.matcher(bersih(req.noHp())).matches()) {
            galat.add("Nomor WhatsApp tidak valid.");
        }
        if (!EMAIL.matcher(email).matches() || email.length() > 100) {
            galat.add("Format email tidak valid.");
        }
        if (!galat.isEmpty()) {
            throw salah("Data belum valid: " + String.join(" ", galat));
        }
        String hp = normalisasiHp(req.noHp());
        Object idAnggota = null;
        String npa = null;
        String nama;
        String pw = null;
        String pd = null;
        String pc = null;
        if (ANGGOTA.equals(kategori)) {
            if (bersih(req.npa()).isEmpty()) {
                throw salah("Silakan isi NPA.");
            }
            Map<String, Object> a = pendaftaran.anggota(bersih(req.npa()));
            if (pendaftaran.jumlah(TASYKIL, " where id_anggota = ?", a.get("id_anggota")) > 0) {
                throw sudah("NPA ini sudah terdaftar sebagai Tasykil LHK.");
            }
            idAnggota = a.get("id_anggota");
            npa = teks(a.get("npa"));
            nama = teks(a.get("nama_lengkap"));
            pw = teks(a.get("nama_pw"));
            pd = teks(a.get("nama_pd"));
            pc = teks(a.get("nama_pc"));
        } else {
            nama = bersih(req.namaLengkap());
            if (nama.isEmpty() || nama.length() > 255) {
                throw salah("Silakan isi nama lengkap.");
            }
            if (pendaftaran.jumlah(TASYKIL, " where kategori = 'ALUMNI' and no_hp = ?", hp) > 0) {
                throw sudah("Nomor WhatsApp ini sudah terdaftar sebagai Tasykil LHK.");
            }
        }
        String kode = tiket.buatKode(TiketMuktamar13.TASYKIL_LHK, TASYKIL);
        // Hitung ulang dengan kunci agar pendaftaran bersamaan tidak melampaui kuota.
        Integer terisi = jdbc.queryForObject("select count(*) from " + TASYKIL + " for update", Integer.class);
        if (terisi != null && terisi >= kuota) {
            throw kuotaPenuh();
        }
        try {
            jdbc.update("insert into " + TASYKIL + " (kode_tiket, kategori, id_anggota, npa, nama_lengkap, nama_lhk, amanah, no_hp, email, nama_pw, "
                    + "nama_pd, nama_pc, created_at, updated_at) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, now(), now())", kode, kategori, idAnggota,
                    npa, nama, lhk, amanah, hp, email, pw, pd, pc);
        } catch (DuplicateKeyException e) {
            throw sudah("NPA ini sudah terdaftar sebagai Tasykil LHK.");
        }
        var p = new NotifikasiMuktamar13.Pendaftar(kode, nama, labelKategori(kategori), npa, null, pc, pd, pw, hp, email);
        log.info("Tasykil LHK Muktamar XIII {} ({}, {}, {})", kode, kategori, lhk, ip);
        setelahCommit(() -> notifikasi.tasykilLhk(p, lhk, amanah));
        return new Muktamar13Dto.Hasil(kode, nama, "Alhamdulillah, " + nama + " terdaftar sebagai Tasykil LHK " + lhk + " Muktamar XIII. "
                + "E-tiket dengan kode " + kode + " telah dikirim melalui Email & WhatsApp.");
    }

    private int sisa() {
        return Math.max(0, kuota - pendaftaran.jumlah(TASYKIL, ""));
    }

    private BusinessException kuotaPenuh() {
        return new BusinessException(HttpStatus.CONFLICT, "KUOTA_PENUH", "Mohon maaf, kuota Tasykil LHK (" + kuota
                + " orang) sudah terpenuhi. Pendaftaran Tasykil LHK ditutup.");
    }

    // ------------------------------------------------------------------ admin

    @Transactional(readOnly = true)
    public List<Muktamar13Dto.TasykilLhk> daftarAdmin(Jwt jwt) {
        Akses.wajib(jwt, "muktamar13.read");
        return jdbc.query("select * from " + TASYKIL + " order by created_at desc, id desc", (rs, i) -> tasykil(rs));
    }

    /** kategori: ANGGOTA / ALUMNI; lhk: salah satu DAFTAR_LHK; kosong = semua. */
    @Transactional(readOnly = true)
    public byte[] ekspor(Jwt jwt, String kategori, String lhk) {
        Akses.wajib(jwt, "muktamar13.read");
        String k = kategori == null ? "" : kategori.strip().toUpperCase(Locale.ROOT);
        String l = lhk == null ? "" : lhk.strip();
        List<String> syarat = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        if (ANGGOTA.equals(k) || ALUMNI.equals(k)) {
            syarat.add("kategori = ?");
            args.add(k);
        }
        if (DAFTAR_LHK.contains(l)) {
            syarat.add("nama_lhk = ?");
            args.add(l);
        }
        String where = syarat.isEmpty() ? "" : " where " + String.join(" and ", syarat);
        List<Object[]> baris = new ArrayList<>();
        int n = 1;
        for (var t : jdbc.query("select * from " + TASYKIL + where + " order by id", (rs, i) -> tasykil(rs), args.toArray())) {
            baris.add(new Object[]{n++, t.kode(), labelKategori(t.kategori()), t.npa() == null ? "-" : t.npa(), t.nama(), t.lhk(), t.amanah(),
                    t.noHp(), t.email(), t.pc(), t.pd(), t.pw(), t.checkedInAt() == null ? "-" : tanggal(t.checkedInAt()), tanggal(t.createdAt())});
        }
        return KelompokMuktamar13Service.xlsx("Tasykil LHK", new String[]{"No", "Kode Tiket", "Kategori", "NPA", "Nama Lengkap", "LHK", "Amanah",
                "WhatsApp", "Email", "PC", "PD", "PW", "Check-In", "Tanggal Daftar"}, baris);
    }

    public void hapus(Jwt jwt, long id) {
        Akses.wajib(jwt, "muktamar13.delete");
        if (jdbc.update("delete from " + TASYKIL + " where id = ?", id) == 0) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "TIDAK_ADA", "Data tidak ditemukan.");
        }
    }

    private static Muktamar13Dto.TasykilLhk tasykil(ResultSet rs) throws SQLException {
        return new Muktamar13Dto.TasykilLhk(rs.getLong("id"), rs.getString("kode_tiket"), rs.getString("kategori"), rs.getString("npa"),
                rs.getString("nama_lengkap"), rs.getString("nama_lhk"), rs.getString("amanah"), rs.getString("no_hp"), rs.getString("email"),
                rs.getString("nama_pc"), rs.getString("nama_pd"), rs.getString("nama_pw"), iso(rs.getTimestamp("checked_in_at")),
                iso(rs.getTimestamp("created_at")));
    }
}
