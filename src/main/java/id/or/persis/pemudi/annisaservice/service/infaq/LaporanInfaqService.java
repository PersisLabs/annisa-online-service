package id.or.persis.pemudi.annisaservice.service.infaq;

import id.or.persis.pemudi.annisaservice.dto.auth.CakupanWilayah;
import id.or.persis.pemudi.annisaservice.dto.infaq.AuditInfaqDto;
import id.or.persis.pemudi.annisaservice.dto.infaq.LaporanInfaqDto;
import id.or.persis.pemudi.annisaservice.dto.infaq.PembayaranInfaqDto;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.service.anggota.CakupanAnggota;
import id.or.persis.pemudi.annisaservice.service.auth.CakupanResolver;
import id.or.persis.pemudi.annisaservice.service.infaq.InfaqService.DataAnggota;
import id.or.persis.pemudi.annisaservice.service.infaq.KalkulatorInfaq.BulanStatus;
import id.or.persis.pemudi.annisaservice.service.infaq.KalkulatorInfaq.Jeda;
import id.or.persis.pemudi.annisaservice.service.infaq.KalkulatorInfaq.Terikat;
import id.or.persis.pemudi.annisaservice.util.Akses;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.sql.Date;
import java.sql.Timestamp;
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
 * Time: 16.00
 */
/** Laporan, jejak audit dan ekspor Excel infaq anggota (izin infaq.report, sesuai cakupan wilayah). */
@Service
@RequiredArgsConstructor
public class LaporanInfaqService {

    static final String IZIN_LAPORAN = "infaq.report";
    static final Set<String> AKSI = Set.of("CATAT", "BUKTI", "VERIFIKASI", "TOLAK", "BATAL", "UBAH");

    private final JdbcTemplate jdbc;
    private final CakupanAnggota cakupanAnggota;
    private final InfaqService infaqService;

    /** Hasil perhitungan per anggota yang dipakai laporan & ekspor. */
    record Hitung(DataAnggota anggota, boolean wajib, List<BulanStatus> bulan, KalkulatorInfaq.Ringkasan ringkasan) {
    }

    @Transactional(readOnly = true)
    public LaporanInfaqDto laporan(Jwt jwt, int tahun, String pw, String pd, String pc) {
        Akses.wajib(jwt, IZIN_LAPORAN);
        cekTahun(tahun);
        CakupanWilayah c = cakupanAnggota.dari(jwt);
        return susun(c, tahun, pw, pd, pc, hitung(c, pw, pd, pc));
    }

    private LaporanInfaqDto susun(CakupanWilayah c, int tahun, String pw, String pd, String pc, List<Hitung> data) {
        YearMonth bulanIni = AturanInfaq.bulanIni();
        String tingkat = tingkatRekap(c, pw, pd, pc);

        Map<YearMonth, long[]> perBulan = new LinkedHashMap<>();
        for (int m = 1; m <= 12; m++) {
            perBulan.put(YearMonth.of(tahun, m), new long[5]);
        }
        Map<String, Object[]> perWilayah = new LinkedHashMap<>();
        for (Hitung h : data) {
            String[] w = wilayah(h.anggota(), tingkat);
            Object[] g = perWilayah.computeIfAbsent(w[0], k -> new Object[]{w[1], new int[3], new long[4]});
            int[] jml = (int[]) g[1];
            long[] nom = (long[]) g[2];
            jml[0]++;
            if (h.wajib()) {
                jml[1]++;
            }
            if (h.ringkasan().bulanTunggak() > 0) {
                jml[2]++;
            }
            nom[3] += h.ringkasan().nominalTunggak();
            for (BulanStatus b : h.bulan()) {
                long[] v = perBulan.get(b.periode());
                if (v == null) {
                    continue;
                }
                if (!b.periode().isAfter(bulanIni)) {
                    v[0] += b.nominal();
                    nom[0] += b.nominal();
                }
                switch (b.status()) {
                    case LUNAS -> {
                        v[1] += b.nominal();
                        nom[1] += b.nominal();
                    }
                    case MENUNGGU -> {
                        v[2] += b.nominal();
                        nom[2] += b.nominal();
                    }
                    case TUNGGAK -> v[3] += b.nominal();
                    default -> {
                    }
                }
            }
        }
        penerimaan(c, tahun, pw, pd, pc).forEach((bln, n) -> {
            long[] v = perBulan.get(bln);
            if (v != null) {
                v[4] = n;
            }
        });

        List<LaporanInfaqDto.Bulan> bulan = perBulan.entrySet().stream().map(e -> {
            long[] v = e.getValue();
            return new LaporanInfaqDto.Bulan(e.getKey().toString(), v[0], v[1], v[2], v[3], v[4]);
        }).toList();
        List<LaporanInfaqDto.Wilayah> wilayah = perWilayah.entrySet().stream().map(e -> {
            Object[] g = e.getValue();
            int[] j = (int[]) g[1];
            long[] n = (long[]) g[2];
            return new LaporanInfaqDto.Wilayah(e.getKey(), (String) g[0], j[0], j[1], j[2], n[0], n[1], n[2], n[3]);
        }).sorted((a, b) -> namaUrut(a.nama()).compareTo(namaUrut(b.nama()))).toList();
        LaporanInfaqDto.Ringkasan r = new LaporanInfaqDto.Ringkasan(data.size(),
                (int) data.stream().filter(Hitung::wajib).count(),
                (int) data.stream().filter(h -> h.ringkasan().bulanTunggak() > 0).count(),
                bulan.stream().mapToLong(LaporanInfaqDto.Bulan::ditagih).sum(),
                bulan.stream().mapToLong(LaporanInfaqDto.Bulan::lunas).sum(),
                bulan.stream().mapToLong(LaporanInfaqDto.Bulan::menunggu).sum(),
                bulan.stream().mapToLong(LaporanInfaqDto.Bulan::tunggak).sum(),
                data.stream().mapToLong(h -> h.ringkasan().nominalTunggak()).sum(),
                bulan.stream().mapToLong(LaporanInfaqDto.Bulan::penerimaan).sum());
        return new LaporanInfaqDto(tahun, bulanIni.toString(), tingkat, r, bulan, wilayah);
    }

    /** Jejak audit infaq, terbaru dulu. Di luar PP hanya pembayaran dalam cakupan (perubahan tarif tidak tampil). */
    @Transactional(readOnly = true)
    public Page<AuditInfaqDto> audit(Jwt jwt, String aksi, String cari, int page, int size) {
        Akses.wajib(jwt, IZIN_LAPORAN);
        CakupanWilayah c = cakupanAnggota.dari(jwt);
        List<Object> isi = new ArrayList<>();
        StringBuilder where = new StringBuilder(" where 1 = 1");
        where.append(cakupanAuditSql(c, isi));
        if (aksi != null && !aksi.isBlank()) {
            String a = aksi.trim().toUpperCase(Locale.ROOT);
            if (!AKSI.contains(a)) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "AKSI_TIDAK_VALID", "Aksi audit tidak dikenal.");
            }
            where.append(" and au.aksi = ?");
            isi.add(a);
        }
        if (cari != null && !cari.isBlank()) {
            String pola = "%" + cari.trim().toLowerCase(Locale.ROOT) + "%";
            where.append(" and (lower(p.no_transaksi) like ? or p.npa like ? or au.oleh like ? or lower(a.nama_lengkap) like ?)");
            isi.addAll(List.of(pola, pola, pola, pola));
        }
        String dari = """
                 from t_infaq_audit au
                 left join t_infaq_pembayaran p on au.entitas = 'PEMBAYARAN' and p.id = au.id_entitas
                 left join t_anggota a on a.id_anggota = p.id_anggota""";
        Long total = jdbc.queryForObject("select count(*)" + dari + where, Long.class, isi.toArray());
        int ukuran = Math.clamp(size, 1, 100);
        int hal = Math.max(page, 0);
        List<Object> arg = new ArrayList<>(isi);
        arg.add(ukuran);
        arg.add((long) hal * ukuran);
        List<AuditInfaqDto> baris = jdbc.query("""
                select au.*, p.no_transaksi, p.npa, a.nama_lengkap,
                       (select o.nama_lengkap from t_anggota o where o.npa = au.oleh limit 1) as nama_oleh""" + dari + where
                + " order by au.id desc limit ? offset ?", (rs, i) -> {
            Timestamp w = rs.getTimestamp("waktu");
            return new AuditInfaqDto(rs.getLong("id"), w == null ? null : w.toLocalDateTime(), rs.getString("entitas"),
                    rs.getString("id_entitas"), rs.getString("aksi"), rs.getString("no_transaksi"), rs.getString("npa"),
                    rs.getString("nama_lengkap"), rs.getString("data_lama"), rs.getString("data_baru"), rs.getString("oleh"),
                    rs.getString("nama_oleh"), rs.getString("ip"));
        }, arg.toArray());
        return new PageImpl<>(baris, PageRequest.of(hal, ukuran), total == null ? 0 : total);
    }

    /** Excel: rekap wilayah, rekap bulan, tagihan per anggota dan transaksi tahun itu. */
    @Transactional(readOnly = true)
    public byte[] ekspor(Jwt jwt, int tahun, String pw, String pd, String pc) {
        Akses.wajib(jwt, IZIN_LAPORAN);
        cekTahun(tahun);
        CakupanWilayah c = cakupanAnggota.dari(jwt);
        List<Hitung> data = hitung(c, pw, pd, pc);
        LaporanInfaqDto lap = susun(c, tahun, pw, pd, pc, data);
        List<PembayaranInfaqDto> transaksi = transaksi(c, tahun, pw, pd, pc);
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            CellStyle tebal = wb.createCellStyle();
            Font f = wb.createFont();
            f.setBold(true);
            tebal.setFont(f);

            List<Object[]> rw = new ArrayList<>();
            for (LaporanInfaqDto.Wilayah w : lap.wilayah()) {
                rw.add(new Object[]{w.nama(), w.anggota(), w.wajib(), w.menunggak(), w.ditagih(), w.lunas(), w.menunggu(), w.nominalTunggak()});
            }
            LaporanInfaqDto.Ringkasan r = lap.ringkasan();
            rw.add(new Object[]{"TOTAL", r.anggota(), r.wajib(), r.menunggak(), r.ditagih(), r.lunas(), r.menunggu(), r.nominalTunggak()});
            lembar(wb, tebal, "Rekap " + lap.tingkatRekap(), new String[]{lap.tingkatRekap(), "Anggota", "Wajib infaq", "Menunggak",
                    "Ditagih " + tahun, "Lunas " + tahun, "Menunggu verifikasi " + tahun, "Total tunggakan s.d. " + lap.bulanIni()}, rw);

            List<Object[]> rb = new ArrayList<>();
            for (LaporanInfaqDto.Bulan b : lap.bulan()) {
                rb.add(new Object[]{b.periode(), b.ditagih(), b.lunas(), b.menunggu(), b.tunggak(), b.penerimaan()});
            }
            rb.add(new Object[]{"TOTAL", r.ditagih(), r.lunas(), r.menunggu(), r.tunggak(), r.penerimaan()});
            lembar(wb, tebal, "Rekap Bulan " + tahun, new String[]{"Bulan", "Ditagih", "Lunas", "Menunggu verifikasi", "Tunggakan",
                    "Penerimaan (tanggal bayar)"}, rb);

            List<Object[]> ra = new ArrayList<>();
            for (Hitung h : data) {
                DataAnggota a = h.anggota();
                KalkulatorInfaq.Ringkasan s = h.ringkasan();
                ra.add(new Object[]{a.npa(), a.nama(), a.namaPw(), a.namaPd(), a.namaPc(), InfaqService.namaStatus(a.status()),
                        h.wajib() ? "Ya" : "Tidak", YearMonth.from(a.mulai()).toString(), s.bulanWajib(), s.bulanLunas(),
                        s.bulanMenunggu(), s.bulanTunggak(), s.nominalTunggak(), s.terbayarSampai() == null ? null : s.terbayarSampai().toString()});
            }
            lembar(wb, tebal, "Tagihan Anggota", new String[]{"NPA", "Nama", "PW", "PD", "PC", "Status", "Wajib", "Mulai infaq",
                    "Bulan wajib", "Bulan lunas", "Bulan menunggu", "Bulan tunggak", "Nominal tunggak", "Terbayar s.d."}, ra);

            List<Object[]> rt = new ArrayList<>();
            for (PembayaranInfaqDto p : transaksi) {
                rt.add(new Object[]{p.noTransaksi(), p.tanggalBayar().toString(), p.npa(), p.nama(), p.namaPc(), String.join(", ", p.periode()),
                        p.jumlahBulan(), p.jumlah(), p.metode(), p.sumber(), p.status(), p.dicatatOleh(), p.diverifikasiOleh(), p.alasan()});
            }
            lembar(wb, tebal, "Transaksi " + tahun, new String[]{"No. transaksi", "Tanggal bayar", "NPA", "Nama", "PC", "Bulan",
                    "Jumlah bulan", "Jumlah", "Metode", "Sumber", "Status", "Dicatat oleh", "Diperiksa oleh", "Alasan"}, rt);
            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "EKSPOR_GAGAL", "Ekspor laporan infaq gagal dibuat.");
        }
    }

    // ------------------------------------------------------------------ bantuan

    List<Hitung> hitung(CakupanWilayah c, String pw, String pd, String pc) {
        List<Object> isi = new ArrayList<>();
        StringBuilder sql = new StringBuilder(InfaqService.SELECT_ANGGOTA).append(InfaqService.cakupanSql(c, isi));
        InfaqService.filter(sql, isi, "a.pw", pw);
        InfaqService.filter(sql, isi, "a.pd", pd);
        InfaqService.filter(sql, isi, "a.pc", pc);
        sql.append(" order by a.nama_lengkap");
        List<DataAnggota> anggota = jdbc.query(sql.toString(), InfaqService.ANGGOTA, isi.toArray());
        YearMonth bulanIni = AturanInfaq.bulanIni();
        YearMonth batas = bulanIni.plusMonths(InfaqService.MAKS_BULAN_DI_MUKA);
        List<KalkulatorInfaq.Tarif> tarif = infaqService.tarifKalkulator();
        Map<String, List<Jeda>> jeda = infaqService.semuaJeda();
        Map<String, Map<YearMonth, Terikat>> alokasi = infaqService.semuaAlokasi();
        List<Hitung> hasil = new ArrayList<>(anggota.size());
        for (DataAnggota a : anggota) {
            List<BulanStatus> st = KalkulatorInfaq.statusBulan(
                    KalkulatorInfaq.kewajiban(YearMonth.from(a.mulai()), batas, jeda.getOrDefault(a.id(), List.of()), tarif),
                    alokasi.getOrDefault(a.id(), Map.of()), bulanIni);
            hasil.add(new Hitung(a, AturanInfaq.wajib(a.status()), st, KalkulatorInfaq.ringkas(st, bulanIni)));
        }
        return hasil;
    }

    /** Penerimaan kas (pembayaran terverifikasi) per bulan tanggal bayar. */
    private Map<YearMonth, Long> penerimaan(CakupanWilayah c, int tahun, String pw, String pd, String pc) {
        List<Object> isi = new ArrayList<>(List.of(Date.valueOf(YearMonth.of(tahun, 1).atDay(1)), Date.valueOf(YearMonth.of(tahun + 1, 1).atDay(1))));
        StringBuilder sql = new StringBuilder("select date_format(p.tanggal_bayar, '%Y-%m') bln, sum(p.jumlah) n from t_infaq_pembayaran p"
                + " join t_anggota a on a.id_anggota = p.id_anggota where p.status = 'TERVERIFIKASI'"
                + " and p.tanggal_bayar >= ? and p.tanggal_bayar < ?");
        sql.append(InfaqService.cakupanSql(c, isi));
        InfaqService.filter(sql, isi, "a.pw", pw);
        InfaqService.filter(sql, isi, "a.pd", pd);
        InfaqService.filter(sql, isi, "a.pc", pc);
        sql.append(" group by bln");
        Map<YearMonth, Long> m = new LinkedHashMap<>();
        jdbc.query(sql.toString(), rs -> {
            m.put(YearMonth.parse(rs.getString("bln")), rs.getLong("n"));
        }, isi.toArray());
        return m;
    }

    private List<PembayaranInfaqDto> transaksi(CakupanWilayah c, int tahun, String pw, String pd, String pc) {
        List<Object> isi = new ArrayList<>(List.of(Date.valueOf(YearMonth.of(tahun, 1).atDay(1)), Date.valueOf(YearMonth.of(tahun + 1, 1).atDay(1))));
        StringBuilder sql = new StringBuilder(InfaqService.SELECT_PEMBAYARAN).append(" and p.tanggal_bayar >= ? and p.tanggal_bayar < ?");
        sql.append(InfaqService.cakupanSql(c, isi));
        InfaqService.filter(sql, isi, "a.pw", pw);
        InfaqService.filter(sql, isi, "a.pd", pd);
        InfaqService.filter(sql, isi, "a.pc", pc);
        sql.append(" order by p.tanggal_bayar, p.id");
        return jdbc.query(sql.toString(), InfaqService.PEMBAYARAN, isi.toArray());
    }

    /** Tingkat baris rekap: satu tingkat di bawah cakupan atau filter terdalam (paling dalam PC). */
    static String tingkatRekap(CakupanWilayah c, String pw, String pd, String pc) {
        String t = c == null || c.getTingkat() == null ? CakupanResolver.ANGGOTA : c.getTingkat();
        if (ada(pd) || ada(pc) || CakupanResolver.PD.equals(t) || CakupanResolver.PC.equals(t) || CakupanResolver.PJ.equals(t)
                || CakupanResolver.ANGGOTA.equals(t)) {
            return "PC";
        }
        if (ada(pw) || CakupanResolver.PW.equals(t)) {
            return "PD";
        }
        return "PW";
    }

    private static String[] wilayah(DataAnggota a, String tingkat) {
        return switch (tingkat) {
            case "PW" -> new String[]{kode(a.kdPw()), nama(a.namaPw())};
            case "PD" -> new String[]{kode(a.kdPd()), nama(a.namaPd())};
            default -> new String[]{kode(a.kdPc()), nama(a.namaPc())};
        };
    }

    /** Di luar PP hanya pembayaran dalam cakupan (lewat kode wilayah yang dicatat saat pembayaran). */
    static String cakupanAuditSql(CakupanWilayah c, List<Object> isi) {
        String t = c == null || c.getTingkat() == null ? CakupanResolver.ANGGOTA : c.getTingkat();
        return switch (t) {
            case CakupanResolver.PP -> "";
            case CakupanResolver.PW -> tambah(isi, " and p.kd_pw = ?", c.getPw());
            case CakupanResolver.PD -> tambah(isi, " and p.kd_pd = ?", c.getPd());
            case CakupanResolver.PC, CakupanResolver.PJ -> tambah(isi, " and p.kd_pc = ?", c.getPc());
            default -> tambah(isi, " and p.npa = ?", c == null ? null : c.getNpa());
        };
    }

    private static String tambah(List<Object> isi, String sql, String nilai) {
        isi.add(nilai == null || nilai.isBlank() ? "\u0000" : nilai);
        return sql;
    }

    private static void cekTahun(int tahun) {
        if (tahun < AturanInfaq.MULAI_BERLAKU.getYear() || tahun > AturanInfaq.bulanIni().getYear() + 1) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "TAHUN_TIDAK_VALID",
                    "Tahun laporan " + AturanInfaq.MULAI_BERLAKU.getYear() + " sampai " + (AturanInfaq.bulanIni().getYear() + 1) + ".");
        }
    }

    private static void lembar(Workbook wb, CellStyle tebal, String nama, String[] judul, List<Object[]> baris) {
        Sheet sh = wb.createSheet(nama);
        Row h = sh.createRow(0);
        for (int i = 0; i < judul.length; i++) {
            h.createCell(i).setCellValue(judul[i]);
            h.getCell(i).setCellStyle(tebal);
        }
        int n = 1;
        for (Object[] v : baris) {
            Row r = sh.createRow(n++);
            for (int i = 0; i < v.length; i++) {
                if (v[i] instanceof Number num) {
                    r.createCell(i).setCellValue(num.doubleValue());
                } else if (v[i] != null) {
                    r.createCell(i).setCellValue(v[i].toString());
                }
            }
        }
        sh.createFreezePane(0, 1);
        for (int i = 0; i < judul.length; i++) {
            sh.setColumnWidth(i, Math.min(60, Math.max(12, judul[i].length() + 4)) * 256);
        }
    }

    private static boolean ada(String s) {
        return s != null && !s.isBlank();
    }

    private static String kode(String s) {
        return s == null || s.isBlank() ? "-" : s;
    }

    private static String nama(String s) {
        return s == null || s.isBlank() ? "(Belum ada wilayah)" : s;
    }

    private static String namaUrut(String s) {
        return s.startsWith("(") ? "\uFFFF" : s.toLowerCase(Locale.ROOT);
    }
}
