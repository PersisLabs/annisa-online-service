package id.or.persis.pemudi.annisaservice.service.infaq;

import id.or.persis.pemudi.annisaservice.dto.auth.CakupanWilayah;
import id.or.persis.pemudi.annisaservice.dto.infaq.PengingatInfaqDto;
import id.or.persis.pemudi.annisaservice.dto.infaq.RekeningInfaqDto;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.service.anggota.CakupanAnggota;
import id.or.persis.pemudi.annisaservice.service.auth.CakupanResolver;
import id.or.persis.pemudi.annisaservice.service.infaq.KalkulatorInfaq.StatusBulan;
import id.or.persis.pemudi.annisaservice.service.infaq.LaporanInfaqService.Hitung;
import id.or.persis.pemudi.annisaservice.util.Akses;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

import java.sql.Date;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 26/12/26
 * Time: 17.18
 */
/**
 * Pengingat tunggakan infaq: terjadwal tanggal 5 setiap bulan (bila notifikasi aktif), satu kali per anggota per bulan,
 * plus contoh yang dikirim hanya ke kontak pengguna yang meminta.
 */
@Log4j2
@Service
@RequiredArgsConstructor
public class PengingatInfaq {

    static final String JADWAL = "Tanggal 5 setiap bulan pukul 09.00 WIB";

    private final JdbcTemplate jdbc;
    private final CakupanAnggota cakupanAnggota;
    private final LaporanInfaqService laporanService;
    private final NotifikasiInfaq notifikasi;
    private final RekeningInfaq rekeningInfaq;

    record Kontak(String nama, String telp, String email) {
        boolean ada() {
            return isi(telp) || isi(email);
        }
    }

    @Scheduled(cron = "${annisa.infaq.pengingat.cron:0 0 9 5 * *}", zone = "Asia/Jakarta")
    public void terjadwal() {
        if (!notifikasi.aktif()) {
            log.info("Pengingat infaq dilewati: notifikasi infaq nonaktif");
            return;
        }
        try {
            int n = kirimBulanan(AturanInfaq.bulanIni());
            log.info("Pengingat infaq {} terkirim ke {} anggota", AturanInfaq.bulanIni(), n);
        } catch (Exception e) {
            log.error("Pengingat infaq gagal: {}", e.getMessage(), e);
        }
    }

    /** Kirim pengingat bulan ini ke semua anggota wajib yang menunggak; yang sudah diingatkan bulan ini dilewati. */
    int kirimBulanan(YearMonth bulan) {
        RekeningInfaqDto rekening = rekeningInfaq.rekening();
        if (!rekening.tersedia()) {
            log.warn("Pengingat infaq dilewati: rekening tujuan belum dikonfigurasi");
            return 0;
        }
        List<Hitung> calon = calon(CakupanWilayah.builder().tingkat(CakupanResolver.PP).build());
        Map<String, Kontak> kontak = kontak();
        int terkirim = 0;
        for (Hitung h : calon) {
            Kontak k = kontak.get(h.anggota().id());
            if (k == null || !k.ada()) {
                continue;
            }
            int baru = jdbc.update("insert ignore into t_infaq_pengingat (id_anggota, periode, bulan_tunggak, nominal_tunggak, kanal)"
                            + " values (?, ?, ?, ?, '-')", h.anggota().id(), Date.valueOf(bulan.atDay(1)),
                    h.ringkasan().bulanTunggak(), h.ringkasan().nominalTunggak());
            if (baru == 0) {
                continue;
            }
            String kanal = notifikasi.pengingat(new NotifikasiInfaq.Penerima(k.nama(), k.telp(), k.email()), data(h, rekening, false));
            jdbc.update("update t_infaq_pengingat set kanal = ? where id_anggota = ? and periode = ?",
                    kanal.isEmpty() ? "GAGAL" : kanal, h.anggota().id(), Date.valueOf(bulan.atDay(1)));
            if (!kanal.isEmpty()) {
                terkirim++;
            }
        }
        return terkirim;
    }

    public PengingatInfaqDto.Status status(Jwt jwt) {
        Akses.wajib(jwt, LaporanInfaqService.IZIN_LAPORAN);
        CakupanWilayah c = cakupanAnggota.dari(jwt);
        List<Hitung> calon = calon(c);
        Map<String, Kontak> kontak = kontak();
        int berkontak = (int) calon.stream().filter(h -> {
            Kontak k = kontak.get(h.anggota().id());
            return k != null && k.ada();
        }).count();
        YearMonth bulanIni = AturanInfaq.bulanIni();
        List<Object> isi = new ArrayList<>();
        isi.add(Date.valueOf(bulanIni.atDay(1)));
        Integer terkirim = jdbc.queryForObject("select count(*) from t_infaq_pengingat g join t_anggota a on a.id_anggota = g.id_anggota"
                + " where g.periode = ? and g.kanal not in ('-', 'GAGAL')" + InfaqService.cakupanSql(c, isi), Integer.class, isi.toArray());
        return new PengingatInfaqDto.Status(notifikasi.aktif(), JADWAL, calon.size(), berkontak, terkirim == null ? 0 : terkirim,
                bulanIni.toString());
    }

    /** Contoh pengingat hanya ke kontak pengguna sendiri; tidak bergantung pada sakelar notifikasi. */
    public PengingatInfaqDto.HasilUji uji(Jwt jwt) {
        Akses.wajib(jwt, LaporanInfaqService.IZIN_LAPORAN);
        RekeningInfaqDto rekening = rekeningInfaq.rekening();
        if (!rekening.tersedia()) {
            throw new BusinessException(HttpStatus.CONFLICT, "REKENING_BELUM_ADA", "Rekening tujuan infaq belum dikonfigurasi.");
        }
        List<Map<String, Object>> baris = jdbc.queryForList("select id_anggota, nama_lengkap, no_telpon, email from t_anggota"
                + " where npa = ? and deleted_at is null limit 1", jwt.getSubject());
        if (baris.isEmpty()) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "ANGGOTA_TIDAK_ADA", "Data anggota akun ini tidak ditemukan.");
        }
        Map<String, Object> b = baris.getFirst();
        Kontak k = new Kontak(teks(b.get("nama_lengkap")), teks(b.get("no_telpon")), teks(b.get("email")));
        if (!k.ada()) {
            throw new BusinessException(HttpStatus.CONFLICT, "KONTAK_KOSONG",
                    "Nomor HP dan email di data anggota Anda masih kosong, jadi contoh tidak bisa dikirim.");
        }
        Hitung sendiri = calon(CakupanWilayah.builder().tingkat(CakupanResolver.ANGGOTA).npa(jwt.getSubject()).build()).stream()
                .findFirst().orElse(null);
        NotifikasiInfaq.Pengingat data = sendiri != null ? data(sendiri, rekening, true) : contoh(k.nama(), rekening);
        String kanal = notifikasi.pengingat(new NotifikasiInfaq.Penerima(k.nama(), k.telp(), k.email()), data);
        if (kanal.isEmpty()) {
            throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "PENGIRIMAN_GAGAL",
                    "Contoh pengingat gagal dikirim. Periksa layanan WhatsApp/email.");
        }
        log.info("Contoh pengingat infaq dikirim ke {} lewat {}", jwt.getSubject(), kanal);
        return new PengingatInfaqDto.HasilUji(kanal, samarTelp(k.telp()), samarEmail(k.email()), sendiri != null);
    }

    // ------------------------------------------------------------------ bantuan

    private List<Hitung> calon(CakupanWilayah c) {
        return laporanService.hitung(c, null, null, null).stream()
                .filter(h -> h.wajib() && h.ringkasan().bulanTunggak() > 0).toList();
    }

    private Map<String, Kontak> kontak() {
        Map<String, Kontak> m = new HashMap<>();
        jdbc.query("select id_anggota, nama_lengkap, no_telpon, email from t_anggota where deleted_at is null", rs -> {
            m.put(rs.getString("id_anggota"), new Kontak(rs.getString("nama_lengkap"), rs.getString("no_telpon"), rs.getString("email")));
        });
        return m;
    }

    static NotifikasiInfaq.Pengingat data(Hitung h, RekeningInfaqDto rekening, boolean contoh) {
        List<String> periode = h.bulan().stream().filter(b -> b.status() == StatusBulan.TUNGGAK).map(b -> b.periode().toString()).toList();
        return new NotifikasiInfaq.Pengingat(h.anggota().nama(), h.ringkasan().bulanTunggak(), h.ringkasan().nominalTunggak(), periode,
                rekening, contoh);
    }

    private static NotifikasiInfaq.Pengingat contoh(String nama, RekeningInfaqDto rekening) {
        YearMonth b = AturanInfaq.bulanIni();
        return new NotifikasiInfaq.Pengingat(nama, 2, 30_000, List.of(b.minusMonths(1).toString(), b.toString()), rekening, true);
    }

    static String samarTelp(String t) {
        if (!isi(t)) {
            return null;
        }
        String d = t.replaceAll("\\D", "");
        return d.length() <= 6 ? "****" : d.substring(0, 4) + "****" + d.substring(d.length() - 3);
    }

    static String samarEmail(String e) {
        if (!isi(e) || !e.contains("@")) {
            return isi(e) ? "***" : null;
        }
        String[] p = e.trim().split("@", 2);
        return (p[0].length() <= 2 ? p[0].charAt(0) + "*" : p[0].substring(0, 2) + "***") + "@" + p[1];
    }

    private static boolean isi(String s) {
        return s != null && !s.isBlank();
    }

    private static String teks(Object o) {
        return o == null ? null : o.toString().trim();
    }
}
