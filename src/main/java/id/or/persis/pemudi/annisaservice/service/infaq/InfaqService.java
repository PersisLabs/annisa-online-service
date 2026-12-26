package id.or.persis.pemudi.annisaservice.service.infaq;

import id.or.persis.pemudi.annisaservice.constant.GlobalMessage;
import id.or.persis.pemudi.annisaservice.dto.auth.CakupanWilayah;
import id.or.persis.pemudi.annisaservice.dto.infaq.DaftarTagihanDto;
import id.or.persis.pemudi.annisaservice.dto.infaq.JedaInfaqDto;
import id.or.persis.pemudi.annisaservice.dto.infaq.KartuInfaqDto;
import id.or.persis.pemudi.annisaservice.dto.infaq.KewajibanInfaqDto;
import id.or.persis.pemudi.annisaservice.dto.infaq.PembayaranInfaqDto;
import id.or.persis.pemudi.annisaservice.dto.infaq.TarifInfaqDto;
import id.or.persis.pemudi.annisaservice.util.converter.StatusAktifConverter;
import id.or.persis.pemudi.annisaservice.entity.anggota.enumerations.StatusAktif;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.service.anggota.CakupanAnggota;
import id.or.persis.pemudi.annisaservice.service.auth.CakupanResolver;
import id.or.persis.pemudi.annisaservice.service.infaq.KalkulatorInfaq.Bulan;
import id.or.persis.pemudi.annisaservice.service.infaq.KalkulatorInfaq.BulanStatus;
import id.or.persis.pemudi.annisaservice.service.infaq.KalkulatorInfaq.Jeda;
import id.or.persis.pemudi.annisaservice.service.infaq.KalkulatorInfaq.Ringkasan;
import id.or.persis.pemudi.annisaservice.service.infaq.KalkulatorInfaq.Terikat;
import id.or.persis.pemudi.annisaservice.util.Akses;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 26/12/26
 * Time: 12.12
 */
/** Baca tarif, kewajiban, kartu infaq per anggota, dan daftar tagihan dalam cakupan wilayah. */
@Service
@RequiredArgsConstructor
public class InfaqService {

    static final String IZIN_BACA = "infaq.read";
    /** Bayar di muka & pratinjau paling jauh 12 bulan setelah bulan berjalan. */
    static final int MAKS_BULAN_DI_MUKA = 12;
    private static final StatusAktifConverter STATUS = new StatusAktifConverter();

    /** Data anggota yang dibutuhkan perhitungan infaq. */
    record DataAnggota(String id, String npa, String nama, String foto, StatusAktif status, LocalDate mulai,
                       String kdPw, String kdPd, String kdPc, String namaPw, String namaPd, String namaPc) {
    }

    static final String SELECT_ANGGOTA = """
            select a.id_anggota, a.npa, a.nama_lengkap, a.foto, a.status_aktif, a.tanggal_mulai_infaq, a.reg_date,
                   a.pw, a.pd, a.pc, w.nama_pw, d.nama_pd, c.nama_pc
            from t_anggota a left join t_pw w on w.kd_pw = a.pw left join t_pd d on d.kd_pd = a.pd
                 left join t_pc c on c.kd_pc = a.pc
            where a.deleted_at is null""";

    static final String SELECT_PEMBAYARAN = """
            select p.*, a.nama_lengkap, c.nama_pc,
                   (select group_concat(date_format(al.periode, '%Y-%m') order by al.periode separator ',')
                    from t_infaq_alokasi al where al.id_pembayaran = p.id) as periode_list
            from t_infaq_pembayaran p join t_anggota a on a.id_anggota = p.id_anggota
                 left join t_pc c on c.kd_pc = p.kd_pc
            where 1 = 1""";

    private final JdbcTemplate jdbc;
    private final CakupanAnggota cakupanAnggota;

    // ------------------------------------------------------------------ tarif & kewajiban

    /** Tarif terbuka untuk semua pengguna yang login (anggota perlu tahu besaran infaqnya). */
    @Transactional(readOnly = true)
    public List<TarifInfaqDto> tarif() {
        return jdbc.query("select id, nominal, berlaku_mulai, keterangan from t_infaq_tarif order by berlaku_mulai",
                (rs, i) -> new TarifInfaqDto(rs.getLong("id"), rs.getLong("nominal"),
                        rs.getDate("berlaku_mulai").toLocalDate(), rs.getString("keterangan")));
    }

    /**
     * Kewajiban per bulan sampai bulan {@code sampai} (default bulan berjalan, paling jauh 12 bulan ke depan).
     * Anggota boleh melihat miliknya sendiri; selain itu butuh {@code infaq.read} dan data dalam cakupan wilayah.
     */
    @Transactional(readOnly = true)
    public KewajibanInfaqDto kewajiban(Jwt jwt, String npa, YearMonth sampai) {
        DataAnggota a = bolehLihat(jwt, npa);
        YearMonth bulanIni = AturanInfaq.bulanIni();
        YearMonth batas = sampai == null ? bulanIni : sampai;
        if (batas.isAfter(bulanIni.plusMonths(MAKS_BULAN_DI_MUKA))) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "PERIODE_TIDAK_VALID",
                    "Pratinjau kewajiban paling jauh " + MAKS_BULAN_DI_MUKA + " bulan ke depan.");
        }
        List<JedaInfaqDto> jeda = jedaDto(a.id());
        List<Bulan> bulan = KalkulatorInfaq.kewajiban(YearMonth.from(a.mulai()), batas, keJeda(jeda), tarifKalkulator());
        return new KewajibanInfaqDto(a.npa(), a.nama(), namaStatus(a.status()), AturanInfaq.wajib(a.status()),
                a.mulai(), batas.toString(), jeda,
                bulan.stream().map(b -> new KewajibanInfaqDto.Bulan(b.periode().toString(), b.nominal())).toList(),
                bulan.size(), KalkulatorInfaq.total(bulan));
    }

    // ------------------------------------------------------------------ kartu

    @Transactional(readOnly = true)
    public KartuInfaqDto kartu(Jwt jwt, String npa) {
        DataAnggota a = bolehLihat(jwt, npa);
        YearMonth bulanIni = AturanInfaq.bulanIni();
        YearMonth batas = bulanIni.plusMonths(MAKS_BULAN_DI_MUKA);
        List<KalkulatorInfaq.Tarif> tarif = tarifKalkulator();
        List<JedaInfaqDto> jeda = jedaDto(a.id());
        List<Bulan> wajib = KalkulatorInfaq.kewajiban(YearMonth.from(a.mulai()), batas, keJeda(jeda), tarif);
        List<BulanStatus> status = KalkulatorInfaq.statusBulan(wajib, alokasi(a.id()), bulanIni);
        Ringkasan r = KalkulatorInfaq.ringkas(status, bulanIni);
        List<PembayaranInfaqDto> bayar = jdbc.query(SELECT_PEMBAYARAN + " and p.id_anggota = ? order by p.id desc",
                PEMBAYARAN, a.id());
        return new KartuInfaqDto(a.npa(), a.nama(), a.foto(), namaStatus(a.status()), AturanInfaq.wajib(a.status()),
                a.mulai(), a.namaPw(), a.namaPd(), a.namaPc(), bulanIni.toString(), batas.toString(),
                tarifPada(tarif, bulanIni), jeda,
                status.stream().map(b -> new KartuInfaqDto.Bulan(b.periode().toString(), b.nominal(), b.status().name(),
                        b.terikat() == null ? null : b.terikat().idPembayaran(),
                        b.terikat() == null ? null : b.terikat().noTransaksi())).toList(),
                new KartuInfaqDto.Ringkasan(r.bulanWajib(), r.bulanLunas(), r.bulanMenunggu(), r.bulanTunggak(),
                        r.nominalTunggak(), r.terbayarSampai() == null ? null : r.terbayarSampai().toString(), r.bisaDibayar()),
                bayar);
    }

    // ------------------------------------------------------------------ daftar tagihan

    /**
     * Daftar tagihan anggota dalam cakupan pengguna (infaq.read). {@code status}: TUNGGAK, LUNAS, TIDAK_WAJIB atau kosong.
     * Ringkasan dihitung dari seluruh hasil filter wilayah & cari (sebelum filter status).
     */
    @Transactional(readOnly = true)
    public DaftarTagihanDto tagihan(Jwt jwt, String pw, String pd, String pc, String cari, String status, int page, int size) {
        Akses.wajib(jwt, IZIN_BACA);
        CakupanWilayah c = cakupanAnggota.dari(jwt);
        List<Object> isi = new ArrayList<>();
        StringBuilder sql = new StringBuilder(SELECT_ANGGOTA).append(cakupanSql(c, isi));
        filter(sql, isi, "a.pw", pw);
        filter(sql, isi, "a.pd", pd);
        filter(sql, isi, "a.pc", pc);
        if (cari != null && !cari.isBlank()) {
            String pola = "%" + cari.trim().toLowerCase(Locale.ROOT) + "%";
            sql.append(" and (lower(a.nama_lengkap) like ? or a.npa like ?)");
            isi.add(pola);
            isi.add(pola);
        }
        sql.append(" order by a.nama_lengkap");
        List<DataAnggota> anggota = jdbc.query(sql.toString(), ANGGOTA, isi.toArray());

        YearMonth bulanIni = AturanInfaq.bulanIni();
        List<KalkulatorInfaq.Tarif> tarif = tarifKalkulator();
        Map<String, List<Jeda>> semuaJeda = semuaJeda();
        Map<String, Map<YearMonth, Terikat>> semuaAlokasi = semuaAlokasi();
        List<DaftarTagihanDto.Baris> baris = new ArrayList<>(anggota.size());
        for (DataAnggota a : anggota) {
            List<Bulan> wajib = KalkulatorInfaq.kewajiban(YearMonth.from(a.mulai()), bulanIni.plusMonths(MAKS_BULAN_DI_MUKA),
                    semuaJeda.getOrDefault(a.id(), List.of()), tarif);
            Ringkasan r = KalkulatorInfaq.ringkas(
                    KalkulatorInfaq.statusBulan(wajib, semuaAlokasi.getOrDefault(a.id(), Map.of()), bulanIni), bulanIni);
            boolean wajibSekarang = AturanInfaq.wajib(a.status());
            String st = r.bulanTunggak() > 0 ? "TUNGGAK" : wajibSekarang ? "LUNAS" : "TIDAK_WAJIB";
            baris.add(new DaftarTagihanDto.Baris(a.npa(), a.nama(), a.foto(), namaStatus(a.status()), wajibSekarang,
                    a.namaPw(), a.namaPd(), a.namaPc(), a.mulai(), r.bulanWajib(), r.bulanLunas(), r.bulanMenunggu(),
                    r.bulanTunggak(), r.nominalTunggak(), r.terbayarSampai() == null ? null : r.terbayarSampai().toString(), st));
        }

        List<Object> isiSum = new ArrayList<>();
        String scope = cakupanSql(c, isiSum);
        List<Object> argSum = new ArrayList<>(List.of(Date.valueOf(bulanIni.atDay(1)), Date.valueOf(bulanIni.plusMonths(1).atDay(1))));
        argSum.addAll(isiSum);
        Long diterima = jdbc.queryForObject("select coalesce(sum(p.jumlah), 0) from t_infaq_pembayaran p"
                + " join t_anggota a on a.id_anggota = p.id_anggota where p.status in ('MENUNGGU', 'TERVERIFIKASI')"
                + " and p.tanggal_bayar >= ? and p.tanggal_bayar < ?" + scope, Long.class, argSum.toArray());
        Integer menunggu = jdbc.queryForObject("select count(*) from t_infaq_pembayaran p join t_anggota a on a.id_anggota = p.id_anggota"
                + " where p.status = 'MENUNGGU'" + scope, Integer.class, isiSum.toArray());

        DaftarTagihanDto.Ringkasan ringkasan = new DaftarTagihanDto.Ringkasan(baris.size(),
                (int) baris.stream().filter(DaftarTagihanDto.Baris::wajib).count(),
                (int) baris.stream().filter(b -> "TUNGGAK".equals(b.status())).count(),
                (int) baris.stream().filter(b -> "LUNAS".equals(b.status())).count(),
                baris.stream().mapToLong(DaftarTagihanDto.Baris::nominalTunggak).sum(),
                diterima == null ? 0 : diterima, menunggu == null ? 0 : menunggu);

        List<DaftarTagihanDto.Baris> tersaring = status == null || status.isBlank() ? baris
                : baris.stream().filter(b -> b.status().equalsIgnoreCase(status.trim())).toList();
        int ukuran = Math.clamp(size, 1, 100);
        int hal = Math.max(page, 0);
        int dari = Math.min(hal * ukuran, tersaring.size());
        int sampai = Math.min(dari + ukuran, tersaring.size());
        return new DaftarTagihanDto(ringkasan, tersaring.subList(dari, sampai), tersaring.size(), hal, ukuran);
    }

    // ------------------------------------------------------------------ bantuan bersama

    /** Anggota (belum terhapus) yang boleh dilihat: diri sendiri, atau infaq.read dalam cakupan. */
    DataAnggota bolehLihat(Jwt jwt, String npa) {
        DataAnggota a = cariAnggota(npa);
        if (!a.npa().equalsIgnoreCase(jwt.getSubject())) {
            Akses.wajib(jwt, IZIN_BACA);
            wajibDalamCakupan(jwt, a);
        }
        return a;
    }

    DataAnggota cariAnggota(String npa) {
        return jdbc.query(SELECT_ANGGOTA + " and a.npa = ?", ANGGOTA, npa).stream().findFirst()
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, GlobalMessage.ANGGOTA_NOT_FOUND.code,
                        "Data anggota tidak ditemukan."));
    }

    void wajibDalamCakupan(Jwt jwt, DataAnggota a) {
        if (!mencakup(cakupanAnggota.dari(jwt), a)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "DI_LUAR_CAKUPAN", CakupanAnggota.PESAN_DI_LUAR);
        }
    }

    static boolean mencakup(CakupanWilayah c, DataAnggota a) {
        String t = c == null || c.getTingkat() == null ? CakupanResolver.ANGGOTA : c.getTingkat();
        return switch (t) {
            case CakupanResolver.PP -> true;
            case CakupanResolver.PW -> sama(c.getPw(), a.kdPw());
            case CakupanResolver.PD -> sama(c.getPd(), a.kdPd());
            case CakupanResolver.PC, CakupanResolver.PJ -> sama(c.getPc(), a.kdPc());
            default -> sama(c.getNpa(), a.npa());
        };
    }

    /** Filter SQL t_anggota (alias {@code a}) sesuai cakupan; kode kosong tidak mencakup apa pun. */
    static String cakupanSql(CakupanWilayah c, List<Object> isi) {
        String t = c == null || c.getTingkat() == null ? CakupanResolver.ANGGOTA : c.getTingkat();
        return switch (t) {
            case CakupanResolver.PP -> "";
            case CakupanResolver.PW -> tambah(isi, " and a.pw = ?", c.getPw());
            case CakupanResolver.PD -> tambah(isi, " and a.pd = ?", c.getPd());
            case CakupanResolver.PC -> tambah(isi, " and a.pc = ?", c.getPc());
            case CakupanResolver.PJ -> tambah(isi, " and a.pc = ?", c.getPc()) + tambah(isi, " and a.pj = ?", c.getPj());
            default -> tambah(isi, " and a.npa = ?", c == null ? null : c.getNpa());
        };
    }

    List<KalkulatorInfaq.Tarif> tarifKalkulator() {
        return tarif().stream().map(t -> new KalkulatorInfaq.Tarif(YearMonth.from(t.berlakuMulai()), t.nominal())).toList();
    }

    List<JedaInfaqDto> jedaDto(String idAnggota) {
        return jdbc.query("select id, mulai, selesai, alasan from t_infaq_jeda where id_anggota = ? order by mulai, id",
                (rs, i) -> new JedaInfaqDto(rs.getLong("id"), rs.getDate("mulai").toLocalDate(),
                        tanggal(rs.getDate("selesai")), rs.getString("alasan")),
                idAnggota);
    }

    static List<Jeda> keJeda(List<JedaInfaqDto> jeda) {
        return jeda.stream().map(j -> new Jeda(KalkulatorInfaq.bulan(j.mulai()), KalkulatorInfaq.bulan(j.selesai()))).toList();
    }

    /** Bulan yang terikat pembayaran aktif (MENUNGGU/TERVERIFIKASI) milik satu anggota. */
    Map<YearMonth, Terikat> alokasi(String idAnggota) {
        Map<YearMonth, Terikat> m = new HashMap<>();
        jdbc.query("select al.periode, p.id, p.no_transaksi, p.status from t_infaq_alokasi al"
                        + " join t_infaq_pembayaran p on p.id = al.id_pembayaran where al.aktif = 1 and al.id_anggota = ?",
                rs -> {
                    m.put(YearMonth.from(rs.getDate("periode").toLocalDate()),
                            new Terikat(rs.getLong("id"), rs.getString("no_transaksi"), rs.getString("status")));
                }, idAnggota);
        return m;
    }

    private Map<String, Map<YearMonth, Terikat>> semuaAlokasi() {
        Map<String, Map<YearMonth, Terikat>> m = new HashMap<>();
        jdbc.query("select al.id_anggota, al.periode, p.id, p.no_transaksi, p.status from t_infaq_alokasi al"
                        + " join t_infaq_pembayaran p on p.id = al.id_pembayaran where al.aktif = 1",
                rs -> {
                    m.computeIfAbsent(rs.getString("id_anggota"), k -> new HashMap<>())
                            .put(YearMonth.from(rs.getDate("periode").toLocalDate()),
                                    new Terikat(rs.getLong("id"), rs.getString("no_transaksi"), rs.getString("status")));
                });
        return m;
    }

    private Map<String, List<Jeda>> semuaJeda() {
        Map<String, List<Jeda>> m = new HashMap<>();
        jdbc.query("select id_anggota, mulai, selesai from t_infaq_jeda",
                rs -> {
                    m.computeIfAbsent(rs.getString("id_anggota"), k -> new ArrayList<>())
                            .add(new Jeda(YearMonth.from(rs.getDate("mulai").toLocalDate()),
                                    KalkulatorInfaq.bulan(tanggal(rs.getDate("selesai")))));
                });
        return m;
    }

    static long tarifPada(List<KalkulatorInfaq.Tarif> tarif, YearMonth b) {
        return tarif.stream().filter(t -> !t.berlakuMulai().isAfter(b))
                .max(Comparator.comparing(KalkulatorInfaq.Tarif::berlakuMulai))
                .or(() -> tarif.stream().min(Comparator.comparing(KalkulatorInfaq.Tarif::berlakuMulai)))
                .map(KalkulatorInfaq.Tarif::nominal).orElse(0L);
    }

    static String namaStatus(StatusAktif s) {
        return s == null ? "" : s.name();
    }

    static final RowMapper<DataAnggota> ANGGOTA = (rs, i) -> {
        Date mulai = rs.getDate("tanggal_mulai_infaq");
        Timestamp reg = rs.getTimestamp("reg_date");
        return new DataAnggota(rs.getString("id_anggota"), rs.getString("npa"), rs.getString("nama_lengkap"),
                rs.getString("foto"), STATUS.convertToEntityAttribute(rs.getString("status_aktif")),
                mulai != null ? mulai.toLocalDate() : AturanInfaq.tanggalMulai(reg == null ? null : reg.toLocalDateTime()),
                rs.getString("pw"), rs.getString("pd"), rs.getString("pc"),
                rs.getString("nama_pw"), rs.getString("nama_pd"), rs.getString("nama_pc"));
    };

    static final RowMapper<PembayaranInfaqDto> PEMBAYARAN = (rs, i) -> {
        String periode = rs.getString("periode_list");
        return new PembayaranInfaqDto(rs.getLong("id"), rs.getString("no_transaksi"), rs.getString("npa"),
                rs.getString("nama_lengkap"), rs.getDate("tanggal_bayar").toLocalDate(), rs.getLong("jumlah"),
                rs.getInt("jumlah_bulan"), periode == null ? List.of() : Arrays.asList(periode.split(",")),
                rs.getString("metode"), rs.getString("catatan"), rs.getString("status"), rs.getString("sumber"),
                rs.getString("nama_pc"), rs.getString("dicatat_oleh"), waktu(rs, "dicatat_pada"),
                rs.getString("diverifikasi_oleh"), waktu(rs, "diverifikasi_pada"),
                rs.getString("dibatalkan_oleh"), waktu(rs, "dibatalkan_pada"), rs.getString("alasan"),
                rs.getString("bukti") != null);
    };

    private static LocalDateTime waktu(ResultSet rs, String kolom) throws SQLException {
        Timestamp t = rs.getTimestamp(kolom);
        return t == null ? null : t.toLocalDateTime();
    }

    private static void filter(StringBuilder sql, List<Object> isi, String kolom, String nilai) {
        if (nilai != null && !nilai.isBlank()) {
            sql.append(" and ").append(kolom).append(" = ?");
            isi.add(nilai.trim());
        }
    }

    private static String tambah(List<Object> isi, String potongan, String kode) {
        isi.add(kode == null || kode.isBlank() ? "\u0000" : kode);
        return potongan;
    }

    private static boolean sama(String a, String b) {
        return a != null && !a.isBlank() && a.equals(b);
    }

    private static LocalDate tanggal(Date d) {
        return d == null ? null : d.toLocalDate();
    }
}
