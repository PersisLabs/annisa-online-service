package id.or.persis.pemudi.annisaservice.service.muktamar13;

import id.or.persis.pemudi.annisaservice.dto.muktamar13.PesertaMuktamar13Dto;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.util.Akses;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 10.25
 */

/** Kuota utusan peserta/peninjau Muktamar XIII per wilayah + satu kuota nasional LHK (port Muktamar13Kuota & Muktamar13KuotaController). */
@Service
@Transactional
public class KuotaMuktamar13Service {

    static final String KUOTA = "t_muktamar13_kuota";
    static final int MAKS = 999;
    private static final List<String> JENJANG = List.of("PW", "PD", "PC");

    private final JdbcTemplate jdbc;

    public KuotaMuktamar13Service(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Batas kuota (0 bila tidak ada baris kuota / kode wilayah kosong). */
    public int untuk(String status, String jenjang, String kd) {
        if (kd == null || kd.isBlank()) {
            return 0;
        }
        List<Integer> l = jdbc.queryForList("select " + kolomKuota(status) + " from " + KUOTA + " where jenjang = ? and kd_wilayah = ?",
                Integer.class, jenjang, kd);
        return l.isEmpty() || l.getFirst() == null ? 0 : l.getFirst();
    }

    /** Sama dengan {@link #untuk} tetapi mengunci baris kuota (for update) supaya pendaftaran bersamaan tidak melampaui batas. */
    public int kunci(String status, String jenjang, String kd) {
        if (kd == null || kd.isBlank()) {
            return 0;
        }
        List<Integer> l = jdbc.queryForList("select " + kolomKuota(status) + " from " + KUOTA + " where jenjang = ? and kd_wilayah = ? for update",
                Integer.class, jenjang, kd);
        return l.isEmpty() || l.getFirst() == null ? 0 : l.getFirst();
    }

    public int terpakai(String status, String jenjang, String kd) {
        Integer n;
        if (PesertaMuktamar13Service.LHK.equals(jenjang)) {
            n = jdbc.queryForObject("select count(*) from " + PesertaMuktamar13Service.PESERTA + " where status = ? and utusan = ?", Integer.class,
                    status, jenjang);
        } else if (kd == null || kd.isBlank() || !JENJANG.contains(jenjang)) {
            return 0;
        } else {
            n = jdbc.queryForObject("select count(*) from " + PesertaMuktamar13Service.PESERTA + " where status = ? and utusan = ? and kd_"
                    + jenjang.toLowerCase() + " = ?", Integer.class, status, jenjang, kd);
        }
        return n == null ? 0 : n;
    }

    public PesertaMuktamar13Dto.RingkasanKuota ringkasan(String status, String jenjang, String kd) {
        int kuota = untuk(status, jenjang, kd);
        int terpakai = terpakai(status, jenjang, kd);
        return new PesertaMuktamar13Dto.RingkasanKuota(kuota, terpakai, Math.max(0, kuota - terpakai));
    }

    // ------------------------------------------------------------------ admin

    /** Tabel kuota: LHK, lalu PW → PD → PC berurutan nama, dengan jumlah terpakai per status. */
    @Transactional(readOnly = true)
    public PesertaMuktamar13Dto.HalamanKuota halaman(Jwt jwt) {
        Akses.wajib(jwt, "muktamar13.read");
        Map<String, int[]> kuota = new HashMap<>();
        Map<String, String> ket = new HashMap<>();
        jdbc.query("select jenjang, kd_wilayah, kuota_peserta, kuota_peninjau, keterangan from " + KUOTA, rs -> {
            String k = rs.getString("jenjang") + "|" + rs.getString("kd_wilayah");
            kuota.put(k, new int[]{rs.getInt("kuota_peserta"), rs.getInt("kuota_peninjau")});
            ket.put(k, rs.getString("keterangan"));
        });
        Map<String, Integer> pakai = new HashMap<>();
        for (String j : JENJANG) {
            jdbc.query("select status, kd_" + j.toLowerCase() + " as kode, count(*) as n from " + PesertaMuktamar13Service.PESERTA
                    + " where utusan = ? group by status, kd_" + j.toLowerCase(), rs -> {
                pakai.put(rs.getString("status") + "|" + j + "|" + rs.getString("kode"), rs.getInt("n"));
            }, j);
        }
        jdbc.query("select status, count(*) as n from " + PesertaMuktamar13Service.PESERTA + " where utusan = ? group by status",
                rs -> {
                    pakai.put(rs.getString("status") + "|" + PesertaMuktamar13Service.LHK + "|" + PesertaMuktamar13Service.LHK, rs.getInt("n"));
                }, PesertaMuktamar13Service.LHK);

        List<PesertaMuktamar13Dto.BarisKuota> baris = new ArrayList<>();
        java.util.function.Consumer<String[]> tambah = x -> {
            String k = x[0] + "|" + x[1];
            int[] q = kuota.getOrDefault(k, new int[]{0, 0});
            baris.add(new PesertaMuktamar13Dto.BarisKuota(x[0], x[1], x[2], Integer.parseInt(x[3]), q[0], q[1],
                    pakai.getOrDefault(PesertaMuktamar13Service.PESERTA_ + "|" + k, 0), pakai.getOrDefault(PesertaMuktamar13Service.PENINJAU_ + "|" + k, 0),
                    ket.get(k)));
        };
        tambah.accept(new String[]{PesertaMuktamar13Service.LHK, PesertaMuktamar13Service.LHK, PesertaMuktamar13Service.NAMA_LHK, "0"});
        Map<String, List<String[]>> pd = new HashMap<>();
        jdbc.query("select kd_pd, nama_pd, kd_pw from t_pd order by nama_pd", rs -> {
            pd.computeIfAbsent(rs.getString("kd_pw"), x -> new ArrayList<>()).add(new String[]{rs.getString("kd_pd"), rs.getString("nama_pd")});
        });
        Map<String, List<String[]>> pc = new HashMap<>();
        jdbc.query("select kd_pc, nama_pc, kd_pd from t_pc order by nama_pc", rs -> {
            pc.computeIfAbsent(rs.getString("kd_pd"), x -> new ArrayList<>()).add(new String[]{rs.getString("kd_pc"), rs.getString("nama_pc")});
        });
        jdbc.query("select kd_pw, nama_pw from t_pw order by nama_pw", rs -> {
            String kdPw = rs.getString("kd_pw");
            tambah.accept(new String[]{"PW", kdPw, rs.getString("nama_pw"), "0"});
            for (String[] d : pd.getOrDefault(kdPw, List.of())) {
                tambah.accept(new String[]{"PD", d[0], d[1], "1"});
                for (String[] c : pc.getOrDefault(d[0], List.of())) {
                    tambah.accept(new String[]{"PC", c[0], c[1], "2"});
                }
            }
        });
        var total = new PesertaMuktamar13Dto.TotalKuota(baris.stream().mapToInt(PesertaMuktamar13Dto.BarisKuota::kuotaPeserta).sum(),
                baris.stream().mapToInt(PesertaMuktamar13Dto.BarisKuota::kuotaPeninjau).sum(),
                baris.stream().mapToInt(PesertaMuktamar13Dto.BarisKuota::terpakaiPeserta).sum(),
                baris.stream().mapToInt(PesertaMuktamar13Dto.BarisKuota::terpakaiPeninjau).sum());
        Integer tanpa = jdbc.queryForObject("select count(*) from " + PesertaMuktamar13Service.PESERTA + " where utusan is null", Integer.class);
        return new PesertaMuktamar13Dto.HalamanKuota(baris, bisaUbah(jwt), total, tanpa == null ? 0 : tanpa);
    }

    /** Ubah kuota (superadmin / admin PP). Kode wilayah yang tidak dikenal dilewati; baris baru hanya dibuat bila kuotanya bukan 0. */
    public PesertaMuktamar13Dto.Jumlah ubah(Jwt jwt, PesertaMuktamar13Dto.UbahKuota req) {
        if (!bisaUbah(jwt)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "FORBIDDEN", Akses.PESAN_DITOLAK);
        }
        List<PesertaMuktamar13Dto.NilaiKuota> daftar = req == null || req.kuota() == null ? List.of() : req.kuota();
        for (var n : daftar) {
            if (n == null || n.peserta() == null || n.peninjau() == null || n.peserta() < 0 || n.peninjau() < 0 || n.peserta() > MAKS
                    || n.peninjau() > MAKS) {
                throw PendaftaranMuktamar13Service.salah("Kuota harus berupa angka 0–" + MAKS + ".");
            }
        }
        Map<String, Set<String>> sah = new HashMap<>();
        int diubah = 0;
        for (var n : daftar) {
            String jenjang = n.jenjang() == null ? "" : n.jenjang().strip().toUpperCase();
            String kode = n.kode() == null ? "" : n.kode().strip();
            boolean dikenal = PesertaMuktamar13Service.LHK.equals(jenjang) ? PesertaMuktamar13Service.LHK.equals(kode)
                    : JENJANG.contains(jenjang) && sah.computeIfAbsent(jenjang, this::kodeWilayah).contains(kode);
            if (!dikenal) {
                continue;
            }
            List<int[]> ada = jdbc.query("select kuota_peserta, kuota_peninjau from " + KUOTA + " where jenjang = ? and kd_wilayah = ?",
                    (rs, i) -> new int[]{rs.getInt(1), rs.getInt(2)}, jenjang, kode);
            if (!ada.isEmpty()) {
                if (ada.getFirst()[0] != n.peserta() || ada.getFirst()[1] != n.peninjau()) {
                    jdbc.update("update " + KUOTA + " set kuota_peserta = ?, kuota_peninjau = ?, updated_at = now() where jenjang = ? and kd_wilayah = ?",
                            n.peserta(), n.peninjau(), jenjang, kode);
                    diubah++;
                }
            } else if (n.peserta() > 0 || n.peninjau() > 0) {
                jdbc.update("insert into " + KUOTA + " (jenjang, kd_wilayah, kuota_peserta, kuota_peninjau, created_at, updated_at) "
                        + "values (?, ?, ?, ?, now(), now())", jenjang, kode, n.peserta(), n.peninjau());
                diubah++;
            }
        }
        return new PesertaMuktamar13Dto.Jumlah(diubah, diubah > 0 ? diubah + " kuota wilayah berhasil diperbarui." : "Tidak ada perubahan kuota.");
    }

    public static boolean bisaUbah(Jwt jwt) {
        List<String> roles = jwt == null ? null : jwt.getClaimAsStringList("roles");
        return roles != null && (roles.contains("superadmin") || roles.contains("admin_pp"));
    }

    private Set<String> kodeWilayah(String jenjang) {
        String j = jenjang.toLowerCase();
        return new HashSet<>(jdbc.queryForList("select kd_" + j + " from t_" + j, String.class));
    }

    private static String kolomKuota(String status) {
        return PesertaMuktamar13Service.PENINJAU_.equals(status) ? "kuota_peninjau" : "kuota_peserta";
    }
}
