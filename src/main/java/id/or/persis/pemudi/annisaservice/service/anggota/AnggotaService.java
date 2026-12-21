package id.or.persis.pemudi.annisaservice.service.anggota;

import id.or.persis.pemudi.annisaservice.config.WhatsAppConfig;
import id.or.persis.pemudi.annisaservice.constant.GlobalMessage;
import id.or.persis.pemudi.annisaservice.dto.anggota.AnggotaDto;
import id.or.persis.pemudi.annisaservice.dto.anggota.AnggotaRequestDto;
import id.or.persis.pemudi.annisaservice.dto.anggota.BaseImageDto;
import id.or.persis.pemudi.annisaservice.dto.anggota.CheckAnggotaDto;
import id.or.persis.pemudi.annisaservice.dto.jamiyyah.DesaDto;
import id.or.persis.pemudi.annisaservice.dto.jamiyyah.KabupatenDto;
import id.or.persis.pemudi.annisaservice.dto.jamiyyah.KecamatanDto;
import id.or.persis.pemudi.annisaservice.dto.jamiyyah.MasterPendidikanDto;
import id.or.persis.pemudi.annisaservice.dto.jamiyyah.ProvinsiDto;
import id.or.persis.pemudi.annisaservice.dto.jamiyyah.WilayahDto;
import id.or.persis.pemudi.annisaservice.entity.anggota.Anggota;
import id.or.persis.pemudi.annisaservice.entity.anggota.Login;
import id.or.persis.pemudi.annisaservice.entity.anggota.MasterPendidikan;
import id.or.persis.pemudi.annisaservice.entity.anggota.enumerations.GolDarah;
import id.or.persis.pemudi.annisaservice.entity.anggota.enumerations.StatusAktif;
import id.or.persis.pemudi.annisaservice.entity.jamiyyah.Cabang;
import id.or.persis.pemudi.annisaservice.entity.jamiyyah.Daerah;
import id.or.persis.pemudi.annisaservice.entity.jamiyyah.Desa;
import id.or.persis.pemudi.annisaservice.entity.jamiyyah.Kabupaten;
import id.or.persis.pemudi.annisaservice.entity.jamiyyah.Kecamatan;
import id.or.persis.pemudi.annisaservice.entity.jamiyyah.Provinsi;
import id.or.persis.pemudi.annisaservice.entity.jamiyyah.Wilayah;
import id.or.persis.pemudi.annisaservice.exception.BaseResponse;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.exception.ResourceNotFoundException;
import id.or.persis.pemudi.annisaservice.exception.ResponseBuilder;
import id.or.persis.pemudi.annisaservice.repository.anggota.AnggotaRepository;
import id.or.persis.pemudi.annisaservice.request.CabangRequest;
import id.or.persis.pemudi.annisaservice.request.CheckAnggotaRequest;
import id.or.persis.pemudi.annisaservice.request.DaerahRequest;
import id.or.persis.pemudi.annisaservice.request.SendEmailAnggotaRequest;
import id.or.persis.pemudi.annisaservice.service.HelperUtilService;
import id.or.persis.pemudi.annisaservice.service.jamiyyah.CabangService;
import id.or.persis.pemudi.annisaservice.service.jamiyyah.DaerahService;
import id.or.persis.pemudi.annisaservice.service.jamiyyah.WilayahService;
import id.or.persis.pemudi.annisaservice.service.mail.MailMessageContent;
import id.or.persis.pemudi.annisaservice.service.mail.MailService;
import id.or.persis.pemudi.annisaservice.service.whatsapp.WhatsAppService;
import id.or.persis.pemudi.annisaservice.specification.AnggotaSpecification;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.hibernate.Hibernate;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.security.Principal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Created by IntelliJ IDEA.
 * Project : Annisa Service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Date: 12/04/21
 * Time: 21.33
 */
@Service
@Log4j2
@Transactional
@RequiredArgsConstructor
public class AnggotaService {
    public static final String DATA = "data";
    public static final String FILE_NAME = "fileName";
    private static final String BASE_PREFIX_IMAGE_ANGGOTA = "images/anggota/";
    private static final String SLASH_STRING = "/";
    private static final String EMPTY_STRING = "";
    private final AnggotaRepository anggotaRepository;
    private final ModelMapper modelMapper;
    private final HelperUtilService helperUtilService;
    private final WilayahService wilayahService;
    private final CabangService cabangService;
    private final DaerahService daerahService;
    private final LoginService loginService;
    private final MailService mailService;
    private final StorageService storageService;
    private final WhatsAppService whatsAppService;
    private final WhatsAppConfig whatsAppConfig;

    //@PreAuthorize("hasAuthority('read-anggota')")
    public BaseResponse<Page<AnggotaDto>> getAllAnggota(
            String npa,
            String nama,
            StatusMerital statusMerital,
            GolDarah golDarah,
            String email,
            String noTelpon,
            StatusAktif statusAktif,
            Short levelPkp,
            Pageable pageable) {
        final long start = System.nanoTime();

        // Build specification with filters
        Specification<Anggota> spec = AnggotaSpecification.withFilters(
                npa, nama, statusMerital, golDarah, email, noTelpon, statusAktif, levelPkp
        );

        Page<AnggotaDto> anggotas = anggotaRepository.findAll(spec, pageable)
                .map(this::convertToDto);
        final long end = System.nanoTime();
        return ResponseBuilder.buildResponse(HttpStatus.OK, ((end - start) / 1000000), GlobalMessage.SUCCESS.message,
                anggotas);

    }

    /**
     * Get all anggota with eagerly loaded relationships for Excel export
     * This method fetches all related entities (PW, PD, PC, Provinsi, etc.) in a single query
     * to avoid N+1 query problems and lazy loading issues when generating Excel files
     *
     * @return List of AnggotaDto with all relationships populated
     */
    public List<AnggotaDto> getAllAnggotaForExport() {
        log.info("Fetching all anggota with relationships for Excel export");
        List<Anggota> anggotas = anggotaRepository.findAllWithRelationshipsForExport();
        log.info("Found {} anggota records for export", anggotas.size());
        return anggotas.stream()
                .map(this::convertToDto)
                .toList();
    }

    //@PreAuthorize("hasAuthority('read-anggota')")
    public BaseResponse<AnggotaDto> getByNpa(String npa) {
        final long start = System.nanoTime();
        Anggota result = anggotaRepository.findByNpaAndDeletedAtIsNull(npa)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, GlobalMessage.ANGGOTA_NOT_FOUND.code,
                        GlobalMessage.ANGGOTA_NOT_FOUND.message));
        final long end = System.nanoTime();
        return ResponseBuilder.buildResponse(HttpStatus.OK, ((end - start) / 1000000), GlobalMessage.SUCCESS.message,
                convertToDto(result));
    }

    public Anggota findByNpa(String npa) {
        return anggotaRepository.findByNpaAndDeletedAtIsNull(npa)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, GlobalMessage.ANGGOTA_NOT_FOUND.code,
                        GlobalMessage.ANGGOTA_NOT_FOUND.message));
    }

    public Anggota getById(String idAnggota) {
        Optional<Anggota> optionalAnggota = anggotaRepository.findById(idAnggota);
        if (!optionalAnggota.isPresent()) {
            throw new BusinessException(HttpStatus.NOT_FOUND, GlobalMessage.ANGGOTA_NOT_FOUND.code,
                    GlobalMessage.ANGGOTA_NOT_FOUND.message);
        }
        return optionalAnggota.get();
    }

    //@PreAuthorize("hasAuthority('read-anggota')")
    public BaseResponse<AnggotaDto> updateCurrentAnggota(Principal principal, String npa,
                                                         AnggotaRequestDto anggotaDto) {
        final long start = System.nanoTime();

        if (!principal.getName().equalsIgnoreCase(anggotaDto.getNpa())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "access_denied", "Access is denied");
        }

        Anggota anggotaExist = anggotaRepository.findByNpaAndDeletedAtIsNull(npa)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, GlobalMessage.ANGGOTA_NOT_FOUND.code,
                        GlobalMessage.ANGGOTA_NOT_FOUND.message));

        this.setReferenceUpdateData(anggotaDto, anggotaExist);
        anggotaExist.setNpa(npa);
        anggotaExist.setUpdatedAt(LocalDateTime.now());
        Anggota result = anggotaRepository.save(anggotaExist);

        final long end = System.nanoTime();
        return ResponseBuilder.buildResponse(HttpStatus.OK, ((end - start) / 1000000), GlobalMessage.SUCCESS.message,
                convertToDto(result));
    }

    public BaseResponse<AnggotaDto> create(Principal principal, AnggotaRequestDto anggotaDto) {
        final long start = System.nanoTime();

        Login user = loginService.getUserByNpa(principal.getName());
        Anggota anggota = convertToEntity(anggotaDto);
        this.setReferenceData(anggota, anggotaDto);
        anggota.setFoto("default.png");
        anggota.setRegDate(LocalDateTime.now());
        anggota.setCreatedAt(LocalDateTime.now());
        anggota.setCreatedBy(user.getIdLogin());
        anggota.setUpdatedAt(LocalDateTime.now());
        // Set default value for noTelpon2 if null
        if (anggota.getNoTelpon2() == null || anggota.getNoTelpon2().isEmpty()) {
            anggota.setNoTelpon2("+6281");
        }
        Anggota result = anggotaRepository.save(anggota);

        // Send notifications after successful save
        String pwName = result.getPw() != null ? result.getPw().getNamaWilayah() : "-";
        String pdName = result.getPd() != null ? result.getPd().getNamaPd() : "-";
        String pcName = result.getPc() != null ? result.getPc().getNamaPc() : "-";
        String registrationUrl = whatsAppConfig.getRegistrationUrl();

        // Send WhatsApp notification
        try {
            String message = whatsAppService.buildWelcomeMessage(
                    result.getNama(),
                    result.getNpa(),
                    pwName,
                    pdName,
                    pcName
            );
            whatsAppService.sendWelcomeNotification(result.getNoTelpon(), message);
            log.info("WhatsApp welcome notification sent to new anggota: {} ({}) - PW: {}, PD: {}, PC: {}",
                    result.getNama(), result.getNpa(), pwName, pdName, pcName);
        } catch (Exception e) {
            // Log error but don't fail the creation process
            log.error("Failed to send WhatsApp notification for anggota: {} ({}). Error: {}",
                    result.getNama(), result.getNpa(), e.getMessage());
        }

        // Send Email notification
        try {
            String emailSubject = "Selamat Datang di Sistem Annisa Online - Aktivasi Akun";
            String htmlContent = mailService.buildWelcomeEmailHtml(
                    result.getNama(),
                    result.getNpa(),
                    pwName,
                    pdName,
                    pcName,
                    registrationUrl
            );
            mailService.sendHtmlEmail(result.getEmail(), emailSubject, htmlContent);
            log.info("Welcome email sent to new anggota: {} ({}) at email: {}",
                    result.getNama(), result.getNpa(), result.getEmail());
        } catch (Exception e) {
            // Log error but don't fail the creation process
            log.error("Failed to send email notification for anggota: {} ({}). Error: {}",
                    result.getNama(), result.getNpa(), e.getMessage());
        }

        final long end = System.nanoTime();
        return ResponseBuilder.buildResponse(HttpStatus.OK, ((end - start) / 1000000), GlobalMessage.SUCCESS.message,
                convertToDto(result));
    }

    /**
     * Generate default password based on NPA
     * Can be customized based on requirements
     *
     * @param npa member NPA
     * @return default password
     */
    private String generateDefaultPassword(String npa) {
        // Simple password generation: last 6 characters of NPA + "Annisa"
        // You can customize this logic based on your requirements
        String cleanNpa = npa.replaceAll("[^0-9]", "");
        if (cleanNpa.length() >= 4) {
            return "Annisa" + cleanNpa.substring(cleanNpa.length() - 4);
        }
        return "Annisa2024";
    }

    private AnggotaDto convertToDto(Anggota anggota) {
        AnggotaDto dto = AnggotaDto.builder()
                .npa(anggota.getNpa())
                .nama(anggota.getNama())
                .tempat(anggota.getTempat())
                .tanggalLahir(anggota.getTanggalLahir())
                .statusMerital(anggota.getStatusMerital())
                .pekerjaan(anggota.getPekerjaan())
                .pj(anggota.getPj())
                .namaPj(anggota.getNamaPj())
                .golDarah(anggota.getGolDarah())
                .email(anggota.getEmail())
                .noTelpon(anggota.getNoTelpon())
                .alamat(anggota.getAlamat())
                .jenisKeanggotaan(anggota.getJenisKeanggotaan())
                .statusAktif(anggota.getStatusAktif())
                .nik(anggota.getNik())
                .kk(anggota.getKk())
                .ktpImage(anggota.getKtpImage())
                .foto(anggota.getFoto())
                .idOtonom(anggota.getIdOtonom())
                .levelPkp(anggota.getLevelPkp())
                .build();

        // Map PW (Wilayah) - safely unproxy to handle Hibernate proxies
        if (anggota.getPw() != null && Hibernate.isInitialized(anggota.getPw())) {
            try {
                Wilayah pw = (Wilayah) Hibernate.unproxy(anggota.getPw());
                dto.setPw(modelMapper.map(pw, id.or.persis.pemudi.annisaservice.dto.jamiyyah.PwDto.class));
            } catch (Exception e) {
                log.warn("Failed to map PW for anggota {}: {}", anggota.getNpa(), e.getMessage());
            }
        }

        // Map PD (Daerah) - safely unproxy to handle Hibernate proxies
        if (anggota.getPd() != null && Hibernate.isInitialized(anggota.getPd())) {
            try {
                Daerah pd = (Daerah) Hibernate.unproxy(anggota.getPd());
                dto.setPd(modelMapper.map(pd, id.or.persis.pemudi.annisaservice.dto.jamiyyah.PdDto.class));
            } catch (Exception e) {
                log.warn("Failed to map PD for anggota {}: {}", anggota.getNpa(), e.getMessage());
            }
        }

        // Map PC (Cabang) - safely unproxy to handle Hibernate proxies
        if (anggota.getPc() != null && Hibernate.isInitialized(anggota.getPc())) {
            try {
                Cabang pc = (Cabang) Hibernate.unproxy(anggota.getPc());
                dto.setPc(modelMapper.map(pc, id.or.persis.pemudi.annisaservice.dto.jamiyyah.PcDto.class));
            } catch (Exception e) {
                log.warn("Failed to map PC for anggota {}: {}", anggota.getNpa(), e.getMessage());
            }
        }

        // Map Provinsi - safely unproxy to handle Hibernate proxies
        if (anggota.getProvinsi() != null && Hibernate.isInitialized(anggota.getProvinsi())) {
            try {
                Provinsi provinsi = (Provinsi) Hibernate.unproxy(anggota.getProvinsi());
                dto.setProvinsi(modelMapper.map(provinsi, id.or.persis.pemudi.annisaservice.dto.jamiyyah.ProvinsiDto.class));
            } catch (Exception e) {
                log.warn("Failed to map Provinsi for anggota {}: {}", anggota.getNpa(), e.getMessage());
            }
        }

        // Map Kabupaten - safely unproxy to handle Hibernate proxies
        if (anggota.getKabupaten() != null && Hibernate.isInitialized(anggota.getKabupaten())) {
            try {
                Kabupaten kabupaten = (Kabupaten) Hibernate.unproxy(anggota.getKabupaten());
                dto.setKabupaten(modelMapper.map(kabupaten, id.or.persis.pemudi.annisaservice.dto.jamiyyah.KabupatenDto.class));
            } catch (Exception e) {
                log.warn("Failed to map Kabupaten for anggota {}: {}", anggota.getNpa(), e.getMessage());
            }
        }

        // Map Kecamatan - safely unproxy to handle Hibernate proxies
        if (anggota.getKecamatan() != null && Hibernate.isInitialized(anggota.getKecamatan())) {
            try {
                Kecamatan kecamatan = (Kecamatan) Hibernate.unproxy(anggota.getKecamatan());
                dto.setKecamatan(modelMapper.map(kecamatan, id.or.persis.pemudi.annisaservice.dto.jamiyyah.KecamatanDto.class));
            } catch (Exception e) {
                log.warn("Failed to map Kecamatan for anggota {}: {}", anggota.getNpa(), e.getMessage());
            }
        }

        // Map Desa - safely unproxy to handle Hibernate proxies
        if (anggota.getDesa() != null && Hibernate.isInitialized(anggota.getDesa())) {
            try {
                Desa desa = (Desa) Hibernate.unproxy(anggota.getDesa());
                dto.setDesa(modelMapper.map(desa, id.or.persis.pemudi.annisaservice.dto.jamiyyah.DesaDto.class));
            } catch (Exception e) {
                log.warn("Failed to map Desa for anggota {}: {}", anggota.getNpa(), e.getMessage());
            }
        }

        // Map Jenjang Pendidikan - safely unproxy to handle Hibernate proxies
        if (anggota.getJenjangPendidikan() != null && Hibernate.isInitialized(anggota.getJenjangPendidikan())) {
            try {
                MasterPendidikan pendidikan = (MasterPendidikan) Hibernate.unproxy(anggota.getJenjangPendidikan());
                dto.setJenjangPendidikan(modelMapper.map(pendidikan, id.or.persis.pemudi.annisaservice.dto.jamiyyah.MasterPendidikanDto.class));
            } catch (Exception e) {
                log.warn("Failed to map Jenjang Pendidikan for anggota {}: {}", anggota.getNpa(), e.getMessage());
            }
        }

        return dto;
    }


    private void setReferenceData(Anggota anggota, AnggotaRequestDto dto) {
        if (anggotaRepository.findByNpaAndDeletedAtIsNull(dto.getNpa()).isPresent()) {
            throw new BusinessException(HttpStatus.FOUND, "NPA_ALREADY_EXIST", "NPA ALREADY EXIST");
        }
        Provinsi provinsi = helperUtilService.getProvinsiById(dto.getProvinsi().getId());
        Kabupaten kabupaten = helperUtilService.getKabupatenById(dto.getKabupaten().getId());
        Kecamatan kecamatan = helperUtilService.getKecamatanById(dto.getKecamatan().getId());
        MasterPendidikan masterPendidikan =
                helperUtilService.getMasterPendidikanById(dto.getJenjangPendidikan().getId());
        Desa desa = helperUtilService.getDesaByid(dto.getDesa().getId());
        Wilayah pw = wilayahService.getByKodeWilayah(dto.getPw().getKdPw());
        Cabang pc = cabangService.getByKodeCabang(dto.getPc().getKdPc());
        Daerah pd = daerahService.getByKodeDaerah(dto.getPd().getKdPd());
        anggota.setKecamatan(kecamatan);
        anggota.setJenjangPendidikan(masterPendidikan);
        anggota.setProvinsi(provinsi);
        anggota.setDesa(desa);
        anggota.setPc(pc);
        anggota.setPw(pw);
        anggota.setPd(pd);
        anggota.setKabupaten(kabupaten);
    }


    private Anggota convertToEntity(AnggotaRequestDto anggotaDto) {
        Anggota anggota = new Anggota();

        // Map basic String fields
        anggota.setNpa(anggotaDto.getNpa());
        anggota.setNama(anggotaDto.getNama());
        anggota.setTempat(anggotaDto.getTempat());
        anggota.setTanggalLahir(anggotaDto.getTanggalLahir());
        anggota.setPekerjaan(anggotaDto.getPekerjaan());
        anggota.setPj(anggotaDto.getPj());
        anggota.setNamaPj(anggotaDto.getNamaPj());
        anggota.setEmail(anggotaDto.getEmail());
        anggota.setNoTelpon(anggotaDto.getNoTelpon());
        anggota.setAlamat(anggotaDto.getAlamat());
        anggota.setIdOtonom((short) anggotaDto.getIdOtonom());
        anggota.setMasaAktifKta(anggotaDto.getMasaAktifKta());
        anggota.setRegDate(anggotaDto.getRegDate());

        // Convert String to StatusMerital enum
        if (anggotaDto.getStatusMerital() != null) {
            anggota.setStatusMerital(convertToStatusMerital(anggotaDto.getStatusMerital()));
        }

        // Convert String to GolDarah enum
        if (anggotaDto.getGolDarah() != null) {
            anggota.setGolDarah(GolDarah.valueOf(anggotaDto.getGolDarah().toUpperCase()));
        }

        // Convert String to JenisKeanggotaan enum
        if (anggotaDto.getJenisKeanggotaan() != null) {
            anggota.setJenisKeanggotaan(convertToJenisKeanggotaan(anggotaDto.getJenisKeanggotaan()));
        }

        // Convert String to StatusAktif enum
        if (anggotaDto.getStatusAktif() != null) {
            anggota.setStatusAktif(convertToStatusAktif(anggotaDto.getStatusAktif()));
        }

        return anggota;
    }

    private StatusMerital convertToStatusMerital(String value) {
        String normalized = value.trim().toUpperCase();
        switch (normalized) {
            case "SINGLE":
                return StatusMerital.SINGLE;
            case "MENIKAH":
                return StatusMerital.MENIKAH;
            case "DUDA":
            case "JANDA":
                return StatusMerital.JANDA;
            default:
                throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_STATUS_MERITAL",
                        "Invalid status merital: " + value);
        }
    }

    private JenisKeanggotaan convertToJenisKeanggotaan(String value) {
        String normalized = value.trim().toUpperCase();
        switch (normalized) {
            case "BIASA":
                return JenisKeanggotaan.BIASA;
            case "TERSIAR":
            case "KEHORMATAN":
                return JenisKeanggotaan.TERSIAR;
            default:
                throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_JENIS_KEANGGOTAAN",
                        "Invalid jenis keanggotaan: " + value);
        }
    }

    private StatusAktif convertToStatusAktif(String value) {
        String normalized = value.trim().toUpperCase().replace(" ", "_");
        switch (normalized) {
            case "ACTIVE":
            case "AKTIF":
            case "ANGGOTA_BARU":
                return StatusAktif.ACTIVE;
            case "NON_ACTIVE":
            case "NON_AKTIF":
                return StatusAktif.NON_ACTIVE;
            case "BELUM_HEREGISTRASI":
            case "TIDAK_HEREGISTRASI":
                return StatusAktif.TIDAK_HEREGISTRASI;
            case "MENINGGAL":
                return StatusAktif.MENINGGAL;
            default:
                throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_STATUS_AKTIF",
                        "Invalid status aktif: " + value);
        }
    }

    public BaseResponse<AnggotaDto> update(Principal principal, String idAnggota, AnggotaRequestDto anggotaDto) {
        final long start = System.nanoTime();
        Anggota anggotaExist = anggotaRepository.findById(idAnggota)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, GlobalMessage.ANGGOTA_NOT_FOUND.code,
                        GlobalMessage.ANGGOTA_NOT_FOUND.message));
        this.setReferenceUpdateData(anggotaDto, anggotaExist);
        anggotaExist.setUpdatedAt(LocalDateTime.now());
        Anggota result = anggotaRepository.save(anggotaExist);

        final long end = System.nanoTime();
        return ResponseBuilder.buildResponse(HttpStatus.OK, ((end - start) / 1000000), GlobalMessage.SUCCESS.message,
                convertToDto(result));
    }

    private void setReferenceUpdateData(AnggotaRequestDto anggotaDto, Anggota anggotaExist) {

        boolean npaIsNotUsed = anggotaRepository.findByNpaAndDeletedAtIsNull(anggotaDto.getNpa())
                .map(anggota -> anggota.getId().equals(anggotaExist.getId()))
                .orElse(true);

        if (!npaIsNotUsed) {
            throw new BusinessException(HttpStatus.FOUND, GlobalMessage.NPA_ALREADY_EXIST.code,
                    GlobalMessage.NPA_ALREADY_EXIST.message);
        }

        Provinsi provinsi = Optional.ofNullable(anggotaDto.getProvinsi())
                .map(ProvinsiDto::getId)
                .map(helperUtilService::getProvinsiById)
                .orElse(anggotaExist.getProvinsi());
        anggotaExist.setProvinsi(provinsi);
        anggotaDto.setProvinsi(null);

        Kabupaten kabupaten = Optional.ofNullable(anggotaDto.getKabupaten())
                .map(KabupatenDto::getId)
                .map(helperUtilService::getKabupatenById)
                .orElse(anggotaExist.getKabupaten());
        anggotaExist.setKabupaten(kabupaten);
        anggotaDto.setKabupaten(null);

        Kecamatan kecamatan = Optional.ofNullable(anggotaDto.getKecamatan())
                .map(KecamatanDto::getId)
                .map(helperUtilService::getKecamatanById)
                .orElse(anggotaExist.getKecamatan());
        anggotaExist.setKecamatan(kecamatan);
        anggotaDto.setKecamatan(null);

        Wilayah wilayah = Optional.ofNullable(anggotaDto.getPw())
                .map(WilayahDto::getKdPw)
                .map(wilayahService::getByKodeWilayah)
                .orElse(anggotaExist.getPw());
        anggotaExist.setPw(wilayah);
        anggotaDto.setPw(null);

        Cabang cabang = Optional.ofNullable(anggotaDto.getPc())
                .map(CabangRequest::getKdPc)
                .map(cabangService::getByKodeCabang)
                .orElse(anggotaExist.getPc());
        anggotaExist.setPc(cabang);
        anggotaDto.setPc(null);

        Daerah daerah = Optional.ofNullable(anggotaDto.getPd())
                .map(DaerahRequest::getKdPd)
                .map(daerahService::getByKodeDaerah)
                .orElse(anggotaExist.getPd());
        anggotaExist.setPd(daerah);
        anggotaDto.setPd(null);

        Desa desa = Optional.ofNullable(anggotaDto.getDesa())
                .map(DesaDto::getId)
                .map(helperUtilService::getDesaByid)
                .orElse(anggotaExist.getDesa());
        anggotaExist.setDesa(desa);
        anggotaDto.setDesa(null);

        MasterPendidikan masterPendidikan = Optional.ofNullable(anggotaDto.getJenjangPendidikan())
                .map(MasterPendidikanDto::getId)
                .map(helperUtilService::getMasterPendidikanById)
                .orElse(anggotaExist.getJenjangPendidikan());
        anggotaExist.setJenjangPendidikan(masterPendidikan);
        anggotaDto.setJenjangPendidikan(null);

        modelMapper.map(anggotaDto, anggotaExist);

    }

    public BaseResponse<CheckAnggotaDto> check(CheckAnggotaRequest request) {
        return anggotaRepository.findByNpaAndDeletedAtIsNull(request.getNpa())
                .map(anggota -> ResponseBuilder.<BaseResponse<CheckAnggotaDto>>buildResponse(
                        HttpStatus.OK,
                        0,
                        "",
                        CheckAnggotaDto.valueOf(anggota)
                        )
                )
                .orElseGet(() -> ResponseBuilder.buildResponse(
                        HttpStatus.NOT_FOUND,
                        0,
                        "Data anggota tidak ditemukan",
                        null
                ));
    }

    public void sendEmail(SendEmailAnggotaRequest request) {
        Anggota anggota = anggotaRepository.findByNpaAndDeletedAtIsNull(request.getNpa())
                .orElseThrow(() -> new ResourceNotFoundException("Data anggota tidak ditemukan"));

        mailService.sendMail(new MailMessageContent(
                "Selamat datang di ANNISA Online",
                request.getEmail(),
                "Berikut informasi keanggotaan anda: " + anggota)
        );
    }

    public Long countAnggota() {
        return anggotaRepository.countByDeletedAtIsNull();
    }

    public List<Anggota> findAllByDeletedAtIsNull() {
        return anggotaRepository.findAllByDeletedAtIsNull();
    }

    public BaseResponse<String> uploadFotoAngotaByNpa(Principal principal, String npa, MultipartFile file) {
        final long start = System.nanoTime();
        Anggota anggota = setReferenceAndValidateData(npa, file);
        anggotaRepository.save(anggota);
        final long end = System.nanoTime();
        return ResponseBuilder.buildResponse(HttpStatus.OK, ((end - start) / 1000000), GlobalMessage.SUCCESS.message,
                "successfully changed foto anggota : " + anggota.getNama());
    }

    private Anggota setReferenceAndValidateData(String npa, MultipartFile file) {
        Anggota anggota =
                anggotaRepository.findByNpaAndDeletedAtIsNull(npa).orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND,
                        GlobalMessage.ANGGOTA_NOT_FOUND.code, GlobalMessage.ANGGOTA_NOT_FOUND.message));
        String fileName = anggota.getNama().concat("_")
                .concat(LocalDateTime.now().format(DateTimeFormatter.ofPattern("ddMMyyyy_HHmmss")))
                .concat(".")
                .concat(Objects.requireNonNull(StringUtils.getFilenameExtension(file.getOriginalFilename())));
        String prefixFileName = BASE_PREFIX_IMAGE_ANGGOTA
                .concat(anggota.getPw().getNamaWilayah().trim()).concat(SLASH_STRING)
                .concat(anggota.getPd().getNamaPd().trim()).concat(SLASH_STRING)
                .concat(anggota.getPc().getNamaPc().trim()).concat(SLASH_STRING)
                .concat(anggota.getNamaPj()).concat(SLASH_STRING)
                .concat(fileName);
        storageService.uploadFile(file, prefixFileName);
        anggota.setFoto(fileName);
        return anggota;
    }

    public Map<String, Object> downloadFotoAngotaByNpa(String npa, Principal principal) {
        return getDownloadFotoMap(npa);
    }

    public BaseResponse<BaseImageDto> detailFotoAnggotaByNpa(Principal principal, String npa) {
        return getDetailFoto(npa);
    }

    public BaseResponse<String> uploadFotoProfile(Principal principal, MultipartFile file) {
        final long start = System.nanoTime();
        Anggota anggota = setReferenceAndValidateData(principal.getName(), file);
        anggotaRepository.save(anggota);
        final long end = System.nanoTime();
        return ResponseBuilder.buildResponse(HttpStatus.OK, ((end - start) / 1000000), GlobalMessage.SUCCESS.message,
                "Successfully changed your profile picture");
    }

    public BaseResponse<BaseImageDto> detailFotoProfile(Principal principal) {
        String npa = principal.getName();
        return getDetailFoto(npa);
    }

    private BaseResponse<BaseImageDto> getDetailFoto(String npa) {
        final long start = System.nanoTime();
        Anggota anggota = anggotaRepository.findByNpaAndDeletedAtIsNull(npa)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, GlobalMessage.NPA_NOT_FOUND.code,
                        GlobalMessage.NPA_NOT_FOUND.message));
        String prefixFotoLocated;
        if ("default.png".equals(anggota.getFoto())) {
            prefixFotoLocated = "static/".concat(anggota.getFoto());
        } else {
            prefixFotoLocated = BASE_PREFIX_IMAGE_ANGGOTA
                    .concat(anggota.getPw().getNamaWilayah().trim()).concat(SLASH_STRING)
                    .concat(anggota.getPd().getNamaPd().trim()).concat(SLASH_STRING)
                    .concat(anggota.getPc().getNamaPc().trim()).concat(SLASH_STRING)
                    .concat(anggota.getNamaPj()).concat(SLASH_STRING)
                    .concat(anggota.getFoto());
        }
        String imgScr = storageService.getUriEndPoint(prefixFotoLocated);

        BaseImageDto baseImageDto = BaseImageDto.builder()
                .imgScr(imgScr)
                .name(anggota.getNama().concat("(" + anggota.getNpa() + ")")).build();
        final long end = System.nanoTime();
        return ResponseBuilder.buildResponse(HttpStatus.OK, ((end - start) / 1000000), GlobalMessage.SUCCESS.message,
                baseImageDto);
    }


    public Map<String, Object> downloadProfilePhoto(Principal principal) {
        return getDownloadFotoMap(principal.getName());
    }

    private Map<String, Object> getDownloadFotoMap(String npa) {
        Anggota anggota = anggotaRepository.findByNpaAndDeletedAtIsNull(npa)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, GlobalMessage.ANGGOTA_NOT_FOUND.code,
                        GlobalMessage.ANGGOTA_NOT_FOUND.message));
        String prefixFotoLocated;
        if ("default.png".equals(anggota.getFoto())) {
            prefixFotoLocated = "static/".concat(anggota.getFoto());
        } else {
            prefixFotoLocated = BASE_PREFIX_IMAGE_ANGGOTA
                    .concat(anggota.getPw().getNamaWilayah().trim()).concat(SLASH_STRING)
                    .concat(anggota.getPd().getNamaPd().trim()).concat(SLASH_STRING)
                    .concat(anggota.getPc().getNamaPc().trim()).concat(SLASH_STRING)
                    .concat(anggota.getNamaPj()).concat(SLASH_STRING)
                    .concat(anggota.getFoto());
        }

        byte[] imageByte = storageService.downloadFile(prefixFotoLocated);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put(DATA, imageByte);
        result.put(FILE_NAME, anggota.getFoto());
        return result;
    }

    /**
     * Soft delete Anggota by ID
     *
     * @param principal authenticated user
     * @param idAnggota ID of the anggota to soft delete
     * @return success response
     */
    public BaseResponse<String> softDelete(Principal principal, String idAnggota) {
        final long start = System.nanoTime();

        // Find the anggota
        Anggota anggota = anggotaRepository.findById(idAnggota)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, GlobalMessage.ANGGOTA_NOT_FOUND.code,
                        GlobalMessage.ANGGOTA_NOT_FOUND.message));

        // Check if already deleted
        if (anggota.getDeletedAt() != null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "ALREADY_DELETED",
                    "Anggota has already been deleted");
        }

        // Get the current user
        Login user = loginService.getUserByNpa(principal.getName());

        // Set soft delete fields
        anggota.setDeleted(true);
        anggota.setDeletedAt(LocalDateTime.now());
        anggota.setDeletedBy(user.getIdLogin());

        // Save the changes
        anggotaRepository.save(anggota);

        final long end = System.nanoTime();
        log.info("Soft deleted anggota: {} (NPA: {}) by user: {}",
                anggota.getNama(), anggota.getNpa(), principal.getName());

        return ResponseBuilder.buildResponse(HttpStatus.OK, ((end - start) / 1000000),
                GlobalMessage.SUCCESS.message,
                "Successfully soft deleted anggota: " + anggota.getNama());
    }

    /**
     * Restore soft deleted Anggota by ID
     *
     * @param principal authenticated user
     * @param idAnggota ID of the anggota to restore
     * @return success response
     */
    public BaseResponse<String> restore(Principal principal, String idAnggota) {
        final long start = System.nanoTime();

        // Find the anggota (including soft deleted ones)
        Anggota anggota = anggotaRepository.findById(idAnggota)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, GlobalMessage.ANGGOTA_NOT_FOUND.code,
                        GlobalMessage.ANGGOTA_NOT_FOUND.message));

        // Check if not deleted
        if (anggota.getDeletedAt() == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "NOT_DELETED",
                    "Anggota is not deleted and cannot be restored");
        }

        // Restore by clearing soft delete fields
        anggota.setDeleted(false);
        anggota.setDeletedAt(null);
        anggota.setDeletedBy(null);
        anggota.setUpdatedAt(LocalDateTime.now());

        // Save the changes
        anggotaRepository.save(anggota);

        final long end = System.nanoTime();
        log.info("Restored anggota: {} (NPA: {}) by user: {}",
                anggota.getNama(), anggota.getNpa(), principal.getName());

        return ResponseBuilder.buildResponse(HttpStatus.OK, ((end - start) / 1000000),
                GlobalMessage.SUCCESS.message,
                "Successfully restored anggota: " + anggota.getNama());
    }

    /**
     * Soft delete Anggota by NPA
     *
     * @param principal authenticated user
     * @param npa       NPA of the anggota to soft delete
     * @return success response
     */
    public BaseResponse<String> softDeleteByNpa(Principal principal, String npa) {
        final long start = System.nanoTime();

        // Find the anggota by NPA (only non-deleted records)
        Anggota anggota = anggotaRepository.findByNpaAndDeletedAtIsNull(npa)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, GlobalMessage.ANGGOTA_NOT_FOUND.code,
                        GlobalMessage.ANGGOTA_NOT_FOUND.message));

        // Get the current user
        Login user = loginService.getUserByNpa(principal.getName());

        // Set soft delete fields
        anggota.setDeleted(true);
        anggota.setDeletedAt(LocalDateTime.now());
        anggota.setDeletedBy(user.getIdLogin());

        // Save the changes
        anggotaRepository.save(anggota);

        final long end = System.nanoTime();
        log.info("Soft deleted anggota by NPA: {} - {} by user: {}",
                anggota.getNpa(), anggota.getNama(), principal.getName());

        return ResponseBuilder.buildResponse(HttpStatus.OK, ((end - start) / 1000000),
                GlobalMessage.SUCCESS.message,
                "Successfully soft deleted anggota: " + anggota.getNama() + " (NPA: " + anggota.getNpa() + ")");
    }

    /**
     * Permanently delete Anggota by ID (hard delete)
     *
     * @param principal authenticated user
     * @param idAnggota ID of the anggota to permanently delete
     * @return success response
     */
    public BaseResponse<String> permanentDelete(Principal principal, String idAnggota) {
        final long start = System.nanoTime();

        // Find the anggota
        Anggota anggota = anggotaRepository.findById(idAnggota)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, GlobalMessage.ANGGOTA_NOT_FOUND.code,
                        GlobalMessage.ANGGOTA_NOT_FOUND.message));

        // Store info for logging before deletion
        String npa = anggota.getNpa();
        String nama = anggota.getNama();

        // Permanently delete the record from database
        anggotaRepository.delete(anggota);

        final long end = System.nanoTime();
        log.warn("PERMANENTLY DELETED anggota: {} (NPA: {}) by user: {}. This action cannot be undone!",
                nama, npa, principal.getName());

        return ResponseBuilder.buildResponse(HttpStatus.OK, ((end - start) / 1000000),
                GlobalMessage.SUCCESS.message,
                "Successfully permanently deleted anggota: " + nama + " (NPA: " + npa + ")");
    }
}
