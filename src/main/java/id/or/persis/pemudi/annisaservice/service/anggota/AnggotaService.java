package id.or.persis.pemudi.annisaservice.service.anggota;

import id.or.persis.pemudi.annisaservice.config.WhatsAppConfig;
import id.or.persis.pemudi.annisaservice.constant.GlobalMessage;
import id.or.persis.pemudi.annisaservice.dto.anggota.AnggotaDto;
import id.or.persis.pemudi.annisaservice.dto.anggota.AnggotaFilter;
import id.or.persis.pemudi.annisaservice.dto.anggota.AnggotaRequestDto;
import id.or.persis.pemudi.annisaservice.dto.anggota.BaseImageDto;
import id.or.persis.pemudi.annisaservice.dto.anggota.CheckAnggotaDto;
import id.or.persis.pemudi.annisaservice.dto.auth.CakupanWilayah;
import id.or.persis.pemudi.annisaservice.dto.jamiyyah.DesaDto;
import id.or.persis.pemudi.annisaservice.dto.jamiyyah.KabupatenDto;
import id.or.persis.pemudi.annisaservice.dto.jamiyyah.KecamatanDto;
import id.or.persis.pemudi.annisaservice.dto.jamiyyah.MasterPendidikanDto;
import id.or.persis.pemudi.annisaservice.dto.jamiyyah.PcDto;
import id.or.persis.pemudi.annisaservice.dto.jamiyyah.PdDto;
import id.or.persis.pemudi.annisaservice.dto.jamiyyah.ProvinsiDto;
import id.or.persis.pemudi.annisaservice.dto.jamiyyah.PwDto;
import id.or.persis.pemudi.annisaservice.entity.anggota.Anggota;
import id.or.persis.pemudi.annisaservice.entity.anggota.Login;
import id.or.persis.pemudi.annisaservice.entity.anggota.MasterPendidikan;
import id.or.persis.pemudi.annisaservice.entity.anggota.enumerations.GolDarah;
import id.or.persis.pemudi.annisaservice.entity.anggota.enumerations.StatusAktif;
import id.or.persis.pemudi.annisaservice.entity.jamiyyah.Cabang;
import id.or.persis.pemudi.annisaservice.entity.jamiyyah.Daerah;
import id.or.persis.pemudi.annisaservice.entity.jamiyyah.Wilayah;
import id.or.persis.pemudi.annisaservice.exception.BaseResponse;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.exception.ResourceNotFoundException;
import id.or.persis.pemudi.annisaservice.exception.ResponseBuilder;
import id.or.persis.pemudi.annisaservice.repository.anggota.AnggotaRepository;
import id.or.persis.pemudi.annisaservice.request.CheckAnggotaRequest;
import id.or.persis.pemudi.annisaservice.request.SendEmailAnggotaRequest;
import id.or.persis.pemudi.annisaservice.service.HelperUtilService;
import id.or.persis.pemudi.annisaservice.service.berkas.BerkasS3;
import id.or.persis.pemudi.annisaservice.service.berkas.FotoProfil;
import id.or.persis.pemudi.annisaservice.service.jamiyyah.CabangService;
import id.or.persis.pemudi.annisaservice.service.jamiyyah.DaerahService;
import id.or.persis.pemudi.annisaservice.service.jamiyyah.WilayahService;
import id.or.persis.pemudi.annisaservice.service.infaq.AturanInfaq;
import id.or.persis.pemudi.annisaservice.service.infaq.JedaInfaqService;
import id.or.persis.pemudi.annisaservice.service.mail.MailMessageContent;
import id.or.persis.pemudi.annisaservice.service.mail.MailService;
import id.or.persis.pemudi.annisaservice.service.whatsapp.WhatsAppService;
import id.or.persis.pemudi.annisaservice.specification.AnggotaSpecification;
import id.or.persis.pemudi.annisaservice.util.Akses;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Created by IntelliJ IDEA.
 * Project : Annisa Service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Date: 12/04/21
 * Time: 21.33
 */

/**
 * Data induk anggota. Setiap aksi memeriksa izin ({@code anggota.*}) dan cakupan wilayah pengguna
 * (lihat {@link CakupanAnggota}); superadmin bebas. Anggota selalu boleh membaca dan mengubah
 * data pribadinya sendiri.
 */
@Service
@Log4j2
@Transactional
@RequiredArgsConstructor
public class AnggotaService {
    public static final String DATA = "data";
    public static final String FILE_NAME = "fileName";
    static final String IZIN_BACA = "anggota.read_";
    static final String IZIN_UBAH = "anggota.update_";
    static final String IZIN_TAMBAH = "anggota.create";
    static final String IZIN_HAPUS = "anggota.delete";
    private static final String BASE_PREFIX_IMAGE_ANGGOTA = "images/anggota/";
    private static final String FOTO_DEFAULT = "default.png";
    private static final String FORMAT_NPA = "^\\d{2}\\.\\d{4}$";

    private final AnggotaRepository anggotaRepository;
    private final CakupanAnggota cakupanAnggota;
    private final HelperUtilService helperUtilService;
    private final WilayahService wilayahService;
    private final CabangService cabangService;
    private final DaerahService daerahService;
    private final LoginService loginService;
    private final MailService mailService;
    private final StorageService storageService;
    private final WhatsAppService whatsAppService;
    private final WhatsAppConfig whatsAppConfig;
    private final JedaInfaqService jedaInfaqService;

    // ------------------------------------------------------------------ baca

    @Transactional(readOnly = true)
    public Page<AnggotaDto> daftar(Jwt jwt, AnggotaFilter filter, Pageable pageable) {
        Akses.wajibSalahSatu(jwt, IZIN_BACA);
        CakupanWilayah c = cakupanAnggota.dari(jwt);
        return anggotaRepository.findAll(
                AnggotaSpecification.aktif(filter).and(AnggotaSpecification.dalamCakupan(c)), pageable)
                .map(AnggotaService::keDto);
    }

    @Transactional(readOnly = true)
    public List<AnggotaDto> ekspor(Jwt jwt, AnggotaFilter filter) {
        Akses.wajibSalahSatu(jwt, IZIN_BACA);
        CakupanWilayah c = cakupanAnggota.dari(jwt);
        return anggotaRepository.findAll(
                AnggotaSpecification.aktif(filter).and(AnggotaSpecification.dalamCakupan(c)), Sort.by("nama"))
                .stream().map(AnggotaService::keDto).toList();
    }

    @Transactional(readOnly = true)
    public AnggotaDto detail(Jwt jwt, String npa) {
        Anggota a = cariAktifByNpa(npa);
        if (!diriSendiri(jwt, a)) {
            Akses.wajibSalahSatu(jwt, IZIN_BACA);
            CakupanAnggota.wajibMencakup(cakupanAnggota.dari(jwt), a);
        }
        return keDto(a);
    }

    @Transactional(readOnly = true)
    public Page<AnggotaDto> sampah(Jwt jwt, String cari, Pageable pageable) {
        Akses.wajib(jwt, IZIN_HAPUS);
        CakupanWilayah c = cakupanAnggota.dari(jwt);
        return anggotaRepository.findAll(
                AnggotaSpecification.terhapus(cari).and(AnggotaSpecification.dalamCakupan(c)), pageable)
                .map(AnggotaService::keDto);
    }

    // ------------------------------------------------------------------ tulis

    public AnggotaDto tambah(Jwt jwt, AnggotaRequestDto req) {
        Akses.wajib(jwt, IZIN_TAMBAH);
        String npa = req.getNpa() == null ? "" : req.getNpa().trim();
        if (!npa.matches(FORMAT_NPA)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "NPA_TIDAK_VALID", "Format NPA harus 00.0000, mis. 24.0123.");
        }
        anggotaRepository.findByNpa(npa).ifPresent(ada -> {
            throw ada.getDeletedAt() == null
                    ? new BusinessException(HttpStatus.CONFLICT, GlobalMessage.NPA_ALREADY_EXIST.code,
                    "NPA " + npa + " sudah dipakai anggota lain.")
                    : new BusinessException(HttpStatus.CONFLICT, GlobalMessage.NPA_ALREADY_EXIST.code,
                    "NPA " + npa + " ada di tempat sampah. Pulihkan datanya dari tempat sampah.");
        });

        Anggota a = new Anggota();
        a.setNpa(npa);
        terapkan(req, a, true);
        if (a.getStatusAktif() == null) {
            a.setStatusAktif(StatusAktif.ACTIVE);
        }
        if (a.getJenisKeanggotaan() == null) {
            a.setJenisKeanggotaan(JenisKeanggotaan.BIASA);
        }
        validasiLengkap(a);
        CakupanAnggota.wajibMencakup(cakupanAnggota.dari(jwt), a);

        Login user = loginService.getUserByNpa(jwt.getSubject());
        LocalDateTime now = LocalDateTime.now();
        a.setFoto(FOTO_DEFAULT);
        a.setRegDate(req.getRegDate() != null ? req.getRegDate() : now);
        a.setTanggalMulaiInfaq(AturanInfaq.tanggalMulai(a.getRegDate()));
        a.setCreatedAt(now);
        a.setCreatedBy(user.getIdLogin());
        a.setUpdatedAt(now);
        if (!StringUtils.hasText(a.getNoTelpon2())) {
            a.setNoTelpon2("");
        }
        Anggota hasil = anggotaRepository.save(a);
        if (!AturanInfaq.wajib(hasil.getStatusAktif())) {
            jedaInfaqService.mulaiJeda(hasil.getId(), YearMonth.from(hasil.getTanggalMulaiInfaq()),
                    "Status " + hasil.getStatusAktif().name().replace('_', ' ') + " saat ditambahkan", jwt.getSubject());
        }
        kirimSambutan(hasil);
        return keDto(hasil);
    }

    /** Ubah oleh pengurus (butuh {@code anggota.update_*} dan data dalam cakupan, sebelum maupun sesudah diubah). */
    public AnggotaDto ubah(Jwt jwt, String idAnggota, AnggotaRequestDto req) {
        Akses.wajibSalahSatu(jwt, IZIN_UBAH);
        Anggota a = cariAktifById(idAnggota);
        CakupanWilayah c = cakupanAnggota.dari(jwt);
        CakupanAnggota.wajibMencakup(c, a);
        StatusAktif statusLama = a.getStatusAktif();
        npaTetap(req, a);
        terapkan(req, a, true);
        validasiLengkap(a);
        CakupanAnggota.wajibMencakup(c, a);
        a.setUpdatedAt(LocalDateTime.now());
        Anggota hasil = anggotaRepository.save(a);
        jedaInfaqService.statusBerubah(hasil.getId(), hasil.getTanggalMulaiInfaq(), statusLama, hasil.getStatusAktif(),
                jwt.getSubject());
        return keDto(hasil);
    }

    /**
     * Ubah data pribadi oleh anggota sendiri. Status, jenis keanggotaan, jam'iyyah, masa aktif KTA
     * dan level PKP hanya bisa diubah pengurus, jadi diabaikan di sini.
     */
    public AnggotaDto ubahDiriSendiri(Jwt jwt, String npa, AnggotaRequestDto req) {
        if (!jwt.getSubject().equalsIgnoreCase(npa)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "FORBIDDEN", Akses.PESAN_DITOLAK);
        }
        Anggota a = cariAktifByNpa(npa);
        npaTetap(req, a);
        terapkan(req, a, false);
        validasiLengkap(a);
        a.setUpdatedAt(LocalDateTime.now());
        return keDto(anggotaRepository.save(a));
    }

    public String hapus(Jwt jwt, String idAnggota) {
        return pindahKeSampah(jwt, cariAktifById(idAnggota));
    }

    public String hapusByNpa(Jwt jwt, String npa) {
        return pindahKeSampah(jwt, cariAktifByNpa(npa));
    }

    public String pulihkan(Jwt jwt, String idAnggota) {
        Akses.wajib(jwt, IZIN_HAPUS);
        Anggota a = cariTerhapus(idAnggota);
        CakupanAnggota.wajibMencakup(cakupanAnggota.dari(jwt), a);
        a.setDeleted(false);
        a.setDeletedAt(null);
        a.setDeletedBy(null);
        a.setUpdatedAt(LocalDateTime.now());
        anggotaRepository.save(a);
        log.info("Anggota {} dipulihkan oleh {}", a.getNpa(), jwt.getSubject());
        return "Data " + a.getNama() + " dipulihkan.";
    }

    /** Hapus permanen; hanya untuk data yang sudah di tempat sampah. */
    public String hapusPermanen(Jwt jwt, String idAnggota) {
        Akses.wajib(jwt, IZIN_HAPUS);
        Anggota a = cariTerhapus(idAnggota);
        CakupanAnggota.wajibMencakup(cakupanAnggota.dari(jwt), a);
        try {
            anggotaRepository.delete(a);
            anggotaRepository.flush();
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException(HttpStatus.CONFLICT, "MASIH_DIPAKAI",
                    "Data " + a.getNama() + " masih dipakai data lain (mis. akun login), tidak bisa dihapus permanen.");
        }
        log.warn("Anggota {} dihapus permanen oleh {}", a.getNpa(), jwt.getSubject());
        return "Data " + a.getNama() + " dihapus permanen.";
    }

    // ------------------------------------------------------------------ lain-lain

    @Transactional(readOnly = true)
    public BaseResponse<CheckAnggotaDto> check(CheckAnggotaRequest request) {
        return anggotaRepository.findByNpaAndDeletedAtIsNull(request.getNpa())
                .map(anggota -> ResponseBuilder.<BaseResponse<CheckAnggotaDto>>buildResponse(
                        HttpStatus.OK, 0, "", CheckAnggotaDto.valueOf(anggota)))
                .orElseGet(() -> ResponseBuilder.buildResponse(
                        HttpStatus.NOT_FOUND, 0, "Data anggota tidak ditemukan", null));
    }

    /** Kirim info keanggotaan ke email; hanya untuk data dalam cakupan pengguna. */
    @Transactional(readOnly = true)
    public void sendEmail(Jwt jwt, SendEmailAnggotaRequest request) {
        Anggota anggota = anggotaRepository.findByNpaAndDeletedAtIsNull(request.getNpa())
                .orElseThrow(() -> new ResourceNotFoundException("Data anggota tidak ditemukan"));
        if (!diriSendiri(jwt, anggota)) {
            Akses.wajibSalahSatu(jwt, IZIN_BACA);
            CakupanAnggota.wajibMencakup(cakupanAnggota.dari(jwt), anggota);
        }
        mailService.sendMail(new MailMessageContent(
                "Selamat datang di ANNISA Online",
                request.getEmail(),
                "Berikut informasi keanggotaan anda: " + anggota.getNama() + " (NPA " + anggota.getNpa() + ")"));
    }

    /** Dipakai service data turunan (keluarga, pendidikan, dst.). Pemeriksaan izinnya menyusul di Modul 4. */
    @Transactional(readOnly = true)
    public Anggota findByNpa(String npa) {
        return cariAktifByNpa(npa);
    }

    @Transactional(readOnly = true)
    public Long countAnggota() {
        return anggotaRepository.countByDeletedAtIsNull();
    }

    // ------------------------------------------------------------------ foto

    /** Pastikan pengguna boleh membaca ({@code ubah=false}) atau mengubah foto anggota {@code npa}. */
    @Transactional(readOnly = true)
    public void wajibAksesFoto(Jwt jwt, String npa, boolean ubah) {
        Anggota a = cariAktifByNpa(npa);
        if (diriSendiri(jwt, a)) {
            return;
        }
        // Bendahara (infaq.read) boleh melihat foto anggota dalam cakupannya untuk daftar & kartu infaq.
        if (!(!ubah && Akses.boleh(jwt, "infaq.read"))) {
            Akses.wajibSalahSatu(jwt, ubah ? IZIN_UBAH : IZIN_BACA);
        }
        CakupanAnggota.wajibMencakup(cakupanAnggota.dari(jwt), a);
    }

    public BaseResponse<String> uploadFotoAngotaByNpa(String npa, MultipartFile file) {
        final long start = System.nanoTime();
        Anggota anggota = cariAktifByNpa(npa);
        String lama = anggota.getFoto();
        String baru = unggahFoto(anggota, file);
        anggota.setFoto(baru);
        anggotaRepository.save(anggota);
        hapusFotoLama(lama, baru);
        return ResponseBuilder.buildResponse(HttpStatus.OK, (System.nanoTime() - start) / 1_000_000,
                GlobalMessage.SUCCESS.message, "Foto " + anggota.getNama() + " diperbarui.");
    }

    @Transactional(readOnly = true)
    public BaseResponse<BaseImageDto> detailFotoAnggotaByNpa(String npa) {
        final long start = System.nanoTime();
        Anggota anggota = cariAktifByNpa(npa);
        BaseImageDto dto = BaseImageDto.builder()
                .imgScr(storageService.getUriEndPoint(lokasiFoto(anggota)))
                .name(anggota.getNama().concat("(" + anggota.getNpa() + ")")).build();
        return ResponseBuilder.buildResponse(HttpStatus.OK, (System.nanoTime() - start) / 1_000_000,
                GlobalMessage.SUCCESS.message, dto);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> downloadFotoAngotaByNpa(String npa) {
        Anggota anggota = cariAktifByNpa(npa);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put(DATA, ambilFoto(anggota));
        result.put(FILE_NAME, anggota.getFoto());
        return result;
    }

    /**
     * Seperti Laravel (#319): foto selalu disimpan JPEG 3:4 maks 900×1200 tanpa EXIF, diolah di memori
     * (tidak ada berkas sementara di disk), dengan nama anggota_update_{nama}_{waktu}.jpg.
     */
    private String unggahFoto(Anggota anggota, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "FOTO_WAJIB", "Foto wajib dipilih.");
        }
        if (file.getSize() > FotoProfil.MAKS_BYTE) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "FOTO_TERLALU_BESAR", "Ukuran foto maksimal 8 MB.");
        }
        byte[] isi;
        try {
            isi = FotoProfil.olah(file.getBytes());
        } catch (java.io.IOException e) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "FOTO_TIDAK_VALID", "Foto tidak dapat dibaca. Gunakan JPG atau PNG.");
        }
        String nama = namaBerkasFoto(anggota.getNama(), LocalDateTime.now());
        BerkasS3.simpan(storageService, BASE_PREFIX_IMAGE_ANGGOTA + nama, isi, "image/jpeg");
        return nama;
    }

    static String namaBerkasFoto(String nama, LocalDateTime waktu) {
        String bersih = nama == null ? "" : nama.replaceAll("[^\\p{L}\\p{N} ._-]", "").replaceAll("\\s+", " ").trim();
        if (bersih.length() > 50) {
            bersih = bersih.substring(0, 50).trim();
        }
        return "anggota_update_" + (bersih.isEmpty() ? "anggota" : bersih) + "_"
                + waktu.format(DateTimeFormatter.ofPattern("ddMMyyyy_HHmmss")) + ".jpg";
    }

    /** Hapus foto lama setelah foto baru tersimpan; kegagalan hanya dicatat (foto baru sudah terpakai). */
    private void hapusFotoLama(String lama, String baru) {
        if (lama == null || lama.isBlank() || FOTO_DEFAULT.equals(lama) || lama.equals(baru) || lama.contains("/") || lama.contains("..")) {
            return;
        }
        try {
            BerkasS3.hapus(storageService, BASE_PREFIX_IMAGE_ANGGOTA + lama);
        } catch (BusinessException e) {
            log.warn("Foto lama {} gagal dihapus: {}", lama, e.getMessage());
        }
    }

    /** Lokasi foto seperti aplikasi Laravel & modul lain: {@code images/anggota/<foto>}. */
    static String lokasiFoto(Anggota a) {
        if (a.getFoto() == null || a.getFoto().isBlank() || FOTO_DEFAULT.equals(a.getFoto())) {
            return "static/" + FOTO_DEFAULT;
        }
        return BASE_PREFIX_IMAGE_ANGGOTA.concat(a.getFoto());
    }

    /** Folder per wilayah warisan annisa-service lama; hanya dipakai sebagai cadangan saat membaca. */
    static String lokasiFotoLama(Anggota a) {
        return BASE_PREFIX_IMAGE_ANGGOTA
                + bagian(a.getPw() != null ? a.getPw().getNamaWilayah() : null) + "/"
                + bagian(a.getPd() != null ? a.getPd().getNamaPd() : null) + "/"
                + bagian(a.getPc() != null ? a.getPc().getNamaPc() : null) + "/"
                + bagian(a.getNamaPj()) + "/" + a.getFoto();
    }

    /** Isi foto; berkas yang tidak ada di penyimpanan → 404, penyimpanan bermasalah → 503. */
    private byte[] ambilFoto(Anggota a) {
        String kunci = lokasiFoto(a);
        try {
            return BerkasS3.ambil(storageService, kunci);
        } catch (BusinessException e) {
            if (kunci.startsWith("static/") || !"BERKAS_TIDAK_ADA".equals(e.getErrorCode())) {
                throw e;
            }
            return BerkasS3.ambil(storageService, lokasiFotoLama(a));
        }
    }

    private static String bagian(String s) {
        return StringUtils.hasText(s) ? s.trim() : "-";
    }

    // ------------------------------------------------------------------ bantuan

    private String pindahKeSampah(Jwt jwt, Anggota a) {
        Akses.wajib(jwt, IZIN_HAPUS);
        CakupanAnggota.wajibMencakup(cakupanAnggota.dari(jwt), a);
        if (diriSendiri(jwt, a)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "HAPUS_DIRI_SENDIRI",
                    "Ukhti tidak dapat menghapus data keanggotaan sendiri.");
        }
        Login user = loginService.getUserByNpa(jwt.getSubject());
        a.setDeleted(true);
        a.setDeletedAt(LocalDateTime.now());
        a.setDeletedBy(user.getIdLogin());
        anggotaRepository.save(a);
        log.info("Anggota {} dipindah ke tempat sampah oleh {}", a.getNpa(), jwt.getSubject());
        return "Data " + a.getNama() + " dipindahkan ke tempat sampah.";
    }

    private static boolean diriSendiri(Jwt jwt, Anggota a) {
        return jwt != null && jwt.getSubject() != null && jwt.getSubject().equalsIgnoreCase(a.getNpa());
    }

    private static void npaTetap(AnggotaRequestDto req, Anggota a) {
        if (StringUtils.hasText(req.getNpa()) && !req.getNpa().trim().equals(a.getNpa())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "NPA_TETAP", "NPA tidak dapat diubah.");
        }
    }

    private Anggota cariAktifByNpa(String npa) {
        return anggotaRepository.findByNpaAndDeletedAtIsNull(npa)
                .orElseThrow(AnggotaService::tidakDitemukan);
    }

    private Anggota cariAktifById(String id) {
        return anggotaRepository.findById(id)
                .filter(a -> a.getDeletedAt() == null)
                .orElseThrow(AnggotaService::tidakDitemukan);
    }

    private Anggota cariTerhapus(String id) {
        Anggota a = anggotaRepository.findById(id).orElseThrow(AnggotaService::tidakDitemukan);
        if (a.getDeletedAt() == null) {
            throw new BusinessException(HttpStatus.CONFLICT, "BELUM_DIHAPUS",
                    "Data " + a.getNama() + " tidak ada di tempat sampah.");
        }
        return a;
    }

    private static BusinessException tidakDitemukan() {
        return new BusinessException(HttpStatus.NOT_FOUND, GlobalMessage.ANGGOTA_NOT_FOUND.code,
                "Data anggota tidak ditemukan.");
    }

    /**
     * Salin field yang dikirim (bukan null) ke entity. {@code pengurus=false} untuk ubah data sendiri:
     * field organisasi diabaikan. PD dan PW diturunkan dari PC bila PC dikirim, agar selalu konsisten.
     */
    void terapkan(AnggotaRequestDto r, Anggota a, boolean pengurus) {
        set(r.getNama(), v -> a.setNama(v.trim()));
        set(r.getTempat(), v -> a.setTempat(v.trim()));
        if (r.getTanggalLahir() != null) {
            a.setTanggalLahir(r.getTanggalLahir());
        }
        set(r.getStatusMerital(), v -> a.setStatusMerital(statusMerital(v)));
        set(r.getPekerjaan(), v -> a.setPekerjaan(v.trim()));
        set(r.getGolDarah(), v -> a.setGolDarah(golDarah(v)));
        set(r.getEmail(), v -> a.setEmail(v.trim()));
        set(r.getNoTelpon(), v -> a.setNoTelpon(v.trim()));
        if (r.getNoTelpon2() != null) {
            a.setNoTelpon2(r.getNoTelpon2().trim());
        }
        set(r.getAlamat(), v -> a.setAlamat(v.trim()));
        if (r.getNik() != null) {
            a.setNik(StringUtils.hasText(r.getNik()) ? r.getNik().trim() : null);
        }
        if (r.getKk() != null) {
            a.setKk(StringUtils.hasText(r.getKk()) ? r.getKk().trim() : null);
        }
        if (r.getProvinsi() != null && StringUtils.hasText(r.getProvinsi().getId())) {
            a.setProvinsi(helperUtilService.getProvinsiById(r.getProvinsi().getId()));
        }
        if (r.getKabupaten() != null && StringUtils.hasText(r.getKabupaten().getId())) {
            a.setKabupaten(helperUtilService.getKabupatenById(r.getKabupaten().getId()));
        }
        if (r.getKecamatan() != null && StringUtils.hasText(r.getKecamatan().getId())) {
            a.setKecamatan(helperUtilService.getKecamatanById(r.getKecamatan().getId()));
        }
        if (r.getDesa() != null && StringUtils.hasText(r.getDesa().getId())) {
            a.setDesa(helperUtilService.getDesaByid(r.getDesa().getId()));
        }
        if (r.getJenjangPendidikan() != null && r.getJenjangPendidikan().getId() != null) {
            a.setJenjangPendidikan(helperUtilService.getMasterPendidikanById(r.getJenjangPendidikan().getId()));
        }
        if (!pengurus) {
            return;
        }
        set(r.getStatusAktif(), v -> a.setStatusAktif(statusAktif(v)));
        set(r.getJenisKeanggotaan(), v -> a.setJenisKeanggotaan(jenisKeanggotaan(v)));
        if (r.getMasaAktifKta() != null) {
            a.setMasaAktifKta(r.getMasaAktifKta());
        }
        if (r.getLevelPkp() != null) {
            a.setLevelPkp(r.getLevelPkp());
        }
        if (r.getIdOtonom() != null) {
            a.setIdOtonom(r.getIdOtonom().shortValue());
        }
        if (r.getPj() != null) {
            a.setPj(StringUtils.hasText(r.getPj()) ? r.getPj().trim() : null);
        }
        if (r.getNamaPj() != null) {
            a.setNamaPj(StringUtils.hasText(r.getNamaPj()) ? r.getNamaPj().trim() : null);
        }
        terapkanJamiyyah(r, a);
    }

    private void terapkanJamiyyah(AnggotaRequestDto r, Anggota a) {
        String kdPc = r.getPc() != null ? r.getPc().getKdPc() : null;
        String kdPd = r.getPd() != null ? r.getPd().getKdPd() : null;
        String kdPw = r.getPw() != null ? r.getPw().getKdPw() : null;
        if (StringUtils.hasText(kdPc)) {
            Cabang pc = cabangService.getByKodeCabang(kdPc.trim());
            a.setPc(pc);
            if (StringUtils.hasText(pc.getKdPd())) {
                kdPd = pc.getKdPd();
            }
        }
        if (StringUtils.hasText(kdPd)) {
            Daerah pd = daerahService.getByKodeDaerah(kdPd.trim());
            a.setPd(pd);
            if (StringUtils.hasText(pd.getKdPw())) {
                kdPw = pd.getKdPw();
            }
        }
        if (StringUtils.hasText(kdPw)) {
            Wilayah pw = wilayahService.getByKodeWilayah(kdPw.trim());
            a.setPw(pw);
        }
    }

    /** Kolom wajib di t_anggota (NOT NULL); kumpulkan yang kosong supaya pesannya sekali jadi. */
    static void validasiLengkap(Anggota a) {
        List<String> kurang = new ArrayList<>();
        if (!StringUtils.hasText(a.getNama())) kurang.add("nama");
        if (!StringUtils.hasText(a.getTempat())) kurang.add("tempat lahir");
        if (a.getTanggalLahir() == null) kurang.add("tanggal lahir");
        if (a.getStatusMerital() == null) kurang.add("status pernikahan");
        if (!StringUtils.hasText(a.getPekerjaan())) kurang.add("pekerjaan");
        if (a.getGolDarah() == null) kurang.add("golongan darah");
        if (!StringUtils.hasText(a.getEmail())) kurang.add("email");
        if (!StringUtils.hasText(a.getNoTelpon())) kurang.add("nomor telepon");
        if (!StringUtils.hasText(a.getAlamat())) kurang.add("alamat");
        if (a.getProvinsi() == null) kurang.add("provinsi");
        if (a.getKabupaten() == null) kurang.add("kabupaten/kota");
        if (a.getKecamatan() == null) kurang.add("kecamatan");
        if (a.getDesa() == null) kurang.add("desa/kelurahan");
        if (a.getJenjangPendidikan() == null) kurang.add("pendidikan terakhir");
        if (a.getPw() == null || a.getPd() == null || a.getPc() == null) kurang.add("PW/PD/PC");
        if (!kurang.isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "DATA_BELUM_LENGKAP",
                    "Data belum lengkap: " + String.join(", ", kurang) + ".");
        }
    }

    private static void set(String nilai, Consumer<String> setter) {
        if (StringUtils.hasText(nilai)) {
            setter.accept(nilai);
        }
    }

    private static String kunci(String v) {
        return v.trim().toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]+", "_");
    }

    static StatusMerital statusMerital(String v) {
        return switch (kunci(v)) {
            case "SINGLE", "LAJANG" -> StatusMerital.SINGLE;
            case "MENIKAH" -> StatusMerital.MENIKAH;
            case "JANDA", "DUDA" -> StatusMerital.JANDA;
            default -> throw tidakValid("status pernikahan", v);
        };
    }

    static GolDarah golDarah(String v) {
        if ("-".equals(v.trim()) || "TIDAK_TAHU".equals(kunci(v))) {
            return GolDarah.TIDAK_TAHU;
        }
        try {
            return GolDarah.valueOf(kunci(v));
        } catch (IllegalArgumentException e) {
            throw tidakValid("golongan darah", v);
        }
    }

    static JenisKeanggotaan jenisKeanggotaan(String v) {
        return switch (kunci(v)) {
            case "BIASA" -> JenisKeanggotaan.BIASA;
            case "TERSIAR" -> JenisKeanggotaan.TERSIAR;
            case "KEHORMATAN" -> JenisKeanggotaan.KEHORMATAN;
            default -> throw tidakValid("jenis keanggotaan", v);
        };
    }

    static StatusAktif statusAktif(String v) {
        String k = kunci(v);
        return switch (k) {
            case "AKTIF", "ANGGOTA_BARU" -> StatusAktif.ACTIVE;
            case "NON_AKTIF", "NONACTIVE" -> StatusAktif.NON_ACTIVE;
            case "BELUM_HEREGISTRASI", "TIDAK_HER_REGISTRASI" -> StatusAktif.TIDAK_HEREGISTRASI;
            default -> {
                try {
                    yield StatusAktif.valueOf(k);
                } catch (IllegalArgumentException e) {
                    throw tidakValid("status keanggotaan", v);
                }
            }
        };
    }

    private static BusinessException tidakValid(String apa, String nilai) {
        return new BusinessException(HttpStatus.BAD_REQUEST, "NILAI_TIDAK_VALID",
                "Nilai " + apa + " tidak dikenal: " + nilai);
    }

    static AnggotaDto keDto(Anggota a) {
        AnggotaDto dto = AnggotaDto.builder()
                .id(a.getId())
                .npa(a.getNpa())
                .nama(a.getNama())
                .tempat(a.getTempat())
                .tanggalLahir(a.getTanggalLahir())
                .statusMerital(a.getStatusMerital())
                .pekerjaan(a.getPekerjaan())
                .pj(a.getPj())
                .namaPj(a.getNamaPj())
                .golDarah(a.getGolDarah())
                .email(a.getEmail())
                .noTelpon(a.getNoTelpon())
                .noTelpon2(a.getNoTelpon2())
                .alamat(a.getAlamat())
                .jenisKeanggotaan(a.getJenisKeanggotaan())
                .statusAktif(a.getStatusAktif())
                .nik(a.getNik())
                .kk(a.getKk())
                .ktpImage(a.getKtpImage())
                .foto(a.getFoto())
                .idOtonom(a.getIdOtonom())
                .levelPkp(a.getLevelPkp())
                .statusHer(a.getStatusHer())
                .masaAktifKta(a.getMasaAktifKta())
                .regDate(a.getRegDate())
                .deletedAt(a.getDeletedAt())
                .build();
        if (a.getPw() != null) {
            dto.setPw(PwDto.builder().kdPw(a.getPw().getKdPw()).namaWilayah(a.getPw().getNamaWilayah()).build());
        }
        if (a.getPd() != null) {
            dto.setPd(PdDto.builder().kdPd(a.getPd().getKdPd()).namaPd(a.getPd().getNamaPd()).build());
        }
        if (a.getPc() != null) {
            dto.setPc(PcDto.builder().kdPc(a.getPc().getKdPc()).namaPc(a.getPc().getNamaPc()).build());
        }
        if (a.getProvinsi() != null) {
            dto.setProvinsi(ProvinsiDto.builder().id(a.getProvinsi().getId())
                    .namaProvinsi(a.getProvinsi().getNamaProvinsi()).build());
        }
        if (a.getKabupaten() != null) {
            dto.setKabupaten(KabupatenDto.builder().id(a.getKabupaten().getId()).nama(a.getKabupaten().getNama()).build());
        }
        if (a.getKecamatan() != null) {
            dto.setKecamatan(KecamatanDto.builder().id(a.getKecamatan().getId()).nama(a.getKecamatan().getNama()).build());
        }
        if (a.getDesa() != null) {
            dto.setDesa(DesaDto.builder().id(a.getDesa().getId()).nama(a.getDesa().getNama()).build());
        }
        MasterPendidikan p = a.getJenjangPendidikan();
        if (p != null) {
            dto.setJenjangPendidikan(MasterPendidikanDto.builder().id(p.getId()).pendidikan(p.getPendidikan()).build());
        }
        return dto;
    }

    private void kirimSambutan(Anggota a) {
        String pw = a.getPw() != null ? a.getPw().getNamaWilayah() : "-";
        String pd = a.getPd() != null ? a.getPd().getNamaPd() : "-";
        String pc = a.getPc() != null ? a.getPc().getNamaPc() : "-";
        try {
            whatsAppService.sendWelcomeNotification(a.getNoTelpon(),
                    whatsAppService.buildWelcomeMessage(a.getNama(), a.getNpa(), pw, pd, pc));
        } catch (Exception e) {
            log.error("Gagal mengirim WhatsApp sambutan untuk {}: {}", a.getNpa(), e.getMessage());
        }
        try {
            mailService.sendHtmlEmail(a.getEmail(), "Selamat Datang di Sistem Annisa Online - Aktivasi Akun",
                    mailService.buildWelcomeEmailHtml(a.getNama(), a.getNpa(), pw, pd, pc,
                            whatsAppConfig.getRegistrationUrl()));
        } catch (Exception e) {
            log.error("Gagal mengirim email sambutan untuk {}: {}", a.getNpa(), e.getMessage());
        }
    }
}
