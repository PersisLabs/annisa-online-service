package id.or.persis.pemudi.annisaservice.service.muktamar13;

import id.or.persis.pemudi.annisaservice.dto.muktamar13.Muktamar13Dto;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.service.acara.AcaraService;
import id.or.persis.pemudi.annisaservice.service.publik.PenjagaPublik;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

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

/** Pendaftaran publik penggembira & tamu undangan Muktamar XIII serta e-tiket semua kelompok (port Muktamar13Penggembira/Undangan/TiketController). */
@Slf4j
@Service
@Transactional
public class PendaftaranMuktamar13Service {

    static final String PENGGEMBIRA = "t_muktamar13_penggembira";
    static final String UNDANGAN = "t_muktamar13_undangan";
    public static final String ANGGOTA = "ANGGOTA";
    public static final String SIMPATISAN = "SIMPATISAN";
    public static final String OTONOM = "OTONOM";
    public static final String UMUM = "UMUM";
    static final Pattern HP = Pattern.compile("^\\+?[0-9][0-9\\s\\-]{8,18}$");
    static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final JdbcTemplate jdbc;
    private final PenjagaPublik penjaga;
    private final TiketMuktamar13 tiket;
    private final NotifikasiMuktamar13 notifikasi;
    private final String waktu;
    private final String tempat;
    private final int kuota;

    public PendaftaranMuktamar13Service(JdbcTemplate jdbc, PenjagaPublik penjaga, TiketMuktamar13 tiket, NotifikasiMuktamar13 notifikasi,
                                        @Value("${annisa.muktamar13.waktu:}") String waktu, @Value("${annisa.muktamar13.tempat:}") String tempat,
                                        @Value("${annisa.muktamar13.kuota-penggembira:300}") int kuota) {
        this.jdbc = jdbc;
        this.penjaga = penjaga;
        this.tiket = tiket;
        this.notifikasi = notifikasi;
        this.waktu = waktu;
        this.tempat = tempat;
        this.kuota = kuota;
    }

    // ------------------------------------------------------------------ penggembira

    @Transactional(readOnly = true)
    public Muktamar13Dto.InfoPenggembira infoPenggembira(String ip) {
        penjaga.periksaCek(ip);
        int terisi = jumlah(PENGGEMBIRA, "");
        return new Muktamar13Dto.InfoPenggembira(waktu, tempat, kuota, terisi, Math.max(0, kuota - terisi));
    }

    @Transactional(readOnly = true)
    public Muktamar13Dto.CekAnggota cekAnggota(String npa, String ip) {
        penjaga.periksaCek(ip);
        String n = bersih(npa);
        if (n.isEmpty() || n.length() > 20) {
            throw salah("Masukkan NPA yang valid.");
        }
        Map<String, Object> a = anggota(n);
        boolean terdaftar = jumlah(PENGGEMBIRA, " where id_anggota = ?", a.get("id_anggota")) > 0;
        return new Muktamar13Dto.CekAnggota(teks(a.get("npa")), teks(a.get("nama_lengkap")), samarkanHp(teks(a.get("no_telpon"))),
                samarkanEmail(teks(a.get("email"))), teks(a.get("nama_pc")), teks(a.get("nama_pd")), teks(a.get("nama_pw")), terdaftar);
    }

    public Muktamar13Dto.Hasil daftarPenggembira(Muktamar13Dto.DaftarPenggembira req, String ip) {
        if (req == null) {
            throw salah("Data pendaftaran kosong.");
        }
        penjaga.periksaKirim(ip, req.captcha(), req.situs());
        if (sisaKuota() == 0) {
            throw kuotaPenuh();
        }
        String kategori = bersih(req.kategori()).toUpperCase(Locale.ROOT);
        Object[] data;
        NotifikasiMuktamar13.Pendaftar p;
        if (ANGGOTA.equals(kategori)) {
            if (bersih(req.npa()).isEmpty()) {
                throw salah("Silakan isi NPA.");
            }
            Map<String, Object> a = anggota(bersih(req.npa()));
            if (jumlah(PENGGEMBIRA, " where id_anggota = ?", a.get("id_anggota")) > 0) {
                throw sudah("NPA ini sudah terdaftar sebagai penggembira.");
            }
            data = new Object[]{ANGGOTA, a.get("id_anggota"), a.get("npa"), a.get("nama_lengkap"), a.get("no_telpon"), a.get("email"),
                    a.get("pw"), a.get("nama_pw"), a.get("pd"), a.get("nama_pd"), a.get("pc"), a.get("nama_pc")};
        } else if (SIMPATISAN.equals(kategori)) {
            data = simpatisan(req);
        } else {
            throw salah("Silakan pilih Anggota atau Simpatisan.");
        }
        String kode = tiket.buatKode(TiketMuktamar13.PENGGEMBIRA, PENGGEMBIRA);
        // Hitung ulang dengan kunci (seperti lockForUpdate di aplikasi lama) supaya kursi terakhir tidak terlampaui.
        Integer terisi = jdbc.queryForObject("select count(*) from " + PENGGEMBIRA + " for update", Integer.class);
        if (terisi != null && terisi >= kuota) {
            throw kuotaPenuh();
        }
        try {
            Object[] nilai = new Object[data.length + 1];
            nilai[0] = kode;
            System.arraycopy(data, 0, nilai, 1, data.length);
            jdbc.update("insert into " + PENGGEMBIRA + " (kode_tiket, kategori, id_anggota, npa, nama_lengkap, no_hp, email, kd_pw, nama_pw, "
                    + "kd_pd, nama_pd, kd_pc, nama_pc, created_at, updated_at) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, now(), now())", nilai);
        } catch (DuplicateKeyException e) {
            throw sudah(ANGGOTA.equals(kategori) ? "NPA ini sudah terdaftar sebagai penggembira." : "Nomor WhatsApp ini sudah terdaftar sebagai penggembira.");
        }
        p = new NotifikasiMuktamar13.Pendaftar(kode, teks(data[3]), ANGGOTA.equals(kategori) ? "Anggota" : "Simpatisan", teks(data[2]), null,
                teks(data[11]), teks(data[9]), teks(data[7]), teks(data[4]), teks(data[5]));
        log.info("Penggembira Muktamar XIII {} ({}, {})", kode, kategori, ip);
        setelahCommit(() -> notifikasi.penggembira(p));
        return new Muktamar13Dto.Hasil(kode, p.nama(), "Alhamdulillah, " + p.nama() + " terdaftar sebagai penggembira Muktamar XIII. "
                + "E-tiket dengan kode " + kode + " telah dikirim melalui Email & WhatsApp.");
    }

    private Object[] simpatisan(Muktamar13Dto.DaftarPenggembira req) {
        List<String> galat = new ArrayList<>();
        String nama = bersih(req.namaLengkap());
        String email = bersih(req.email());
        if (nama.isEmpty() || nama.length() > 255) {
            galat.add("Silakan isi nama lengkap.");
        }
        if (!HP.matcher(bersih(req.noHp())).matches()) {
            galat.add("Nomor WhatsApp tidak valid.");
        }
        if (!EMAIL.matcher(email).matches() || email.length() > 100) {
            galat.add("Format email tidak valid.");
        }
        String pw = bersih(req.kdPw());
        String pd = bersih(req.kdPd());
        String pc = bersih(req.kdPc());
        String namaPw = pw.isEmpty() ? null : nama("t_pw", "nama_pw", "kd_pw = ?", pw);
        String namaPd = null;
        String namaPc = null;
        if (namaPw == null) {
            galat.add("Silakan pilih PW.");
        } else if (pd.isEmpty()) {
            if (jumlah("t_pd", " where kd_pw = ?", pw) > 0) {
                galat.add("Silakan pilih PD.");
            }
        } else if ((namaPd = nama("t_pd", "nama_pd", "kd_pd = ? and kd_pw = ?", pd, pw)) == null) {
            galat.add("Silakan pilih PD.");
        } else if (pc.isEmpty()) {
            if (jumlah("t_pc", " where kd_pd = ?", pd) > 0) {
                galat.add("Silakan pilih PC.");
            }
        } else if ((namaPc = nama("t_pc", "nama_pc", "kd_pc = ? and kd_pd = ?", pc, pd)) == null) {
            galat.add("Silakan pilih PC.");
        }
        if (!galat.isEmpty()) {
            throw salah("Data belum valid: " + String.join(" ", galat));
        }
        String hp = normalisasiHp(req.noHp());
        if (jumlah(PENGGEMBIRA, " where kategori = 'SIMPATISAN' and no_hp = ?", hp) > 0) {
            throw sudah("Nomor WhatsApp ini sudah terdaftar sebagai penggembira.");
        }
        return new Object[]{SIMPATISAN, null, null, nama, hp, email, pw, namaPw, namaPd == null ? null : pd, namaPd, namaPc == null ? null : pc, namaPc};
    }

    private int sisaKuota() {
        return Math.max(0, kuota - jumlah(PENGGEMBIRA, ""));
    }

    private BusinessException kuotaPenuh() {
        return new BusinessException(HttpStatus.CONFLICT, "KUOTA_PENUH", "Mohon maaf, kuota penggembira (" + kuota
                + " orang) sudah terpenuhi. Pendaftaran penggembira ditutup.");
    }

    // ------------------------------------------------------------------ undangan

    public Muktamar13Dto.Hasil daftarUndangan(Muktamar13Dto.DaftarUndangan req, String ip) {
        if (req == null) {
            throw salah("Data pendaftaran kosong.");
        }
        penjaga.periksaKirim(ip, req.captcha(), req.situs());
        String kategori = bersih(req.kategori()).toUpperCase(Locale.ROOT);
        boolean otonom = OTONOM.equals(kategori);
        String npaNiat = bersih(req.npaNiat());
        String nama = bersih(req.namaLengkap());
        String delegasi = bersih(req.delegasi());
        String email = bersih(req.email());
        List<String> galat = new ArrayList<>();
        if (!otonom && !UMUM.equals(kategori)) {
            galat.add("Silakan pilih Otonom atau Umum.");
        }
        if (otonom && npaNiat.isEmpty() || npaNiat.length() > 30) {
            galat.add("Silakan isi NPA/NIAT.");
        }
        if (nama.isEmpty() || nama.length() > 255) {
            galat.add("Silakan isi nama lengkap.");
        }
        if (delegasi.isEmpty() || delegasi.length() > 150) {
            galat.add("Silakan isi delegasi.");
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
        if (jumlah(UNDANGAN, " where no_hp = ?", hp) > 0) {
            throw sudah("Nomor WhatsApp ini sudah terdaftar sebagai tamu undangan.");
        }
        String kode = tiket.buatKode(TiketMuktamar13.UNDANGAN, UNDANGAN);
        try {
            jdbc.update("insert into " + UNDANGAN + " (kode_tiket, kategori, npa_niat, nama_lengkap, delegasi, no_hp, email, created_at, updated_at) "
                    + "values (?, ?, ?, ?, ?, ?, ?, now(), now())", kode, kategori, otonom ? npaNiat : null, nama, delegasi, hp, email);
        } catch (DuplicateKeyException e) {
            throw sudah("Nomor WhatsApp ini sudah terdaftar sebagai tamu undangan.");
        }
        var p = new NotifikasiMuktamar13.Pendaftar(kode, nama, otonom ? "Otonom" : "Umum", otonom ? npaNiat : null, delegasi, null, null, null, hp, email);
        log.info("Undangan Muktamar XIII {} ({}, {})", kode, kategori, ip);
        setelahCommit(() -> notifikasi.undangan(p));
        return new Muktamar13Dto.Hasil(kode, nama, "Alhamdulillah, pendaftaran " + nama + " sebagai tamu undangan Muktamar XIII telah kami terima. "
                + "E-tiket dengan kode " + kode + " telah dikirim melalui Email & WhatsApp.");
    }

    // ------------------------------------------------------------------ e-tiket

    @Transactional(readOnly = true)
    public Muktamar13Dto.Tiket tiket(String kode, String ip) {
        penjaga.periksaCek(ip);
        String k = TiketMuktamar13.rapikan(kode);
        String prefix = k == null ? "" : k.substring(0, 2);
        List<Muktamar13Dto.Tiket> l = switch (prefix) {
            case TiketMuktamar13.PENGGEMBIRA -> jdbc.query("select * from " + PENGGEMBIRA + " where kode_tiket = ?", (rs, i) -> new Muktamar13Dto.Tiket(
                    k, "penggembira", ANGGOTA.equals(rs.getString("kategori")) ? "Anggota" : "Simpatisan", rs.getString("nama_lengkap"),
                    rs.getString("npa"), null, rs.getString("nama_pc"), rs.getString("nama_pd"), rs.getString("nama_pw"), waktu, tempat,
                    wib(rs.getTimestamp("checked_in_at")), tiket.urlCheckin(k), null, null, null, false, null, null), k);
            case TiketMuktamar13.UNDANGAN -> jdbc.query("select * from " + UNDANGAN + " where kode_tiket = ?", (rs, i) -> new Muktamar13Dto.Tiket(
                    k, "undangan", OTONOM.equals(rs.getString("kategori")) ? "Otonom" : "Umum", rs.getString("nama_lengkap"),
                    rs.getString("npa_niat"), rs.getString("delegasi"), null, null, null, waktu, tempat,
                    wib(rs.getTimestamp("checked_in_at")), tiket.urlCheckin(k), null, null, null, false, null, null), k);
            case TiketMuktamar13.PANITIA -> jdbc.query("select * from " + PanitiaMuktamar13Service.PANITIA + " where kode_tiket = ?", (rs, i) -> {
                boolean nonPemudi = PanitiaMuktamar13Service.NON_PEMUDI.equals(rs.getString("kategori"));
                return new Muktamar13Dto.Tiket(k, "panitia", PanitiaMuktamar13Service.labelKategori(rs.getString("kategori")),
                        rs.getString("nama_lengkap"), nonPemudi ? rs.getString("npa_niat") : rs.getString("npa"), null, rs.getString("nama_pc"),
                        rs.getString("nama_pd"), rs.getString("nama_pw"), waktu, tempat, wib(rs.getTimestamp("checked_in_at")), tiket.urlCheckin(k),
                        PanitiaMuktamar13Service.labelBagian(rs.getString("bagian")), null, null, true, null, null);
            }, k);
            case TiketMuktamar13.TASYKIL_LHK -> jdbc.query("select * from " + TasykilLhkMuktamar13Service.TASYKIL + " where kode_tiket = ?", (rs, i) ->
                    new Muktamar13Dto.Tiket(k, "tasykil-lhk", TasykilLhkMuktamar13Service.labelKategori(rs.getString("kategori")),
                            rs.getString("nama_lengkap"), rs.getString("npa"), null, rs.getString("nama_pc"), rs.getString("nama_pd"),
                            rs.getString("nama_pw"), waktu, tempat, wib(rs.getTimestamp("checked_in_at")), tiket.urlCheckin(k), null,
                            rs.getString("nama_lhk"), rs.getString("amanah"), false, null, null), k);
            case TiketMuktamar13.PESERTA, TiketMuktamar13.PENINJAU -> jdbc.query("select * from " + PesertaMuktamar13Service.PESERTA
                    + " where kode_tiket = ?", (rs, i) -> new Muktamar13Dto.Tiket(k, rs.getString("status"),
                    PesertaMuktamar13Service.labelStatus(rs.getString("status")), rs.getString("nama_lengkap"), rs.getString("npa"), null,
                    rs.getString("nama_pc"), rs.getString("nama_pd"), rs.getString("nama_pw"), waktu, tempat, wib(rs.getTimestamp("checked_in_at")),
                    tiket.urlCheckin(k), null, null, null, true, PesertaMuktamar13Service.labelKomisi(rs.getString("komisi")),
                    PesertaMuktamar13Service.labelUtusan(rs.getString("utusan"), rs.getString("nama_pw"), rs.getString("nama_pd"),
                            rs.getString("nama_pc"))), k);
            default -> List.of();
        };
        if (l.isEmpty()) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "TIKET_TIDAK_ADA", "Tiket tidak ditemukan. Mohon periksa kembali kode tiket.");
        }
        return l.getFirst();
    }

    // ------------------------------------------------------------------ bantuan

    Map<String, Object> anggota(String npa) {
        List<Map<String, Object>> l = jdbc.queryForList("select a.id_anggota, a.npa, a.nama_lengkap, a.no_telpon, a.email, a.pw, a.pd, a.pc, "
                + "pw.nama_pw, pd.nama_pd, pc.nama_pc from t_anggota a left join t_pw pw on pw.kd_pw = a.pw left join t_pd pd on pd.kd_pd = a.pd "
                + "left join t_pc pc on pc.kd_pc = a.pc where a.npa = ? and a.deleted_at is null", npa);
        if (l.isEmpty()) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "NPA_TIDAK_ADA", "NPA tidak ditemukan. Mohon periksa kembali NPA yang dimasukkan.");
        }
        return l.getFirst();
    }

    int jumlah(String tabel, String where, Object... args) {
        String sql = "select count(*) from " + tabel + where;
        Integer n = args.length == 0 ? jdbc.queryForObject(sql, Integer.class) : jdbc.queryForObject(sql, Integer.class, args);
        return n == null ? 0 : n;
    }

    private String nama(String tabel, String kolom, String where, Object... args) {
        List<String> l = jdbc.queryForList("select " + kolom + " from " + tabel + " where " + where, String.class, args);
        return l.isEmpty() ? null : l.getFirst();
    }

    /** Hanya angka, awalan 62 menjadi 0 (normalisasiNoHp aplikasi lama). */
    static String normalisasiHp(String hp) {
        String a = hp == null ? "" : hp.replaceAll("\\D+", "");
        if (a.isEmpty()) {
            return null;
        }
        return a.startsWith("62") ? "0" + a.substring(2) : a;
    }

    static String samarkanHp(String hp) {
        String h = hp == null ? "" : hp.replaceAll("\\s+", "");
        if (h.isEmpty()) {
            return null;
        }
        return h.length() <= 7 ? "*".repeat(h.length()) : h.substring(0, 4) + "*".repeat(h.length() - 7) + h.substring(h.length() - 3);
    }

    static String samarkanEmail(String email) {
        String e = email == null ? "" : email.strip();
        if (e.isEmpty()) {
            return null;
        }
        int at = e.indexOf('@');
        if (at < 0) {
            return "***";
        }
        String nama = e.substring(0, at);
        return nama.substring(0, Math.min(2, nama.length())) + "*".repeat(Math.max(3, nama.length() - 2)) + e.substring(at);
    }

    static String wib(Timestamp t) {
        return t == null ? null : AcaraService.formatWib(t.toInstant());
    }

    static String bersih(String s) {
        return s == null ? "" : s.strip();
    }

    static String teks(Object o) {
        return o == null ? null : o.toString();
    }

    static BusinessException salah(String pesan) {
        return new BusinessException(HttpStatus.BAD_REQUEST, "DATA_TIDAK_VALID", pesan);
    }

    static BusinessException sudah(String pesan) {
        return new BusinessException(HttpStatus.CONFLICT, "SUDAH_TERDAFTAR", pesan);
    }

    static void setelahCommit(Runnable r) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    r.run();
                }
            });
        } else {
            r.run();
        }
    }
}
