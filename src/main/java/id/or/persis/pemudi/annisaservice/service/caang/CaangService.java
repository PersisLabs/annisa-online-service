package id.or.persis.pemudi.annisaservice.service.caang;

import id.or.persis.pemudi.annisaservice.config.WhatsAppConfig;
import id.or.persis.pemudi.annisaservice.dto.auth.CakupanWilayah;
import id.or.persis.pemudi.annisaservice.dto.caang.ApprovalHasilDto;
import id.or.persis.pemudi.annisaservice.dto.caang.CaangDto;
import id.or.persis.pemudi.annisaservice.dto.caang.CaangRequest;
import id.or.persis.pemudi.annisaservice.dto.caang.KelulusanHasilDto;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.service.anggota.CakupanAnggota;
import id.or.persis.pemudi.annisaservice.service.anggota.StorageService;
import id.or.persis.pemudi.annisaservice.service.auth.CakupanResolver;
import id.or.persis.pemudi.annisaservice.service.berkas.BerkasS3;
import java.util.Locale;
import java.io.IOException;
import org.springframework.web.multipart.MultipartFile;
import id.or.persis.pemudi.annisaservice.service.berkas.FotoProfil;
import id.or.persis.pemudi.annisaservice.service.esyahadah.EsyahadahService;
import id.or.persis.pemudi.annisaservice.service.infaq.AturanInfaq;
import id.or.persis.pemudi.annisaservice.service.esyahadah.JenisSyahadah;
import id.or.persis.pemudi.annisaservice.service.mail.MailService;
import id.or.persis.pemudi.annisaservice.service.whatsapp.WhatsAppService;
import id.or.persis.pemudi.annisaservice.util.Akses;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Year;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 23/12/26
 * Time: 05.00
 */

/**
 * Data calon anggota (t_caang) & pendaftar pra ma'ruf (t_muhadloroh): persetujuan berjenjang PC → PD → PW → PP
 * (lihat {@link JenisCalon}). Khusus caang ada penetapan kelulusan: caang yang lulus
 * menjadi anggota baru dengan NPA dari t_temp_last_npa, sama seperti ApprovalCaangProcessor aplikasi lama.
 */
@Log4j2
@Service
@Transactional
@RequiredArgsConstructor
public class CaangService {

    static final String KOSONG = "\u0000";
    /** Kelulusan memakai izin ubah anggota (anggota.update_all/pw/pd/pc), seperti aplikasi lama. */
    static final String IZIN_KELULUSAN = "anggota.update_";

    public static final List<String> STATUS = List.of("INIT", "APPROVED_BY_PC", "APPROVED_BY_PD", "APPROVED_BY_PW", "APPROVED_BY_PP");
    static final List<String> GOL_DARAH = List.of("A", "B", "AB", "O", "-");
    static final String FOTO_DEFAULT = "default.png";

    /** Aturan masa aktif KTA aplikasi lama (ApprovalCaangProcessor). */
    static final int TAHUN_AMBANG = 1987;
    static final LocalDate MASA_AKTIF_BATAS = LocalDate.of(2026, 12, 30);
    static final int TAMBAH_TAHUN = 41;

    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final Pattern TELEPON = Pattern.compile("^[0-9+()\\-\\s]{6,15}$");
    private static final List<String> LABEL_WILAYAH = List.of("Provinsi", "Kota/kabupaten", "Kecamatan", "Desa");
    private static final List<String> TABEL_WILAYAH = List.of("t_provinsi", "t_kabupaten", "t_kecamatan", "t_desa");
    private static final List<String> INDUK_WILAYAH = List.of("", "provinsi_id", "kabupaten_id", "kecamatan_id");

    /** Kolom id diberi alias id_caang dan kelulusan null untuk muhadloroh, agar pemetaan DTO sama. */
    static String sqlPilih(JenisCalon j) {
        return """
            select c.%s id_caang, c.nama_lengkap, c.email, c.tempat_lahir, cast(c.tanggal_lahir as char) tanggal_lahir,
                   c.pekerjaan, c.status_merital, c.gol_darah, c.pendidikan_terakhir, mp.pendidikan n_pendidikan,
                   c.no_telpon, c.no_telpon2, c.alamat, c.provinsi, pr.nama n_provinsi, c.kota, kb.nama n_kota,
                   c.kecamatan, kc.nama n_kecamatan, c.desa, ds.nama n_desa, c.pw, w.nama_pw n_pw, c.pd, d.nama_pd n_pd,
                   c.pc, pc.nama_pc n_pc, c.pj, c.nama_pj, c.tempat_maruf,
                   cast(c.tanggal_maruf_start as char) maruf_mulai, cast(c.tanggal_maruf_end as char) maruf_selesai,
                   cast(c.reg_date as char) reg_date, c.status, %s status_kelulusan, c.foto
            from %s c
                     left join t_master_pendidikan mp on mp.id_tingkat_pendidikan = c.pendidikan_terakhir
                     left join t_provinsi pr on pr.id = c.provinsi
                     left join t_kabupaten kb on kb.id = c.kota
                     left join t_kecamatan kc on kc.id = c.kecamatan
                     left join t_desa ds on ds.id = c.desa
                     left join t_pw w on w.kd_pw = c.pw
                     left join t_pd d on d.kd_pd = c.pd
                     left join t_pc pc on pc.kd_pc = c.pc
            where c.deleted_at is null""".formatted(j.kolomId, j.adaKelulusan ? "c.status_kelulusan" : "null", j.tabel);
    }

    private final JdbcTemplate jdbc;
    private final CakupanAnggota cakupanAnggota;
    private final WhatsAppService whatsAppService;
    private final WhatsAppConfig whatsAppConfig;
    private final MailService mailService;
    private final EsyahadahService esyahadahService;
    private final StorageService storage;

    // ------------------------------------------------------------------ baca

    @Transactional(readOnly = true)
    public List<CaangDto> daftar(Jwt jwt, JenisCalon j) {
        Akses.wajib(jwt, j.izin("read"));
        List<Object> isi = new ArrayList<>();
        String w = cakupanSql(cakupanAnggota.dari(jwt), isi);
        return jdbc.queryForList(sqlPilih(j) + w + " order by c.reg_date desc, c." + j.kolomId + " desc", isi.toArray())
                .stream().map(r -> dto(j, r, false)).toList();
    }

    @Transactional(readOnly = true)
    public CaangDto detail(Jwt jwt, JenisCalon j, long id) {
        Akses.wajib(jwt, j.izin("read"));
        return dto(j, baris(j, cakupanAnggota.dari(jwt), id), true);
    }

    /**
     * Kunci S3 foto calon (izin read + cakupan sama dengan detail); {@code null} bila foto kosong / bawaan.
     */
    @Transactional(readOnly = true)
    public String kunciFoto(Jwt jwt, JenisCalon j, long id) {
        Akses.wajib(jwt, j.izin("read"));
        String foto = teks(baris(j, cakupanAnggota.dari(jwt), id).get("foto"));
        if (foto == null || foto.isBlank() || FOTO_DEFAULT.equals(foto) || foto.contains("/") || foto.contains("..")) {
            return null;
        }
        return PendaftaranCalonService.folderFoto(j) + foto;
    }

    // ------------------------------------------------------------------ ubah & hapus

    public CaangDto ubah(Jwt jwt, JenisCalon j, long id, CaangRequest req) {
        Akses.wajib(jwt, j.izin("update"));
        CakupanWilayah c = cakupanAnggota.dari(jwt);
        baris(j, c, id);
        Map<String, Object> kolom = siapkan(j, req, id);
        if (!mencakup(c, (String) kolom.get("pw"), (String) kolom.get("pd"), (String) kolom.get("pc"), (String) kolom.get("pj"))) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "DI_LUAR_CAKUPAN",
                    "Afwan, struktur baru " + j.label.toLowerCase() + " ini di luar cakupan wilayah ukhti.");
        }
        kolom.put("last_updated", Timestamp.valueOf(LocalDateTime.now()));
        List<Object> isi = new ArrayList<>(kolom.values());
        isi.add(id);
        jdbc.update("update " + j.tabel + " set " + kolom.keySet().stream().map(k -> k + " = ?").collect(Collectors.joining(", "))
                + " where " + j.kolomId + " = ? and deleted_at is null", isi.toArray());
        log.info("{} {} diubah oleh {}", j.label, id, jwt.getSubject());
        return dto(j, baris(j, c, id), true);
    }

    /**
     * Ganti foto calon (seperti Laravel updateImageProfile): JPG/PNG ≤ 8 MB dipotong 3:4, disimpan ke
     * images/caang/ atau images/muhadoroh/; foto lama dihapus setelah yang baru tersimpan.
     */
    public CaangDto gantiFoto(Jwt jwt, JenisCalon j, long id, MultipartFile file) {
        Akses.wajib(jwt, j.izin("update"));
        CakupanWilayah c = cakupanAnggota.dari(jwt);
        Map<String, Object> b = baris(j, c, id);
        if (file == null || file.isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "FOTO_WAJIB", "Foto wajib dipilih.");
        }
        if (file.getSize() > FotoProfil.MAKS_BYTE) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "FOTO_TERLALU_BESAR", "Ukuran foto maksimal 8 MB.");
        }
        byte[] isi;
        try {
            isi = FotoProfil.olah(file.getBytes());
        } catch (IOException e) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "FOTO_TIDAK_VALID", "Foto tidak dapat dibaca. Gunakan JPG atau PNG.");
        }
        String nama = namaFoto(j, teks(b.get("nama_lengkap")), LocalDateTime.now());
        String folder = PendaftaranCalonService.folderFoto(j);
        BerkasS3.simpan(storage, folder + nama, isi, "image/jpeg");
        jdbc.update("update " + j.tabel + " set foto = ?, last_updated = ? where " + j.kolomId + " = ? and deleted_at is null",
                nama, Timestamp.valueOf(LocalDateTime.now()), id);
        String lama = teks(b.get("foto"));
        if (lama != null && !lama.isBlank() && !FOTO_DEFAULT.equals(lama) && !lama.equals(nama)
                && !lama.contains("/") && !lama.contains("..")) {
            try {
                BerkasS3.hapus(storage, folder + lama);
            } catch (BusinessException e) {
                log.warn("Foto lama {} gagal dihapus: {}", lama, e.getMessage());
            }
        }
        log.info("Foto {} {} diganti oleh {}", j.label, id, jwt.getSubject());
        return dto(j, baris(j, c, id), true);
    }

    /** CAANG_NAMA_LENGKAP_25122026_061600.JPG (pola nama berkas pendaftaran). */
    static String namaFoto(JenisCalon j, String nama, LocalDateTime w) {
        String n = (nama == null ? "" : nama).toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]+", "_").replaceAll("^_+|_+$", "");
        if (n.length() > 60) {
            n = n.substring(0, 60);
        }
        return (j == JenisCalon.CAANG ? "CAANG_" : "MUHADLOROH_") + n + "_"
                + w.format(java.time.format.DateTimeFormatter.ofPattern("ddMMyyyy_HHmmss")) + ".JPG";
    }

    public void hapus(Jwt jwt, JenisCalon j, long id) {
        Akses.wajib(jwt, j.izin("delete"));
        baris(j, cakupanAnggota.dari(jwt), id);
        jdbc.update("update " + j.tabel + " set deleted_at = ? where " + j.kolomId + " = ? and deleted_at is null",
                Timestamp.valueOf(LocalDateTime.now()), id);
        log.info("{} {} dihapus oleh {}", j.label, id, jwt.getSubject());
    }

    // ------------------------------------------------------------------ approval

    /**
     * Setujui caang ke jenjang pengguna (PC/PD/PW/PP). Kode unit penyetuju dicatat di kolom tingkatnya. Status tidak
     * pernah mundur: caang yang sudah berada di jenjang yang sama atau lebih tinggi dilewati.
     */
    public ApprovalHasilDto setujui(Jwt jwt, JenisCalon j, List<Long> ids) {
        Akses.wajib(jwt, j.izin("update"));
        if (ids == null || ids.isEmpty()) {
            throw salah("ID_KOSONG", "Pilih minimal satu data.");
        }
        CakupanWilayah c = cakupanAnggota.dari(jwt);
        int level = levelUser(c);
        if (level > 3) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "TINGKAT_TIDAK_BERWENANG",
                    "Persetujuan " + j.label.toLowerCase() + " hanya oleh pimpinan PC, PD, PW, atau PP.");
        }
        String target = STATUS.get(4 - level);
        String kolomUnit = switch (level) {
            case 1 -> "pw";
            case 2 -> "pd";
            case 3 -> "pc";
            default -> null;
        };
        String kodeUnit = switch (level) {
            case 1 -> c.getPw();
            case 2 -> c.getPd();
            case 3 -> c.getPc();
            default -> null;
        };
        if (kolomUnit != null && (kodeUnit == null || kodeUnit.isBlank())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "UNIT_TIDAK_DIKETAHUI",
                    "Data " + kolomUnit.toUpperCase() + " ukhti belum terisi, persetujuan tidak dapat dicatat.");
        }

        List<Long> ok = new ArrayList<>();
        List<ApprovalHasilDto.Dilewati> lewat = new ArrayList<>();
        List<Map<String, Object>> diberitahu = new ArrayList<>();
        Timestamp now = Timestamp.valueOf(LocalDateTime.now());
        for (Long id : ids.stream().distinct().toList()) {
            List<Map<String, Object>> r = cari(j, c, id);
            if (r.isEmpty()) {
                lewat.add(new ApprovalHasilDto.Dilewati(id, "Tidak ditemukan atau di luar cakupan."));
                continue;
            }
            String status = teks(r.getFirst().get("status"));
            if (STATUS.indexOf(status) >= STATUS.indexOf(target)) {
                lewat.add(new ApprovalHasilDto.Dilewati(id, "Sudah berstatus " + status + "."));
                continue;
            }
            if (kolomUnit == null) {
                jdbc.update("update " + j.tabel + " set status = ?, last_updated = ? where " + j.kolomId + " = ?", target, now, id);
                if (j.adaKelulusan) {
                    diberitahu.add(r.getFirst());
                } else {
                    // Muhadloroh disetujui PP: terbit e-Syahadah pra ma'ruf (email berlampiran PDF + WhatsApp).
                    long sid = esyahadahService.terbitkan(JenisSyahadah.PRAMARUF, String.valueOf(id),
                            teks(r.getFirst().get("tempat_maruf")), EsyahadahService.tanggalDb(r.getFirst().get("maruf_mulai")));
                    esyahadahService.kirimSetelahCommit(JenisSyahadah.PRAMARUF, sid, true);
                }
            } else {
                jdbc.update("update " + j.tabel + " set status = ?, " + kolomUnit + " = ?, last_updated = ? where " + j.kolomId + " = ?",
                        target, kodeUnit, now, id);
            }
            ok.add(id);
        }
        log.info("{} {} disetujui {} oleh {}", j.label, ok, target, jwt.getSubject());
        setelahCommit(() -> diberitahu.forEach(r -> wa(teks(r.get("no_telpon")), pesanApprovedPp(teks(r.get("nama_lengkap"))))));
        return new ApprovalHasilDto(target, ok, lewat);
    }

    // ------------------------------------------------------------------ kelulusan

    public KelulusanHasilDto tetapkanKelulusan(Jwt jwt, long id, String status) {
        JenisCalon j = JenisCalon.CAANG;
        Akses.wajibSalahSatu(jwt, IZIN_KELULUSAN);
        String s = bersih(status).toUpperCase();
        if (!s.equals("LULUS") && !s.equals("TIDAK_LULUS")) {
            throw salah("KELULUSAN_TIDAK_VALID", "Status kelulusan harus LULUS atau TIDAK_LULUS.");
        }
        Map<String, Object> r = baris(j, cakupanAnggota.dari(jwt), id);
        if (!"APPROVED_BY_PP".equals(teks(r.get("status")))) {
            throw salah("BELUM_DISETUJUI_PP", "Status kelulusan hanya bisa ditetapkan setelah disetujui PP.");
        }
        String nama = teks(r.get("nama_lengkap"));
        String telp = teks(r.get("no_telpon"));
        if (s.equals("TIDAK_LULUS")) {
            jdbc.update("update t_caang set status_kelulusan = 'TIDAK_LULUS', last_updated = ? where id_caang = ?",
                    Timestamp.valueOf(LocalDateTime.now()), id);
            log.info("Caang {} ditetapkan tidak lulus oleh {}", id, jwt.getSubject());
            setelahCommit(() -> wa(telp, pesanTidakLulus(nama)));
            return new KelulusanHasilDto(id, s, null, null);
        }

        cekSiapJadiAnggota(r);
        String npa = npaBerikutnya();
        String idAnggota = UUID.randomUUID().toString().replace("-", "");
        sisipAnggota(r, idAnggota, npa, jwt.getSubject());
        salinRiwayat(id, idAnggota, jwt.getSubject());
        String foto = teks(r.get("foto"));
        setelahCommit(() -> salinFotoKeAnggota(foto));
        Timestamp now = Timestamp.valueOf(LocalDateTime.now());
        jdbc.update("update t_caang set status_kelulusan = 'LULUS', last_updated = ?, deleted_at = ? where id_caang = ?", now, now, id);
        log.info("Caang {} lulus menjadi anggota {} (NPA {}) oleh {}", id, idAnggota, npa, jwt.getSubject());

        String email = teks(r.get("email"));
        Map<String, Object> unit = jdbc.queryForList("""
                select w.nama_pw, d.nama_pd, c.nama_pc from t_anggota a left join t_pw w on w.kd_pw = a.pw
                left join t_pd d on d.kd_pd = a.pd left join t_pc c on c.kd_pc = a.pc where a.id_anggota = ?""", idAnggota)
                .stream().findFirst().orElse(Map.of());
        String pw = teks(unit.get("nama_pw"));
        String pd = teks(unit.get("nama_pd"));
        String pc = teks(unit.get("nama_pc"));
        setelahCommit(() -> sambut(nama, npa, telp, email, pw, pd, pc));
        // e-Syahadah ma'ruf: dikirim lewat email (WhatsApp sambutan sudah dikirim di atas).
        long sid = esyahadahService.terbitkan(JenisSyahadah.MARUF, idAnggota, teks(r.get("tempat_maruf")),
                EsyahadahService.tanggalDb(r.get("maruf_mulai")));
        esyahadahService.kirimSetelahCommit(JenisSyahadah.MARUF, sid, false);
        return new KelulusanHasilDto(id, s, npa, idAnggota);
    }

    /** Kolom t_anggota lebih sempit dan NOT NULL; data yang tidak muat harus dirapikan dulu lewat ubah data. */
    static void cekSiapJadiAnggota(Map<String, Object> r) {
        List<String> galat = new ArrayList<>();
        maks(galat, r, "nama_lengkap", "Nama", 50);
        maks(galat, r, "tempat_lahir", "Tempat lahir", 50);
        maks(galat, r, "pekerjaan", "Pekerjaan", 25);
        maks(galat, r, "email", "Email", 50);
        maks(galat, r, "alamat", "Alamat", 100);
        if (teks(r.get("status_merital")) == null) {
            galat.add("Status merital belum diisi.");
        }
        if (tanggal(teks(r.get("tanggal_lahir"))) == null) {
            galat.add("Tanggal lahir belum valid.");
        }
        if (teks(r.get("pc")) == null) {
            galat.add("PC belum diisi.");
        }
        if (!galat.isEmpty()) {
            throw salah("DATA_BELUM_LENGKAP", "Rapikan data calon anggota terlebih dahulu: " + String.join(" ", galat));
        }
    }

    private static void maks(List<String> galat, Map<String, Object> r, String kolom, String label, int maks) {
        String v = teks(r.get(kolom));
        if (v == null) {
            galat.add(label + " belum diisi.");
        } else if (v.length() > maks) {
            galat.add(label + " maksimal " + maks + " karakter.");
        }
    }

    /** NPA berikutnya {@code yy.nnnn}; penghitung direset tiap tahun dan NPA yang sudah dipakai dilewati. */
    String npaBerikutnya() {
        int tahun = Year.now().getValue();
        String yy = String.format("%02d", tahun % 100);
        List<Map<String, Object>> r = jdbc.queryForList("select id, year, counter from t_temp_last_npa order by id limit 1 for update");
        long idTemp;
        int counter;
        if (r.isEmpty()) {
            jdbc.update("insert into t_temp_last_npa (npa, year, prefix, suffix, counter) values (?, ?, ?, ?, 0)",
                    yy + ".0000", String.valueOf(tahun), yy, "0000");
            r = jdbc.queryForList("select id, year, counter from t_temp_last_npa order by id limit 1 for update");
        }
        idTemp = ((Number) r.getFirst().get("id")).longValue();
        int tahunTersimpan = Integer.parseInt(String.valueOf(r.getFirst().get("year")).trim());
        counter = tahunTersimpan < tahun ? 0 : ((Number) r.getFirst().get("counter")).intValue();
        String npa;
        do {
            counter++;
            npa = yy + "." + String.format("%04d", counter);
        } while (hitung("select count(*) from t_anggota where npa = ?", npa) > 0);
        jdbc.update("update t_temp_last_npa set npa = ?, year = ?, prefix = ?, suffix = ?, counter = ? where id = ?",
                npa, String.valueOf(tahun), yy, String.format("%04d", counter), counter, idTemp);
        return npa;
    }

    static LocalDate masaAktif(LocalDate lahir) {
        return lahir.getYear() >= TAHUN_AMBANG ? MASA_AKTIF_BATAS : lahir.plusYears(TAMBAH_TAHUN);
    }

    private void sisipAnggota(Map<String, Object> r, String idAnggota, String npa, String oleh) {
        LocalDate lahir = tanggal(teks(r.get("tanggal_lahir")));
        Timestamp now = Timestamp.valueOf(LocalDateTime.now());
        Map<String, Object> k = new LinkedHashMap<>();
        k.put("id_anggota", idAnggota);
        k.put("npa", npa);
        k.put("nama_lengkap", teks(r.get("nama_lengkap")));
        k.put("tempat_lahir", teks(r.get("tempat_lahir")));
        k.put("tanggal_lahir", java.sql.Date.valueOf(lahir));
        k.put("status_merital", teks(r.get("status_merital")));
        k.put("pekerjaan", teks(r.get("pekerjaan")));
        k.put("provinsi", teks(r.get("provinsi")));
        k.put("kota", teks(r.get("kota")));
        k.put("kecamatan", teks(r.get("kecamatan")));
        k.put("desa", teks(r.get("desa")));
        k.put("gol_darah", teks(r.get("gol_darah")));
        k.put("email", teks(r.get("email")));
        k.put("no_telpon", teks(r.get("no_telpon")));
        k.put("no_telpon2", r.get("no_telpon2") == null ? "" : r.get("no_telpon2"));
        k.put("alamat", teks(r.get("alamat")));
        k.put("jenis_keanggotaan", "BIASA");
        k.put("status_aktif", "ACTIVE");
        k.put("status_her", "SUDAH_BAYAR");
        String foto = teks(r.get("foto"));
        k.put("foto", foto == null || foto.length() > 100 ? FOTO_DEFAULT : foto);
        k.put("id_otonom", 0);
        k.put("reg_date", now);
        k.put("tanggal_mulai_infaq", java.sql.Date.valueOf(AturanInfaq.tanggalMulai(now.toLocalDateTime())));
        k.put("created_date", now);
        k.put("last_updated", now);
        k.put("created_by", oleh);
        k.put("updated_by", oleh);
        if (r.get("pendidikan_terakhir") != null) {
            k.put("pendidikan_terakhir", r.get("pendidikan_terakhir"));
        }
        k.put("level_tafiq", 0);
        k.put("masa_aktif_kta", java.sql.Date.valueOf(masaAktif(lahir)));
        // PD & PW belum terisi bila caang langsung disetujui PP: turunkan dari master PC.
        String pd = teks(r.get("pd"));
        String pw = teks(r.get("pw"));
        if (pd == null || pw == null) {
            List<Map<String, Object>> m = jdbc.queryForList(
                    "select c.kd_pd, d.kd_pw from t_pc c left join t_pd d on d.kd_pd = c.kd_pd where c.kd_pc = ?", r.get("pc"));
            if (!m.isEmpty()) {
                pd = pd != null ? pd : teks(m.getFirst().get("kd_pd"));
                pw = pw != null ? pw : teks(m.getFirst().get("kd_pw"));
            }
        }
        k.put("pw", pw);
        k.put("pd", pd);
        k.put("pc", r.get("pc"));
        k.put("pj", r.get("pj"));
        k.put("nama_pj", r.get("nama_pj"));
        jdbc.update("insert into t_anggota (" + String.join(", ", k.keySet()) + ") values ("
                + k.keySet().stream().map(x -> "?").collect(Collectors.joining(", ")) + ")", k.values().toArray());
    }

    /** Salin riwayat keluarga, pendidikan, dan organisasi caang ke anggota baru (seperti SalinRiwayatDiri). */
    private void salinRiwayat(long idCaang, String idAnggota, String oleh) {
        Timestamp now = Timestamp.valueOf(LocalDateTime.now());
        jdbc.update("""
                insert into t_anggota_keluarga (id_anggota, nama_keluarga, hubungan, jumlah_anak, alamat, keterangan,
                                                status_anggota, created_at, created_by, deleted)
                select ?, coalesce(nullif(nama_keluarga, ''), '-'), hubungan, jumlah_anak, alamat, keterangan, status_anggota, ?, ?, 0
                from t_caang_keluarga where id_caang = ? and deleted_at is null""", idAnggota, now, oleh, idCaang);
        jdbc.update("""
                insert into t_anggota_pendidikan (id_anggota, id_master_pendidikan, instansi, jurusan, tahun_masuk,
                                                  tahun_keluar, jenis_pendidikan, created_at, created_by, deleted)
                select ?, id_master_pendidikan, instansi, jurusan, tahun_masuk, tahun_keluar, jenis_pendidikan, ?, ?, 0
                from t_caang_pendidikan where id_caang = ?""", idAnggota, now, oleh, idCaang);
        jdbc.update("""
                insert into t_anggota_organisasi (id_anggota, nama_organisasi, jabatan, tingkat, tahun_mulai,
                                                  tahun_selesai, lokasi, created_at, created_by, deleted)
                select ?, nama_organisasi, jabatan, tingkat, tahun_mulai, tahun_selesai, lokasi, ?, ?, 0
                from t_caang_organisasi where id_caang = ? and deleted_at is null""", idAnggota, now, oleh, idCaang);
    }

    // ------------------------------------------------------------------ validasi ubah

    /** Validasi permintaan ubah; PD & PW diturunkan dari PC di master bila tersedia. */
    public Map<String, Object> siapkan(JenisCalon j, CaangRequest req, long id) {
        List<String> galat = new ArrayList<>();
        Map<String, Object> k = new LinkedHashMap<>();
        k.put("nama_lengkap", wajib(galat, req.nama(), "Nama", 50));
        String email = wajib(galat, req.email(), "Email", 50);
        if (email != null && !EMAIL.matcher(email).matches()) {
            galat.add("Email tidak valid.");
        }
        k.put("email", email);
        k.put("tempat_lahir", wajib(galat, req.tempatLahir(), "Tempat lahir", 50));
        LocalDate lahir = tanggal(req.tanggalLahir());
        if (lahir == null || lahir.getYear() < 1940 || lahir.isAfter(LocalDate.now())) {
            galat.add("Tanggal lahir tidak valid.");
        }
        k.put("tanggal_lahir", lahir == null ? null : java.sql.Date.valueOf(lahir));
        k.put("pekerjaan", wajib(galat, req.pekerjaan(), "Pekerjaan", 25));
        k.put("status_merital", meritalKeDb(j, req.statusMerital(), galat));
        String gol = bersih(req.golDarah()).toUpperCase();
        if (!GOL_DARAH.contains(gol)) {
            galat.add("Golongan darah harus salah satu dari " + String.join(", ", GOL_DARAH) + ".");
        }
        k.put("gol_darah", gol);
        if (req.pendidikanTerakhir() != null
                && hitung("select count(*) from t_master_pendidikan where id_tingkat_pendidikan = ?", req.pendidikanTerakhir()) == 0) {
            galat.add("Pendidikan terakhir tidak dikenal.");
        }
        k.put("pendidikan_terakhir", req.pendidikanTerakhir());
        String telp = wajib(galat, req.noTelpon(), "Nomor telepon", 15);
        if (telp != null && !TELEPON.matcher(telp).matches()) {
            galat.add("Nomor telepon tidak valid.");
        }
        k.put("no_telpon", telp);
        String telp2 = bersih(req.noTelpon2());
        if (!telp2.isEmpty() && !TELEPON.matcher(telp2).matches()) {
            galat.add("Nomor telepon lain tidak valid.");
        }
        k.put("no_telpon2", telp2.isEmpty() ? null : telp2);
        k.put("alamat", wajib(galat, req.alamat(), "Alamat", 100));
        k.put("tempat_maruf", wajib(galat, req.tempatMaruf(), "Tempat ma'ruf", 100));
        LocalDate mulai = tanggal(req.tanggalMarufMulai());
        LocalDate selesai = tanggal(req.tanggalMarufSelesai());
        if (mulai == null || selesai == null) {
            galat.add("Tanggal ma'ruf mulai dan selesai wajib diisi.");
        } else if (selesai.isBefore(mulai)) {
            galat.add("Tanggal ma'ruf selesai harus sama dengan atau setelah tanggal mulai.");
        }
        k.put("tanggal_maruf_start", mulai == null ? null : java.sql.Date.valueOf(mulai));
        k.put("tanggal_maruf_end", selesai == null ? null : java.sql.Date.valueOf(selesai));
        String kodePj = bersih(req.kodePj());
        String namaPj = bersih(req.namaPj());
        if (kodePj.length() > 10 || namaPj.length() > 100) {
            galat.add("Kode PJ maksimal 10 dan nama PJ maksimal 100 karakter.");
        }
        if (!galat.isEmpty()) {
            throw salah("DATA_TIDAK_VALID", "Data " + j.label.toLowerCase() + " belum valid: " + String.join(" ", galat));
        }
        if (hitung("select count(*) from " + j.tabel + " where email = ? and " + j.kolomId + " <> ?", email, id) > 0) {
            throw salah("EMAIL_SUDAH_DIPAKAI", "Email " + email + " sudah dipakai " + j.label.toLowerCase() + " lain.");
        }

        List<String> wil = wilayah(req);
        k.put("provinsi", wil.get(0));
        k.put("kota", wil.get(1));
        k.put("kecamatan", wil.get(2));
        k.put("desa", wil.get(3));
        String[] struktur = struktur(req);
        k.put("pw", struktur[0]);
        k.put("pd", struktur[1]);
        k.put("pc", struktur[2]);
        k.put("pj", kodePj.isEmpty() ? null : kodePj);
        k.put("nama_pj", namaPj.isEmpty() ? null : namaPj);
        return k;
    }

    /** [pw, pd, pc]: PC wajib; PD & PW mengikuti master PC bila sudah terhubung, selain itu dari permintaan. */
    String[] struktur(CaangRequest req) {
        String pc = bersih(req.pc());
        if (pc.isEmpty()) {
            throw salah("PC_WAJIB", "PC wajib dipilih.");
        }
        List<Map<String, Object>> r = jdbc.queryForList(
                "select c.kd_pd, d.kd_pw from t_pc c left join t_pd d on d.kd_pd = c.kd_pd where c.kd_pc = ?", pc);
        if (r.isEmpty()) {
            throw salah("PC_TIDAK_ADA", "PC " + pc + " tidak ditemukan.");
        }
        String pd = teks(r.getFirst().get("kd_pd"));
        String pw = teks(r.getFirst().get("kd_pw"));
        if (pd == null) {
            pd = bersih(req.pd()).isEmpty() ? null : bersih(req.pd());
            if (pd != null && hitung("select count(*) from t_pd where kd_pd = ?", pd) == 0) {
                throw salah("PD_TIDAK_ADA", "PD " + pd + " tidak ditemukan.");
            }
        }
        if (pw == null) {
            pw = bersih(req.pw()).isEmpty() ? null : bersih(req.pw());
            if (pw != null && hitung("select count(*) from t_pw where kd_pw = ?", pw) == 0) {
                throw salah("PW_TIDAK_ADA", "PW " + pw + " tidak ditemukan.");
            }
        }
        return new String[]{pw, pd, pc};
    }

    List<String> wilayah(CaangRequest req) {
        List<String> masuk = List.of(bersih(req.provinsi()), bersih(req.kota()), bersih(req.kecamatan()), bersih(req.desa()));
        List<String> nilai = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            String v = masuk.get(i);
            if (v.isEmpty()) {
                throw salah("WILAYAH_WAJIB", LABEL_WILAYAH.get(i) + " wajib diisi.");
            }
            int n = i == 0
                    ? hitung("select count(*) from t_provinsi where id = ?", v)
                    : hitung("select count(*) from " + TABEL_WILAYAH.get(i) + " where id = ? and " + INDUK_WILAYAH.get(i)
                    + " = ?", v, nilai.get(i - 1));
            if (n == 0) {
                throw salah("WILAYAH_TIDAK_VALID", LABEL_WILAYAH.get(i) + " tidak valid.");
            }
            nilai.add(v);
        }
        return nilai;
    }

    static String meritalKeDb(JenisCalon j, String s, List<String> galat) {
        String v = bersih(s).toUpperCase();
        return switch (v) {
            case "SINGLE", "MENIKAH" -> v;
            case "JANDA", "DUDA" -> j.nilaiJanda;
            default -> {
                galat.add("Status merital harus SINGLE, MENIKAH, atau JANDA.");
                yield null;
            }
        };
    }

    static String meritalDariDb(Object v) {
        String s = teks(v);
        return s == null ? null : "DUDA".equals(s) ? "JANDA" : s;
    }

    // ------------------------------------------------------------------ cakupan

    public static int levelUser(CakupanWilayah c) {
        String t = c == null || c.getTingkat() == null ? CakupanResolver.ANGGOTA : c.getTingkat();
        return switch (t) {
            case CakupanResolver.PP -> 0;
            case CakupanResolver.PW -> 1;
            case CakupanResolver.PD -> 2;
            case CakupanResolver.PC -> 3;
            default -> 4;
        };
    }

    /** Filter t_caang (alias {@code c}). PW/PD mencakup PC di bawahnya menurut master, atau caang bertanda PW/PD-nya. */
    public static String cakupanSql(CakupanWilayah c, List<Object> isi) {
        return switch (levelUser(c)) {
            case 0 -> "";
            case 1 -> {
                isi.add(kode(c.getPw()));
                isi.add(kode(c.getPw()));
                yield " and (c.pw = ? or c.pc in (select p.kd_pc from t_pc p join t_pd d on d.kd_pd = p.kd_pd where d.kd_pw = ?))";
            }
            case 2 -> {
                isi.add(kode(c.getPd()));
                isi.add(kode(c.getPd()));
                yield " and (c.pd = ? or c.pc in (select p.kd_pc from t_pc p where p.kd_pd = ?))";
            }
            case 3 -> {
                isi.add(kode(c.getPc()));
                yield " and c.pc = ?";
            }
            default -> {
                isi.add(kode(c.getPc()));
                isi.add(kode(c.getPj()));
                yield " and c.pc = ? and c.pj = ?";
            }
        };
    }

    /** Cakupan untuk struktur hasil ubah (PD & PW sudah diturunkan dari master PC). */
    static boolean mencakup(CakupanWilayah c, String pw, String pd, String pc, String pj) {
        return switch (levelUser(c)) {
            case 0 -> true;
            case 1 -> sama(c.getPw(), pw);
            case 2 -> sama(c.getPd(), pd);
            case 3 -> sama(c.getPc(), pc);
            default -> sama(c.getPc(), pc) && sama(c.getPj(), pj);
        };
    }

    // ------------------------------------------------------------------ notifikasi

    private void sambut(String nama, String npa, String telp, String email, String pw, String pd, String pc) {
        wa(telp, whatsAppService.buildWelcomeMessage(nama, npa, n(pw), n(pd), n(pc)));
        if (email == null) {
            return;
        }
        try {
            mailService.sendHtmlEmail(email, "Selamat Datang di Sistem Annisa Online - Aktivasi Akun",
                    mailService.buildWelcomeEmailHtml(nama, npa, n(pw), n(pd), n(pc), whatsAppConfig.getRegistrationUrl()));
        } catch (Exception e) {
            log.error("Gagal mengirim email sambutan untuk NPA {}: {}", npa, e.getMessage());
        }
    }

    private void wa(String telp, String pesan) {
        if (telp == null) {
            log.warn("WhatsApp caang dilewati, nomor kosong");
            return;
        }
        try {
            whatsAppService.sendWelcomeNotification(telp, pesan);
        } catch (Exception e) {
            log.error("Gagal mengirim WhatsApp caang: {}", e.getMessage());
        }
    }

    static String pesanApprovedPp(String nama) {
        return "_Bismillahirrahmaanirrahiim_,\n\nAssalamu'alaikum ukhti *" + nama + "*,\n\n"
                + "Alhamdulillah, data Anti telah di *APPROVED*.\n\n"
                + "Selanjutnya admin akan menentukan *STATUS KELULUSAN PENGADERAN* Anti.\n"
                + "Mohon menunggu informasi lebih lanjut.\n\nJazakillahu khairan,\n\n"
                + "*Admin Annisa Online*\n*SISTEM INFORMASI ADMINISTRASI PEMUDI PERSIS*";
    }

    static String pesanTidakLulus(String nama) {
        return "_Bismillahirrahmaanirrahiim_,\n\nAssalamu'alaikum ukhti *" + nama + "*,\n\n"
                + "Mohon maaf, Anti dinyatakan *TIDAK LULUS* sebagai Calon Anggota Pemudi PERSIS.\n\n"
                + "Jazakillahu khairan,\n\n*Admin Annisa Online*\n*SISTEM INFORMASI ADMINISTRASI PEMUDI PERSIS*";
    }

    /**
     * Seperti Laravel (ApprovalCaangProcessor::transferFotoCaangToAnggota): salin foto caang ke images/anggota/,
     * cadangan dari folder pra ma'ruf. Berkas asal dibiarkan; kegagalan hanya dicatat (foto bawaan tetap tampil di FE).
     */
    void salinFotoKeAnggota(String foto) {
        if (foto == null || foto.isBlank() || FOTO_DEFAULT.equals(foto) || foto.length() > 100 || foto.contains("/")) {
            return;
        }
        for (JenisCalon asal : List.of(JenisCalon.CAANG, JenisCalon.MUHADLOROH)) {
            String kunci = PendaftaranCalonService.folderFoto(asal) + foto;
            try {
                BerkasS3.simpan(storage, "images/anggota/" + foto, BerkasS3.ambil(storage, kunci), BerkasS3.tipeKonten(foto));
                log.info("Foto {} disalin dari {} ke images/anggota/", foto, kunci);
                return;
            } catch (BusinessException e) {
                log.warn("Foto {} gagal disalin dari {}: {}", foto, kunci, e.getMessage());
            }
        }
    }

    /** Jalankan setelah transaksi berhasil di-commit, agar pesan tidak terkirim untuk data yang batal tersimpan. */
    private static void setelahCommit(Runnable r) {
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

    // ------------------------------------------------------------------ bantuan

    private List<Map<String, Object>> cari(JenisCalon j, CakupanWilayah c, long id) {
        List<Object> isi = new ArrayList<>();
        String w = cakupanSql(c, isi);
        isi.add(id);
        return jdbc.queryForList(sqlPilih(j) + w + " and c." + j.kolomId + " = ?", isi.toArray());
    }

    private Map<String, Object> baris(JenisCalon j, CakupanWilayah c, long id) {
        List<Map<String, Object>> r = cari(j, c, id);
        if (r.isEmpty()) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "CAANG_TIDAK_ADA",
                    "Data " + j.label.toLowerCase() + " tidak ditemukan atau di luar cakupan wilayah ukhti.");
        }
        return r.getFirst();
    }

    CaangDto dto(JenisCalon j, Map<String, Object> r, boolean riwayat) {
        long id = ((Number) r.get("id_caang")).longValue();
        String kelulusan = teks(r.get("status_kelulusan"));
        return new CaangDto(id, teks(r.get("nama_lengkap")), teks(r.get("email")), teks(r.get("tempat_lahir")),
                tanggalTeks(r.get("tanggal_lahir")), teks(r.get("pekerjaan")), meritalDariDb(r.get("status_merital")),
                teks(r.get("gol_darah")), r.get("pendidikan_terakhir") instanceof Number n ? n.intValue() : null,
                teks(r.get("n_pendidikan")), teks(r.get("no_telpon")), teks(r.get("no_telpon2")), teks(r.get("alamat")),
                teks(r.get("provinsi")), teks(r.get("n_provinsi")), teks(r.get("kota")), teks(r.get("n_kota")),
                teks(r.get("kecamatan")), teks(r.get("n_kecamatan")), teks(r.get("desa")), teks(r.get("n_desa")),
                teks(r.get("pw")), teks(r.get("n_pw")), teks(r.get("pd")), teks(r.get("n_pd")),
                teks(r.get("pc")), teks(r.get("n_pc")), teks(r.get("pj")), teks(r.get("nama_pj")),
                teks(r.get("tempat_maruf")), tanggalTeks(r.get("maruf_mulai")), tanggalTeks(r.get("maruf_selesai")),
                tanggalTeks(r.get("reg_date")), teks(r.get("status")),
                kelulusan == null || "BELUM_DITENTUKAN".equals(kelulusan) ? null : kelulusan, teks(r.get("foto")),
                riwayat ? keluarga(j, id) : null, riwayat ? pendidikan(j, id) : null, riwayat ? organisasi(j, id) : null);
    }

    private List<CaangDto.Keluarga> keluarga(JenisCalon j, long id) {
        return jdbc.queryForList("select nama_keluarga, hubungan, jumlah_anak, alamat, keterangan, status_anggota "
                        + "from " + j.riwayat("keluarga") + " where " + j.kolomId + " = ? and deleted_at is null order by id_keluarga", id).stream()
                .map(r -> new CaangDto.Keluarga(teks(r.get("nama_keluarga")), teks(r.get("hubungan")), angka(r.get("jumlah_anak")),
                        teks(r.get("alamat")), teks(r.get("keterangan")), teks(r.get("status_anggota")))).toList();
    }

    private List<CaangDto.Pendidikan> pendidikan(JenisCalon j, long id) {
        return jdbc.queryForList("select mp.pendidikan, p.instansi, p.jurusan, p.tahun_masuk, p.tahun_keluar, p.jenis_pendidikan "
                        + "from " + j.riwayat("pendidikan") + " p left join t_master_pendidikan mp on mp.id_tingkat_pendidikan = p.id_master_pendidikan "
                        + "where p." + j.kolomId + " = ? order by p.tahun_masuk", id).stream()
                .map(r -> new CaangDto.Pendidikan(teks(r.get("pendidikan")), teks(r.get("instansi")), teks(r.get("jurusan")),
                        angka(r.get("tahun_masuk")), angka(r.get("tahun_keluar")), teks(r.get("jenis_pendidikan")))).toList();
    }

    private List<CaangDto.Organisasi> organisasi(JenisCalon j, long id) {
        return jdbc.queryForList("select nama_organisasi, jabatan, tingkat, tahun_mulai, tahun_selesai, lokasi "
                        + "from " + j.riwayat("organisasi") + " where " + j.kolomId + " = ? and deleted_at is null order by tahun_mulai", id).stream()
                .map(r -> new CaangDto.Organisasi(teks(r.get("nama_organisasi")), teks(r.get("jabatan")), teks(r.get("tingkat")),
                        angka(r.get("tahun_mulai")), angka(r.get("tahun_selesai")), teks(r.get("lokasi")))).toList();
    }

    private static String wajib(List<String> galat, String v, String label, int maks) {
        String s = bersih(v);
        if (s.isEmpty()) {
            galat.add(label + " wajib diisi.");
            return null;
        }
        if (s.length() > maks) {
            galat.add(label + " maksimal " + maks + " karakter.");
        }
        return s;
    }

    static LocalDate tanggal(String s) {
        String v = bersih(s);
        if (v.length() < 10 || v.startsWith("0000")) {
            return null;
        }
        try {
            return LocalDate.parse(v.substring(0, 10));
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static String tanggalTeks(Object v) {
        LocalDate d = tanggal(v == null ? null : v.toString());
        return d == null ? null : d.toString();
    }

    private static Integer angka(Object v) {
        return v instanceof Number n ? n.intValue() : null;
    }

    static String teks(Object v) {
        return v == null || v.toString().isBlank() ? null : v.toString().trim();
    }

    private static String n(String v) {
        return v == null ? "-" : v;
    }

    private int hitung(String sql, Object... args) {
        Integer n = jdbc.queryForObject(sql, Integer.class, args);
        return n == null ? 0 : n;
    }

    static String bersih(String s) {
        return s == null ? "" : s.trim();
    }

    private static String kode(String v) {
        return v == null || v.isBlank() ? KOSONG : v;
    }

    private static boolean sama(String cakupan, String unit) {
        return cakupan != null && !cakupan.isBlank() && cakupan.equals(unit);
    }

    private static BusinessException salah(String kode, String pesan) {
        return new BusinessException(HttpStatus.BAD_REQUEST, kode, pesan);
    }
}
