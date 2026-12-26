package id.or.persis.pemudi.annisaservice.service.infaq;

import id.or.persis.pemudi.annisaservice.dto.auth.CakupanWilayah;
import id.or.persis.pemudi.annisaservice.dto.infaq.PembayaranInfaqDto;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.request.infaq.CatatPembayaranRequest;
import id.or.persis.pemudi.annisaservice.service.anggota.CakupanAnggota;
import id.or.persis.pemudi.annisaservice.service.anggota.StorageService;
import id.or.persis.pemudi.annisaservice.service.berkas.BerkasS3;
import id.or.persis.pemudi.annisaservice.service.infaq.InfaqService.DataAnggota;
import id.or.persis.pemudi.annisaservice.service.infaq.KalkulatorInfaq.Bulan;
import id.or.persis.pemudi.annisaservice.util.Akses;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.io.IOException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 26/12/26
 * Time: 13.58
 */
/**
 * Pencatatan & pembatalan pembayaran infaq. Pembayaran dialokasikan ke bulan wajib tertua yang belum terbayar;
 * nominal dihitung server dari tarif tiap bulan. Tidak ada edit/hapus: koreksi lewat pembatalan beralasan.
 */
@Log4j2
@Service
@RequiredArgsConstructor
public class PembayaranInfaqService {

    static final String IZIN_CATAT = "infaq.create";
    static final String IZIN_BATAL = "infaq.cancel";
    static final LocalDate TANGGAL_PALING_AWAL = LocalDate.of(2026, 1, 1);
    static final Set<String> METODE = Set.of("TUNAI", "TRANSFER");
    static final String IZIN_VERIFIKASI = "infaq.verify";
    static final long MAKS_BUKTI = 5L * 1024 * 1024;
    static final int MAKS_MENUNGGU_ANGGOTA = 3;
    static final Map<String, String> TIPE_BUKTI = Map.of("image/jpeg", "jpg", "image/png", "png", "application/pdf", "pdf");

    private final JdbcTemplate jdbc;
    private final InfaqService infaqService;
    private final CakupanAnggota cakupanAnggota;
    private final AuditInfaq audit;
    private final StorageService storage;
    private final NotifikasiInfaq notifikasi;

    @Transactional
    public PembayaranInfaqDto catat(Jwt jwt, CatatPembayaranRequest req, String ip) {
        Akses.wajib(jwt, IZIN_CATAT);
        String metode = req.metode().trim().toUpperCase(Locale.ROOT);
        if (!METODE.contains(metode)) {
            throw salah(HttpStatus.BAD_REQUEST, "METODE_TIDAK_VALID", "Metode pembayaran harus TUNAI atau TRANSFER.");
        }
        DataAnggota a = infaqService.cariAnggota(req.npa().trim());
        infaqService.wajibDalamCakupan(jwt, a);
        long id = simpan(a, req.jumlahBulan(), req.tanggalBayar(), metode, req.catatan(), req.jumlahDiharapkan(), "BENDAHARA",
                jwt.getSubject(), ip);
        return ambil(id);
    }

    /**
     * Konfirmasi transfer oleh anggota sendiri (tanpa izin khusus): bukti wajib, tersimpan sebagai sumber ANGGOTA
     * dan menunggu verifikasi bendahara.
     */
    @Transactional
    public PembayaranInfaqDto ajukanSaya(Jwt jwt, int jumlahBulan, LocalDate tanggalBayar, String catatan, Long jumlahDiharapkan,
                                         MultipartFile bukti, String ip) {
        if (jumlahBulan < 1 || jumlahBulan > 24) {
            throw salah(HttpStatus.BAD_REQUEST, "JUMLAH_BULAN_TIDAK_VALID", "Jumlah bulan 1 sampai 24.");
        }
        if (tanggalBayar == null) {
            throw salah(HttpStatus.BAD_REQUEST, "TANGGAL_TIDAK_VALID", "Tanggal transfer wajib diisi.");
        }
        if (catatan != null && catatan.length() > 255) {
            throw salah(HttpStatus.BAD_REQUEST, "CATATAN_TERLALU_PANJANG", "Catatan maksimal 255 karakter.");
        }
        Berkas b = bacaBukti(bukti);
        DataAnggota a = infaqService.cariAnggota(jwt.getSubject());
        Integer menunggu = jdbc.queryForObject("select count(*) from t_infaq_pembayaran where id_anggota = ? and sumber = 'ANGGOTA'"
                + " and status = 'MENUNGGU'", Integer.class, a.id());
        if (menunggu != null && menunggu >= MAKS_MENUNGGU_ANGGOTA) {
            throw salah(HttpStatus.CONFLICT, "TERLALU_BANYAK_MENUNGGU",
                    "Masih ada " + menunggu + " konfirmasi yang menunggu verifikasi. Tunggu diperiksa bendahara terlebih dahulu.");
        }
        long id = simpan(a, jumlahBulan, tanggalBayar, "TRANSFER", catatan, jumlahDiharapkan, "ANGGOTA", jwt.getSubject(), ip);
        pasangBukti(id, null, b, jwt.getSubject(), ip);
        PembayaranInfaqDto hasil = ambil(id);
        if (notifikasi.aktif()) {
            notifikasi.konfirmasiBaru(bendahara(a), hasil);
        }
        return hasil;
    }

    /** Bendahara aktif yang wilayahnya mencakup anggota: PP semua, PW/PD/PC sesuai wilayah akunnya (rantai PC → PD → PW). */
    List<NotifikasiInfaq.Penerima> bendahara(DataAnggota anggota) {
        return jdbc.query("""
                select distinct a.npa, a.nama_lengkap, a.no_telpon, coalesce(nullif(l.email, ''), a.email) as email
                from t_role_user ru
                join t_role r on r.id_role = ru.role_id and r.deleted = 0
                join t_login l on l.id_login = ru.user_id and l.status_aktif = 1
                join t_anggota a on a.npa = l.npa and a.deleted_at is null
                left join t_pc c on c.kd_pc = a.pc left join t_pd d on d.kd_pd = c.kd_pd
                where a.npa <> ? and (r.name = 'bendahara_pp' or (r.name = 'bendahara_pw' and d.kd_pw = ?)
                   or (r.name = 'bendahara_pd' and c.kd_pd = ?) or (r.name = 'bendahara_pc' and a.pc = ?))""",
                (rs, i) -> new NotifikasiInfaq.Penerima(rs.getString("nama_lengkap"), rs.getString("no_telpon"), rs.getString("email")),
                anggota.npa(), nol(anggota.kdPw()), nol(anggota.kdPd()), nol(anggota.kdPc()));
    }

    private static String nol(String s) {
        return s == null || s.isBlank() ? "\u0000" : s;
    }

    /** Anggota membatalkan konfirmasinya sendiri selama masih menunggu verifikasi. */
    @Transactional
    public PembayaranInfaqDto batalSaya(Jwt jwt, long id, String alasan, String ip) {
        PembayaranInfaqDto p = ambil(id);
        if (!p.npa().equalsIgnoreCase(jwt.getSubject()) || !"ANGGOTA".equals(p.sumber())) {
            throw salah(HttpStatus.FORBIDDEN, "BUKAN_PENGAJUAN_SENDIRI", "Hanya konfirmasi transfer milik Anda sendiri yang bisa dibatalkan.");
        }
        if (!"MENUNGGU".equals(p.status())) {
            throw salah(HttpStatus.CONFLICT, "STATUS_TIDAK_VALID", "Konfirmasi yang sudah diperiksa bendahara tidak bisa dibatalkan.");
        }
        String a = alasan.trim();
        int n = jdbc.update("update t_infaq_pembayaran set status = 'DIBATALKAN', dibatalkan_oleh = ?, dibatalkan_pada = now(), alasan = ?"
                + " where id = ? and status = 'MENUNGGU'", jwt.getSubject(), a, id);
        if (n == 0) {
            throw salah(HttpStatus.CONFLICT, "STATUS_BERUBAH", "Konfirmasi baru saja diperiksa bendahara. Muat ulang data.");
        }
        jdbc.update("update t_infaq_alokasi set aktif = 0 where id_pembayaran = ?", id);
        audit.catat("PEMBAYARAN", id, "BATAL", Map.of("status", p.status()), Map.of("status", "DIBATALKAN", "alasan", a),
                jwt.getSubject(), ip);
        return ambil(id);
    }

    /** Validasi tanggal, pilih bulan FIFO, simpan pembayaran + alokasi + audit. Mengembalikan id pembayaran. */
    private long simpan(DataAnggota a, int jumlahBulan, LocalDate tanggalBayar, String metode, String catatanMentah,
                        Long jumlahDiharapkan, String sumber, String oleh, String ip) {
        LocalDate hariIni = LocalDate.now(AturanInfaq.WIB);
        if (tanggalBayar.isAfter(hariIni) || tanggalBayar.isBefore(TANGGAL_PALING_AWAL)) {
            throw salah(HttpStatus.BAD_REQUEST, "TANGGAL_TIDAK_VALID", "Tanggal bayar tidak boleh di masa depan atau sebelum 2026.");
        }
        // Kunci baris anggota agar dua pencatatan bersamaan tidak memilih bulan yang sama.
        jdbc.queryForList("select id_anggota from t_anggota where id_anggota = ? for update", a.id());

        YearMonth bulanIni = AturanInfaq.bulanIni();
        YearMonth batas = bulanIni.plusMonths(InfaqService.MAKS_BULAN_DI_MUKA);
        List<Bulan> wajib = KalkulatorInfaq.kewajiban(YearMonth.from(a.mulai()), batas,
                InfaqService.keJeda(infaqService.jedaDto(a.id())), infaqService.tarifKalkulator());
        List<Bulan> dipilih = KalkulatorInfaq.pilihUntukBayar(wajib, infaqService.alokasi(a.id()).keySet(), jumlahBulan);
        if (dipilih.isEmpty()) {
            throw salah(HttpStatus.CONFLICT, "TIDAK_ADA_TAGIHAN",
                    "Tidak ada bulan yang bisa dibayar sampai " + batas + " (sudah terbayar atau sedang tidak wajib infaq).");
        }
        if (dipilih.size() < jumlahBulan) {
            throw salah(HttpStatus.CONFLICT, "MELEBIHI_BATAS",
                    "Paling banyak " + dipilih.size() + " bulan bisa dibayar (sampai " + batas + ").");
        }
        long jumlah = KalkulatorInfaq.total(dipilih);
        if (jumlahDiharapkan != null && jumlahDiharapkan != jumlah) {
            throw salah(HttpStatus.CONFLICT, "NOMINAL_BERUBAH",
                    "Nominal berubah menjadi Rp" + jumlah + ". Muat ulang kartu infaq lalu periksa kembali.");
        }
        String catatan = catatanMentah == null || catatanMentah.isBlank() ? null : catatanMentah.trim();

        KeyHolder key = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement("""
                    insert into t_infaq_pembayaran (id_anggota, npa, tanggal_bayar, jumlah, jumlah_bulan, metode, catatan,
                        status, sumber, kd_pw, kd_pd, kd_pc, dicatat_oleh)
                    values (?, ?, ?, ?, ?, ?, ?, 'MENUNGGU', ?, ?, ?, ?, ?)""", Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, a.id());
            ps.setString(2, a.npa());
            ps.setDate(3, Date.valueOf(tanggalBayar));
            ps.setLong(4, jumlah);
            ps.setInt(5, dipilih.size());
            ps.setString(6, metode);
            ps.setString(7, catatan);
            ps.setString(8, sumber);
            ps.setString(9, a.kdPw());
            ps.setString(10, a.kdPd());
            ps.setString(11, a.kdPc());
            ps.setString(12, oleh);
            return ps;
        }, key);
        long id = key.getKey().longValue();
        String no = noTransaksi(tanggalBayar, id);
        jdbc.update("update t_infaq_pembayaran set no_transaksi = ? where id = ?", no, id);
        try {
            jdbc.batchUpdate("insert into t_infaq_alokasi (id_pembayaran, id_anggota, periode, nominal) values (?, ?, ?, ?)",
                    dipilih.stream().map(b -> new Object[]{id, a.id(), Date.valueOf(b.periode().atDay(1)), b.nominal()}).toList());
        } catch (DuplicateKeyException e) {
            throw salah(HttpStatus.CONFLICT, "BULAN_SUDAH_DIBAYAR", "Sebagian bulan baru saja dibayar. Muat ulang kartu infaq.");
        }
        Map<String, Object> baru = new LinkedHashMap<>();
        baru.put("noTransaksi", no);
        baru.put("npa", a.npa());
        baru.put("tanggalBayar", tanggalBayar.toString());
        baru.put("jumlah", jumlah);
        baru.put("periode", dipilih.stream().map(b -> b.periode().toString()).toList());
        baru.put("metode", metode);
        baru.put("sumber", sumber);
        baru.put("status", "MENUNGGU");
        audit.catat("PEMBAYARAN", id, "CATAT", null, baru, oleh, ip);
        log.info("Infaq {} {} Rp{} ({} bulan, {}) dicatat oleh {}", no, a.npa(), jumlah, dipilih.size(), sumber, oleh);
        return id;
    }

    @Transactional
    public PembayaranInfaqDto batal(Jwt jwt, long id, String alasan, String ip) {
        Akses.wajib(jwt, IZIN_BATAL);
        PembayaranInfaqDto p = ambil(id);
        infaqService.wajibDalamCakupan(jwt, infaqService.cariAnggota(p.npa()));
        if (!"MENUNGGU".equals(p.status()) && !"TERVERIFIKASI".equals(p.status())) {
            throw salah(HttpStatus.CONFLICT, "STATUS_TIDAK_VALID", "Pembayaran berstatus " + p.status() + " tidak bisa dibatalkan.");
        }
        String a = alasan.trim();
        jdbc.update("update t_infaq_pembayaran set status = 'DIBATALKAN', dibatalkan_oleh = ?, dibatalkan_pada = now(), alasan = ?"
                + " where id = ?", jwt.getSubject(), a, id);
        jdbc.update("update t_infaq_alokasi set aktif = 0 where id_pembayaran = ?", id);
        audit.catat("PEMBAYARAN", id, "BATAL", Map.of("status", p.status()), Map.of("status", "DIBATALKAN", "alasan", a),
                jwt.getSubject(), ip);
        log.info("Infaq {} dibatalkan oleh {}", p.noTransaksi(), jwt.getSubject());
        return ambil(id);
    }

    /** Verifikasi oleh bendahara lain (bukan pencatat): MENUNGGU → TERVERIFIKASI, lalu kabari anggota. */
    @Transactional
    public PembayaranInfaqDto verifikasi(Jwt jwt, long id, String ip) {
        PembayaranInfaqDto p = siapPeriksa(jwt, id);
        int n = jdbc.update("update t_infaq_pembayaran set status = 'TERVERIFIKASI', diverifikasi_oleh = ?, diverifikasi_pada = now()"
                + " where id = ? and status = 'MENUNGGU'", jwt.getSubject(), id);
        if (n == 0) {
            throw salah(HttpStatus.CONFLICT, "STATUS_BERUBAH", "Pembayaran baru saja diproses pengguna lain. Muat ulang data.");
        }
        audit.catat("PEMBAYARAN", id, "VERIFIKASI", Map.of("status", p.status()), Map.of("status", "TERVERIFIKASI"),
                jwt.getSubject(), ip);
        log.info("Infaq {} diverifikasi oleh {}", p.noTransaksi(), jwt.getSubject());
        PembayaranInfaqDto hasil = ambil(id);
        List<Map<String, Object>> kontak = jdbc.queryForList(
                "select nama_lengkap, no_telpon, email from t_anggota where npa = ? and deleted_at is null limit 1", hasil.npa());
        if (!kontak.isEmpty()) {
            Map<String, Object> k = kontak.getFirst();
            notifikasi.setelahVerifikasi(new NotifikasiInfaq.Penerima(teks(k.get("nama_lengkap")), teks(k.get("no_telpon")),
                    teks(k.get("email"))), dataKwitansi(hasil));
        }
        return hasil;
    }

    /** Tolak (beralasan) oleh bendahara lain: MENUNGGU → DITOLAK, bulan kembali belum terbayar. */
    @Transactional
    public PembayaranInfaqDto tolak(Jwt jwt, long id, String alasan, String ip) {
        PembayaranInfaqDto p = siapPeriksa(jwt, id);
        String a = alasan.trim();
        int n = jdbc.update("update t_infaq_pembayaran set status = 'DITOLAK', diverifikasi_oleh = ?, diverifikasi_pada = now(),"
                + " alasan = ? where id = ? and status = 'MENUNGGU'", jwt.getSubject(), a, id);
        if (n == 0) {
            throw salah(HttpStatus.CONFLICT, "STATUS_BERUBAH", "Pembayaran baru saja diproses pengguna lain. Muat ulang data.");
        }
        jdbc.update("update t_infaq_alokasi set aktif = 0 where id_pembayaran = ?", id);
        audit.catat("PEMBAYARAN", id, "TOLAK", Map.of("status", p.status()), Map.of("status", "DITOLAK", "alasan", a),
                jwt.getSubject(), ip);
        log.info("Infaq {} ditolak oleh {}", p.noTransaksi(), jwt.getSubject());
        return ambil(id);
    }

    /** Lampirkan/ganti bukti transfer (JPG/PNG/PDF ≤ 5 MB) selama pembayaran masih menunggu verifikasi. */
    @Transactional
    public PembayaranInfaqDto unggahBukti(Jwt jwt, long id, MultipartFile file, String ip) {
        Akses.wajib(jwt, IZIN_CATAT);
        PembayaranInfaqDto p = ambil(id);
        infaqService.wajibDalamCakupan(jwt, infaqService.cariAnggota(p.npa()));
        if (!"MENUNGGU".equals(p.status())) {
            throw salah(HttpStatus.CONFLICT, "STATUS_TIDAK_VALID", "Bukti hanya bisa dilampirkan selama pembayaran menunggu verifikasi.");
        }
        String lama = jdbc.queryForObject("select bukti from t_infaq_pembayaran where id = ?", String.class, id);
        pasangBukti(id, lama, bacaBukti(file), jwt.getSubject(), ip);
        return ambil(id);
    }

    record Berkas(byte[] isi, String tipe) {
    }

    /** Baca dan periksa bukti transfer: wajib ada, maks 5 MB, JPG/PNG/PDF menurut isinya. */
    static Berkas bacaBukti(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw salah(HttpStatus.BAD_REQUEST, "BERKAS_KOSONG", "Pilih berkas bukti transfer.");
        }
        if (file.getSize() > MAKS_BUKTI) {
            throw salah(HttpStatus.BAD_REQUEST, "BERKAS_TERLALU_BESAR", "Ukuran bukti maksimal 5 MB.");
        }
        byte[] isi;
        try {
            isi = file.getBytes();
        } catch (IOException e) {
            throw salah(HttpStatus.BAD_REQUEST, "BERKAS_TIDAK_TERBACA", "Berkas bukti tidak bisa dibaca.");
        }
        String tipe = tipeBukti(isi);
        if (tipe == null) {
            throw salah(HttpStatus.BAD_REQUEST, "TIPE_BERKAS_TIDAK_VALID", "Bukti harus berupa foto JPG/PNG atau PDF.");
        }
        return new Berkas(isi, tipe);
    }

    private void pasangBukti(long id, String lama, Berkas b, String oleh, String ip) {
        String kunci = "infaq/bukti/" + id + "-" + System.currentTimeMillis() + "." + TIPE_BUKTI.get(b.tipe());
        BerkasS3.simpan(storage, kunci, b.isi(), b.tipe());
        jdbc.update("update t_infaq_pembayaran set bukti = ? where id = ?", kunci, id);
        Map<String, Object> dataLama = new LinkedHashMap<>();
        dataLama.put("bukti", lama);
        audit.catat("PEMBAYARAN", id, "BUKTI", dataLama, Map.of("bukti", kunci), oleh, ip);
    }

    /** Unduh bukti transfer: anggota pemiliknya, atau infaq.read dalam cakupan. */
    @Transactional(readOnly = true)
    public BerkasS3.Unduhan bukti(Jwt jwt, long id) {
        PembayaranInfaqDto p = bolehLihat(jwt, id);
        String kunci = jdbc.queryForObject("select bukti from t_infaq_pembayaran where id = ?", String.class, id);
        if (kunci == null) {
            throw salah(HttpStatus.NOT_FOUND, "BUKTI_TIDAK_ADA", "Pembayaran ini belum punya bukti transfer.");
        }
        String nama = "Bukti-" + p.noTransaksi() + kunci.substring(kunci.lastIndexOf('.'));
        return new BerkasS3.Unduhan(nama, BerkasS3.tipeKonten(kunci), BerkasS3.ambil(storage, kunci));
    }

    /** Kwitansi PDF untuk pembayaran terverifikasi: anggota pemiliknya, atau infaq.read dalam cakupan. */
    @Transactional(readOnly = true)
    public BerkasS3.Unduhan kwitansi(Jwt jwt, long id) {
        PembayaranInfaqDto p = bolehLihat(jwt, id);
        if (!"TERVERIFIKASI".equals(p.status())) {
            throw salah(HttpStatus.CONFLICT, "BELUM_TERVERIFIKASI", "Kwitansi tersedia setelah pembayaran diverifikasi.");
        }
        return new BerkasS3.Unduhan("Kwitansi-" + p.noTransaksi() + ".pdf", "application/pdf", KwitansiInfaqPdf.buat(dataKwitansi(p)));
    }

    /** Daftar transaksi dalam cakupan (infaq.read), terbaru dulu. */
    @Transactional(readOnly = true)
    public Page<PembayaranInfaqDto> daftar(Jwt jwt, String status, String npa, int page, int size) {
        Akses.wajib(jwt, InfaqService.IZIN_BACA);
        CakupanWilayah c = cakupanAnggota.dari(jwt);
        List<Object> isi = new ArrayList<>();
        StringBuilder where = new StringBuilder(InfaqService.cakupanSql(c, isi));
        if (status != null && !status.isBlank()) {
            where.append(" and p.status = ?");
            isi.add(status.trim().toUpperCase(Locale.ROOT));
        }
        if (npa != null && !npa.isBlank()) {
            where.append(" and p.npa = ?");
            isi.add(npa.trim());
        }
        int ukuran = Math.clamp(size, 1, 100);
        int hal = Math.max(page, 0);
        Long total = jdbc.queryForObject("select count(*) from t_infaq_pembayaran p join t_anggota a on a.id_anggota = p.id_anggota"
                + " where 1 = 1" + where, Long.class, isi.toArray());
        List<Object> arg = new ArrayList<>(isi);
        arg.add(ukuran);
        arg.add((long) hal * ukuran);
        List<PembayaranInfaqDto> isiHal = jdbc.query(InfaqService.SELECT_PEMBAYARAN + where + " order by p.id desc limit ? offset ?",
                InfaqService.PEMBAYARAN, arg.toArray());
        return new PageImpl<>(isiHal, PageRequest.of(hal, ukuran), total == null ? 0 : total);
    }

    /** Syarat verifikasi/tolak: izin infaq.verify, dalam cakupan, masih MENUNGGU, dan bukan pencatatnya sendiri. */
    private PembayaranInfaqDto siapPeriksa(Jwt jwt, long id) {
        Akses.wajib(jwt, IZIN_VERIFIKASI);
        PembayaranInfaqDto p = ambil(id);
        infaqService.wajibDalamCakupan(jwt, infaqService.cariAnggota(p.npa()));
        if (!"MENUNGGU".equals(p.status())) {
            throw salah(HttpStatus.CONFLICT, "STATUS_TIDAK_VALID", "Pembayaran berstatus " + p.status() + " tidak bisa diperiksa lagi.");
        }
        if (p.dicatatOleh() != null && p.dicatatOleh().equalsIgnoreCase(jwt.getSubject())) {
            throw salah(HttpStatus.FORBIDDEN, "PENCATAT_TIDAK_BOLEH_MEMVERIFIKASI",
                    "Pembayaran harus diperiksa bendahara lain, bukan yang mencatatnya.");
        }
        return p;
    }

    private PembayaranInfaqDto bolehLihat(Jwt jwt, long id) {
        PembayaranInfaqDto p = ambil(id);
        if (!p.npa().equalsIgnoreCase(jwt.getSubject())) {
            Akses.wajib(jwt, InfaqService.IZIN_BACA);
            infaqService.wajibDalamCakupan(jwt, infaqService.cariAnggota(p.npa()));
        }
        return p;
    }

    KwitansiInfaqPdf.Data dataKwitansi(PembayaranInfaqDto p) {
        String verifikator = p.diverifikasiOleh();
        if (verifikator != null) {
            List<String> nama = jdbc.queryForList("select nama_lengkap from t_anggota where npa = ? limit 1", String.class, verifikator);
            if (!nama.isEmpty() && nama.getFirst() != null) {
                verifikator = nama.getFirst() + " (NPA " + verifikator + ")";
            }
        }
        return new KwitansiInfaqPdf.Data(p.noTransaksi(), p.nama(), p.npa(), p.namaPc() == null ? null : "PC " + p.namaPc(),
                p.tanggalBayar(), p.periode(), p.jumlah(), p.metode(), verifikator,
                p.diverifikasiPada() != null ? p.diverifikasiPada() : LocalDateTime.now(AturanInfaq.WIB));
    }

    /** Tipe berkas dari isinya (bukan dari nama/header klien). */
    static String tipeBukti(byte[] b) {
        if (b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        if (b.length >= 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G') {
            return "image/png";
        }
        if (b.length >= 5 && b[0] == '%' && b[1] == 'P' && b[2] == 'D' && b[3] == 'F' && b[4] == '-') {
            return "application/pdf";
        }
        return null;
    }

    private static String teks(Object o) {
        return o == null ? null : o.toString().trim();
    }

    private PembayaranInfaqDto ambil(long id) {
        return jdbc.query(InfaqService.SELECT_PEMBAYARAN + " and p.id = ?", InfaqService.PEMBAYARAN, id).stream().findFirst()
                .orElseThrow(() -> salah(HttpStatus.NOT_FOUND, "PEMBAYARAN_TIDAK_DITEMUKAN", "Pembayaran infaq tidak ditemukan."));
    }

    static String noTransaksi(LocalDate tanggal, long id) {
        return String.format("INF-%d%02d-%06d", tanggal.getYear(), tanggal.getMonthValue(), id);
    }

    private static BusinessException salah(HttpStatus s, String kode, String pesan) {
        return new BusinessException(s, kode, pesan);
    }
}
