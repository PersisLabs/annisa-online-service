package id.or.persis.pemudi.annisaservice.service.pkp;

import id.or.persis.pemudi.annisaservice.dto.auth.CakupanWilayah;
import id.or.persis.pemudi.annisaservice.dto.caang.ApprovalHasilDto;
import id.or.persis.pemudi.annisaservice.dto.pkp.PkpDto;
import id.or.persis.pemudi.annisaservice.dto.pkp.PkpRequest;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.service.anggota.CakupanAnggota;
import id.or.persis.pemudi.annisaservice.service.anggota.StorageService;
import id.or.persis.pemudi.annisaservice.service.berkas.BerkasS3;
import id.or.persis.pemudi.annisaservice.service.caang.CaangService;
import id.or.persis.pemudi.annisaservice.service.esyahadah.EsyahadahService;
import id.or.persis.pemudi.annisaservice.service.esyahadah.JenisSyahadah;
import id.or.persis.pemudi.annisaservice.util.Akses;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 04.14
 */

/**
 * Data peserta PKP (t_pkp1) & TAM (t_pkp2). Struktur wilayah peserta diambil dari anggota (NPA), sehingga cakupan
 * mengikuti anggota. Persetujuan berjenjang PC → PD → PW → PP; e-Syahadah & notifikasi setelah PP menyusul (Modul 8e).
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class PkpService {

    static final Set<String> NILAI = Set.of("A", "B", "C", "D");
    private static final Map<String, Integer> BOBOT = Map.of("A", 4, "B", 3, "C", 2, "D", 1);

    private final JdbcTemplate jdbc;
    private final CakupanAnggota cakupanAnggota;
    private final StorageService storage;
    private final EsyahadahService esyahadahService;

    static String sqlPilih(JenisPkp j) {
        String nilai = j.kolomNilai.values().stream().map(k -> "p." + k).collect(Collectors.joining(", "));
        return """
            select p.id, p.npa, c.nama_lengkap, c.email, c.no_telpon, p.lokasi, cast(p.tanggal_pkp as char) tanggal,
                   %s tanggal_selesai, p.status, %s, c.pw, w.nama_pw, c.pd, d.nama_pd, c.pc, pc.nama_pc,
                   cast(p.created_at as char) dibuat, c.foto
            from %s p
                     join t_anggota c on c.npa = p.npa and c.deleted_at is null
                     left join t_pw w on w.kd_pw = c.pw
                     left join t_pd d on d.kd_pd = c.pd
                     left join t_pc pc on pc.kd_pc = c.pc
            where p.deleted_at is null""".formatted(j.tam ? "cast(p.tanggal_pkp_end as char)" : "null", nilai, j.tabel);
    }

    @Transactional(readOnly = true)
    public List<PkpDto> daftar(Jwt jwt, JenisPkp j) {
        Akses.wajib(jwt, j.izin("read"));
        List<Object> isi = new ArrayList<>();
        String w = CaangService.cakupanSql(cakupanAnggota.dari(jwt), isi);
        List<Map<String, Object>> rows = jdbc.queryForList(sqlPilih(j) + w + " order by p.created_at desc, p.id desc", isi.toArray());
        Map<Long, List<PkpDto.Berkas>> berkas = j.tam ? semuaBerkas() : Map.of();
        return rows.stream().map(r -> dto(j, r, berkas.getOrDefault(id(r), List.of()))).toList();
    }

    @Transactional(readOnly = true)
    public PkpDto detail(Jwt jwt, JenisPkp j, long id) {
        Akses.wajib(jwt, j.izin("read"));
        return dto(j, baris(j, cakupanAnggota.dari(jwt), id), j.tam ? berkas(id) : List.of());
    }

    public PkpDto ubah(Jwt jwt, JenisPkp j, long id, PkpRequest req) {
        Akses.wajib(jwt, j.izin("update"));
        CakupanWilayah c = cakupanAnggota.dari(jwt);
        baris(j, c, id);
        Map<String, Object> kolom = siapkan(j, req);
        if (!kolom.isEmpty()) {
            kolom.put("updated_at", Timestamp.valueOf(LocalDateTime.now()));
            List<Object> isi = new ArrayList<>(kolom.values());
            isi.add(id);
            jdbc.update("update " + j.tabel + " set " + kolom.keySet().stream().map(k -> k + " = ?").collect(Collectors.joining(", "))
                    + " where id = ? and deleted_at is null", isi.toArray());
            log.info("{} {} diubah oleh {}", j.label, id, jwt.getSubject());
            // Nilai dilengkapi setelah disetujui PP → terbitkan e-Syahadah PKP (sekali).
            terbitkanSyahadah(j, baris(j, c, id));
        }
        return detail(jwt, j, id);
    }

    public void hapus(Jwt jwt, JenisPkp j, long id) {
        Akses.wajib(jwt, j.izin("delete"));
        baris(j, cakupanAnggota.dari(jwt), id);
        jdbc.update("update " + j.tabel + " set deleted_at = ? where id = ? and deleted_at is null",
                Timestamp.valueOf(LocalDateTime.now()), id);
        log.info("{} {} dihapus oleh {}", j.label, id, jwt.getSubject());
    }

    /** Setujui ke jenjang pengguna; status tidak pernah mundur. */
    public ApprovalHasilDto setujui(Jwt jwt, JenisPkp j, List<Long> ids) {
        Akses.wajib(jwt, j.izin("approve"));
        if (ids == null || ids.isEmpty()) {
            throw salah("ID_KOSONG", "Pilih minimal satu peserta.");
        }
        CakupanWilayah c = cakupanAnggota.dari(jwt);
        int level = CaangService.levelUser(c);
        if (level > 3) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "TINGKAT_TIDAK_BERWENANG",
                    "Persetujuan " + j.label + " hanya oleh pimpinan PC, PD, PW, atau PP.");
        }
        List<String> urut = CaangService.STATUS;
        String target = urut.get(4 - level);
        List<Long> ok = new ArrayList<>();
        List<ApprovalHasilDto.Dilewati> lewat = new ArrayList<>();
        Timestamp now = Timestamp.valueOf(LocalDateTime.now());
        for (Long id : ids.stream().distinct().toList()) {
            List<Map<String, Object>> r = cari(j, c, id);
            if (r.isEmpty()) {
                lewat.add(new ApprovalHasilDto.Dilewati(id, "Tidak ditemukan atau di luar cakupan."));
                continue;
            }
            String status = teks(r.getFirst().get("status"));
            if (urut.indexOf(status) >= urut.indexOf(target)) {
                lewat.add(new ApprovalHasilDto.Dilewati(id, "Sudah berstatus " + status + "."));
                continue;
            }
            jdbc.update("update " + j.tabel + " set status = ?, updated_at = ? where id = ?", target, now, id);
            ok.add(id);
            Map<String, Object> baru = new java.util.HashMap<>(r.getFirst());
            baru.put("status", target);
            terbitkanSyahadah(j, baru);
        }
        log.info("{} {} disetujui {} oleh {}", j.label, ok, target, jwt.getSubject());
        return new ApprovalHasilDto(target, ok, lewat);
    }

    @Transactional(readOnly = true)
    public BerkasS3.Unduhan unduh(Jwt jwt, JenisPkp j, long id, long berkasId) {
        Akses.wajib(jwt, j.izin("read"));
        if (!j.tam) {
            throw BerkasS3.tidakAda();
        }
        baris(j, cakupanAnggota.dari(jwt), id);
        List<Map<String, Object>> f = jdbc.queryForList("select path from t_pkp2_file where id = ? and id_pkp2 = ?", berkasId, id);
        String path = f.isEmpty() ? null : teks(f.getFirst().get("path"));
        if (path == null || path.isBlank()) {
            throw BerkasS3.tidakAda();
        }
        return new BerkasS3.Unduhan(path, BerkasS3.tipeKonten(path), BerkasS3.ambil(storage, "tam_file/" + path));
    }

    // ------------------------------------------------------------------ bantuan

    /** A=4, B=3, C=2, D=1; lulus bila rata-rata ≥ 2 dan tanpa D. BELUM bila ada nilai kosong/tidak dikenal. */
    /**
     * e-Syahadah PKP / TAM terbit sekali saat peserta berstatus disetujui PP dan nilainya lengkap; email
     * berlampiran PDF + WhatsApp hasil (lulus / belum lulus) dikirim setelah commit.
     */
    private void terbitkanSyahadah(JenisPkp j, Map<String, Object> r) {
        if (!"APPROVED_BY_PP".equals(teks(r.get("status")))) {
            return;
        }
        JenisSyahadah js = j.tam ? JenisSyahadah.TAM : JenisSyahadah.PKP1;
        List<String> nilai = j.kolomNilai.values().stream().map(k -> teks(r.get(k))).toList();
        String ref = String.valueOf(id(r));
        if ("BELUM".equals(kelulusan(nilai)) || esyahadahService.sudahTerbit(js, ref)) {
            return;
        }
        // Terbit sekaligus mencatat riwayat tafiq & level bila lulus; notifikasi setelah commit.
        long sid = esyahadahService.terbitkan(js, ref, null, null);
        esyahadahService.kirimSetelahCommit(js, sid, true);
    }

    public static String kelulusan(List<String> nilai) {
        if (nilai.isEmpty() || nilai.stream().anyMatch(n -> n == null || !NILAI.contains(n))) {
            return "BELUM";
        }
        if (nilai.contains("D")) {
            return "TIDAK_LULUS";
        }
        double rata = nilai.stream().mapToInt(BOBOT::get).average().orElse(0);
        return rata >= 2 ? "LULUS" : "TIDAK_LULUS";
    }

    Map<String, Object> siapkan(JenisPkp j, PkpRequest req) {
        if (req == null) {
            throw salah("DATA_TIDAK_VALID", "Data peserta kosong.");
        }
        List<String> galat = new ArrayList<>();
        Map<String, Object> k = new LinkedHashMap<>();
        if (req.lokasi() != null) {
            String l = req.lokasi().trim();
            if (l.isEmpty()) {
                galat.add("Lokasi wajib diisi.");
            } else if (l.length() > 50) {
                galat.add("Lokasi maksimal 50 karakter.");
            }
            k.put("lokasi", l);
        }
        LocalDate mulai = tanggal(req.tanggal(), "Tanggal", galat);
        if (mulai != null) {
            // Teks yyyy-MM-dd: MySQL menyimpannya 00:00:00 tanpa konversi zona waktu JVM ↔ koneksi.
            k.put("tanggal_pkp", mulai.toString());
        }
        if (j.tam) {
            LocalDate selesai = tanggal(req.tanggalSelesai(), "Tanggal selesai", galat);
            if (selesai != null) {
                k.put("tanggal_pkp_end", selesai.toString());
                if (mulai != null && selesai.isBefore(mulai)) {
                    galat.add("Tanggal selesai tidak boleh sebelum tanggal mulai.");
                }
            }
        }
        if (req.nilai() != null) {
            req.nilai().forEach((kunci, v) -> {
                String kolom = j.kolomNilai.get(kunci);
                if (kolom == null) {
                    galat.add("Nilai " + kunci + " tidak dikenal.");
                    return;
                }
                String n = v == null ? "" : v.trim().toUpperCase();
                if (!n.isEmpty() && !NILAI.contains(n)) {
                    galat.add("Nilai " + kunci + " harus A, B, C, atau D.");
                    return;
                }
                k.put(kolom, n.isEmpty() ? null : n);
            });
        }
        if (!galat.isEmpty()) {
            throw salah("DATA_TIDAK_VALID", "Data " + j.label + " belum valid: " + String.join(" ", galat));
        }
        return k;
    }

    private static LocalDate tanggal(String s, String label, List<String> galat) {
        if (s == null || s.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(s.trim().length() > 10 ? s.trim().substring(0, 10) : s.trim());
        } catch (DateTimeParseException e) {
            galat.add(label + " harus berformat yyyy-MM-dd.");
            return null;
        }
    }

    private List<Map<String, Object>> cari(JenisPkp j, CakupanWilayah c, long id) {
        List<Object> isi = new ArrayList<>();
        String w = CaangService.cakupanSql(c, isi);
        isi.add(id);
        return jdbc.queryForList(sqlPilih(j) + w + " and p.id = ?", isi.toArray());
    }

    private Map<String, Object> baris(JenisPkp j, CakupanWilayah c, long id) {
        List<Map<String, Object>> r = cari(j, c, id);
        if (r.isEmpty()) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "PESERTA_TIDAK_ADA",
                    "Data " + j.label + " tidak ditemukan atau di luar cakupan wilayah ukhti.");
        }
        return r.getFirst();
    }

    private Map<Long, List<PkpDto.Berkas>> semuaBerkas() {
        Map<Long, List<PkpDto.Berkas>> m = new LinkedHashMap<>();
        jdbc.queryForList("select id, id_pkp2, path, filetype from t_pkp2_file order by id")
                .forEach(r -> m.computeIfAbsent(((Number) r.get("id_pkp2")).longValue(), x -> new ArrayList<>()).add(berkasDto(r)));
        return m;
    }

    private List<PkpDto.Berkas> berkas(long id) {
        return jdbc.queryForList("select id, id_pkp2, path, filetype from t_pkp2_file where id_pkp2 = ? order by id", id)
                .stream().map(PkpService::berkasDto).toList();
    }

    /** Surat rekomendasi berupa PDF/DOC; bukti transfer berupa gambar (aturan unggah lama). */
    static PkpDto.Berkas berkasDto(Map<String, Object> r) {
        String tipe = teks(r.get("filetype"));
        String t = tipe == null ? "" : tipe.toLowerCase();
        String jenis = t.equals("pdf") || t.startsWith("doc") ? "SURAT_REKOMENDASI" : "BUKTI_TRANSFER";
        return new PkpDto.Berkas(((Number) r.get("id")).longValue(), jenis, teks(r.get("path")));
    }

    static PkpDto dto(JenisPkp j, Map<String, Object> r, List<PkpDto.Berkas> berkas) {
        Map<String, String> nilai = new LinkedHashMap<>();
        j.kolomNilai.forEach((kunci, kolom) -> nilai.put(kunci, teks(r.get(kolom))));
        return new PkpDto(id(r), teks(r.get("npa")), teks(r.get("nama_lengkap")), teks(r.get("email")),
                teks(r.get("no_telpon")), teks(r.get("lokasi")), tanggalTeks(r.get("tanggal")),
                tanggalTeks(r.get("tanggal_selesai")), teks(r.get("status")), nilai,
                kelulusan(new ArrayList<>(nilai.values())), teks(r.get("pw")), teks(r.get("nama_pw")), teks(r.get("pd")),
                teks(r.get("nama_pd")), teks(r.get("pc")), teks(r.get("nama_pc")), teks(r.get("dibuat")),
                j.tam ? berkas : null, teks(r.get("foto")));
    }

    private static long id(Map<String, Object> r) {
        return ((Number) r.get("id")).longValue();
    }

    private static String teks(Object v) {
        return v == null ? null : v.toString();
    }

    /** Tanggal MySQL (bisa 0000-00-00) → yyyy-MM-dd atau null. */
    static String tanggalTeks(Object v) {
        String s = teks(v);
        if (s == null || s.length() < 10 || s.startsWith("0000")) {
            return null;
        }
        return s.substring(0, 10);
    }

    private static BusinessException salah(String kode, String pesan) {
        return new BusinessException(HttpStatus.BAD_REQUEST, kode, pesan);
    }
}
