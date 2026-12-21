package id.or.persis.pemudi.annisaservice.controller;

import id.or.persis.pemudi.annisaservice.dto.anggota.AnggotaDto;
import id.or.persis.pemudi.annisaservice.dto.anggota.AnggotaFilter;
import id.or.persis.pemudi.annisaservice.dto.anggota.AnggotaRequestDto;
import id.or.persis.pemudi.annisaservice.dto.anggota.BaseImageDto;
import id.or.persis.pemudi.annisaservice.dto.anggota.CheckAnggotaDto;
import id.or.persis.pemudi.annisaservice.exception.BaseResponse;
import id.or.persis.pemudi.annisaservice.exception.ResponseBuilder;
import id.or.persis.pemudi.annisaservice.request.CheckAnggotaRequest;
import id.or.persis.pemudi.annisaservice.request.SendEmailAnggotaRequest;
import id.or.persis.pemudi.annisaservice.service.anggota.AnggotaService;
import id.or.persis.pemudi.annisaservice.service.anggota.CsvExportService;
import id.or.persis.pemudi.annisaservice.service.anggota.ExcelExportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * REST API Controller for Anggota (Member) Management
 * <p>
 * Created by IntelliJ IDEA.
 * Project : Annisa Service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Date: 09/10/25
 * Time: 15.15
 */

/**
 * Data induk anggota. Izin: baca {@code anggota.read_*}, tambah {@code anggota.create}, ubah
 * {@code anggota.update_*}, hapus/tempat sampah {@code anggota.delete}. Semua dibatasi cakupan
 * wilayah pengguna (PW/PD/PC/PJ); superadmin dan pengurus PP tanpa batas.
 */
@Log4j2
@RestController
@RequestMapping("/api/v1/anggota")
@RequiredArgsConstructor
@Tag(name = "Anggota", description = "Data induk anggota, dibatasi izin dan cakupan wilayah")
@SecurityRequirement(name = "Bearer Authentication")
public class AnggotaController {

    private final AnggotaService anggotaService;
    private final ExcelExportService excelExportService;
    private final CsvExportService csvExportService;

    @PostMapping
    @Operation(summary = "Tambah anggota (anggota.create)")
    public ResponseEntity<BaseResponse<AnggotaDto>> createAnggota(@AuthenticationPrincipal Jwt jwt,
                                                                  @Valid @RequestBody AnggotaRequestDto request) {
        return respon(HttpStatus.CREATED, () -> anggotaService.tambah(jwt, request));
    }

    @GetMapping
    @Operation(summary = "Daftar anggota dalam cakupan (anggota.read_*)",
            description = "Filter opsional: npa (awalan), nama, email, noTelpon, statusMerital, golDarah, statusAktif, "
                    + "levelPkp, jenisKeanggotaan, statusHer, pw, pd, pc. Urutan: sort=nama,asc.")
    public ResponseEntity<BaseResponse<Page<AnggotaDto>>> getAllAnggota(
            @AuthenticationPrincipal Jwt jwt,
            @ParameterObject AnggotaFilter filter,
            @ParameterObject @PageableDefault(size = 20, sort = "nama") Pageable pageable) {
        return respon(HttpStatus.OK, () -> anggotaService.daftar(jwt, filter, pageable));
    }

    @GetMapping("/trash")
    @Operation(summary = "Tempat sampah anggota dalam cakupan (anggota.delete)")
    public ResponseEntity<BaseResponse<Page<AnggotaDto>>> getTrash(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) String q,
            @ParameterObject @PageableDefault(size = 20, sort = "deletedAt", direction = org.springframework.data.domain.Sort.Direction.DESC) Pageable pageable) {
        return respon(HttpStatus.OK, () -> anggotaService.sampah(jwt, q, pageable));
    }

    @GetMapping("/npa/{npa}")
    @Operation(summary = "Detail anggota (data sendiri, atau anggota.read_* dalam cakupan)")
    public ResponseEntity<BaseResponse<AnggotaDto>> getAnggotaByNpa(@AuthenticationPrincipal Jwt jwt,
                                                                    @PathVariable String npa) {
        return respon(HttpStatus.OK, () -> anggotaService.detail(jwt, npa));
    }

    @PutMapping("/{idAnggota}")
    @Operation(summary = "Ubah anggota oleh pengurus (anggota.update_*); NPA tidak dapat diubah")
    public ResponseEntity<BaseResponse<AnggotaDto>> updateAnggota(@AuthenticationPrincipal Jwt jwt,
                                                                  @PathVariable String idAnggota,
                                                                  @Valid @RequestBody AnggotaRequestDto request) {
        return respon(HttpStatus.OK, () -> anggotaService.ubah(jwt, idAnggota, request));
    }

    @PutMapping("/current/{npa}")
    @Operation(summary = "Ubah data pribadi sendiri (tanpa status, jam'iyyah, masa aktif KTA, level PKP)")
    public ResponseEntity<BaseResponse<AnggotaDto>> updateCurrentAnggota(@AuthenticationPrincipal Jwt jwt,
                                                                         @PathVariable String npa,
                                                                         @Valid @RequestBody AnggotaRequestDto request) {
        return respon(HttpStatus.OK, () -> anggotaService.ubahDiriSendiri(jwt, npa, request));
    }

    @DeleteMapping("/{idAnggota}")
    @Operation(summary = "Pindahkan ke tempat sampah (anggota.delete)")
    public ResponseEntity<BaseResponse<String>> softDeleteAnggota(@AuthenticationPrincipal Jwt jwt,
                                                                  @PathVariable String idAnggota) {
        return respon(HttpStatus.OK, () -> anggotaService.hapus(jwt, idAnggota));
    }

    @DeleteMapping("/npa/{npa}")
    @Operation(summary = "Pindahkan ke tempat sampah berdasarkan NPA (anggota.delete)")
    public ResponseEntity<BaseResponse<String>> softDeleteAnggotaByNpa(@AuthenticationPrincipal Jwt jwt,
                                                                       @PathVariable String npa) {
        return respon(HttpStatus.OK, () -> anggotaService.hapusByNpa(jwt, npa));
    }

    @PostMapping("/{idAnggota}/restore")
    @Operation(summary = "Pulihkan dari tempat sampah (anggota.delete)")
    public ResponseEntity<BaseResponse<String>> restoreAnggota(@AuthenticationPrincipal Jwt jwt,
                                                               @PathVariable String idAnggota) {
        return respon(HttpStatus.OK, () -> anggotaService.pulihkan(jwt, idAnggota));
    }

    @DeleteMapping("/{idAnggota}/permanent")
    @Operation(summary = "Hapus permanen data di tempat sampah (anggota.delete)")
    public ResponseEntity<BaseResponse<String>> permanentDeleteAnggota(@AuthenticationPrincipal Jwt jwt,
                                                                       @PathVariable String idAnggota) {
        return respon(HttpStatus.OK, () -> anggotaService.hapusPermanen(jwt, idAnggota));
    }

    @PostMapping("/check")
    @Operation(summary = "Cek keberadaan NPA")
    public ResponseEntity<BaseResponse<CheckAnggotaDto>> checkAnggota(@Valid @RequestBody CheckAnggotaRequest request) {
        return ResponseEntity.ok(anggotaService.check(request));
    }

    @PostMapping("/send-email")
    @Operation(summary = "Kirim info keanggotaan ke email (data sendiri atau dalam cakupan)")
    public ResponseEntity<String> sendEmailAnggota(@AuthenticationPrincipal Jwt jwt,
                                                   @Valid @RequestBody SendEmailAnggotaRequest request) {
        anggotaService.sendEmail(jwt, request);
        return ResponseEntity.ok("Email sent successfully");
    }

    @GetMapping("/count")
    @Operation(summary = "Jumlah anggota (belum dihapus)")
    public ResponseEntity<Long> countAnggota() {
        return ResponseEntity.ok(anggotaService.countAnggota());
    }

    // ------------------------------------------------------------------ foto

    @PostMapping("/photo/{npa}")
    @Operation(summary = "Unggah foto anggota (data sendiri, atau anggota.update_* dalam cakupan)")
    public ResponseEntity<BaseResponse<String>> uploadFotoAnggota(@AuthenticationPrincipal Jwt jwt,
                                                                  @PathVariable String npa,
                                                                  @RequestParam("file") MultipartFile file) {
        anggotaService.wajibAksesFoto(jwt, npa, true);
        return ResponseEntity.ok(anggotaService.uploadFotoAngotaByNpa(npa, file));
    }

    @GetMapping("/photo/{npa}")
    @Operation(summary = "Tautan foto anggota")
    public ResponseEntity<BaseResponse<BaseImageDto>> getDetailFotoAnggota(@AuthenticationPrincipal Jwt jwt,
                                                                           @PathVariable String npa) {
        anggotaService.wajibAksesFoto(jwt, npa, false);
        return ResponseEntity.ok(anggotaService.detailFotoAnggotaByNpa(npa));
    }

    @GetMapping("/photo/{npa}/download")
    @Operation(summary = "Unduh foto anggota")
    public ResponseEntity<byte[]> downloadFotoAnggota(@AuthenticationPrincipal Jwt jwt, @PathVariable String npa) {
        anggotaService.wajibAksesFoto(jwt, npa, false);
        return foto(anggotaService.downloadFotoAngotaByNpa(npa));
    }

    @PostMapping("/profile/photo")
    @Operation(summary = "Unggah foto profil sendiri")
    public ResponseEntity<BaseResponse<String>> uploadProfilePhoto(@AuthenticationPrincipal Jwt jwt,
                                                                   @RequestParam("file") MultipartFile file) {
        return ResponseEntity.ok(anggotaService.uploadFotoAngotaByNpa(jwt.getSubject(), file));
    }

    @GetMapping("/profile/photo")
    @Operation(summary = "Tautan foto profil sendiri")
    public ResponseEntity<BaseResponse<BaseImageDto>> getProfilePhotoDetails(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(anggotaService.detailFotoAnggotaByNpa(jwt.getSubject()));
    }

    @GetMapping("/profile/photo/download")
    @Operation(summary = "Unduh foto profil sendiri")
    public ResponseEntity<byte[]> downloadProfilePhoto(@AuthenticationPrincipal Jwt jwt) {
        return foto(anggotaService.downloadFotoAngotaByNpa(jwt.getSubject()));
    }

    // ------------------------------------------------------------------ ekspor

    @GetMapping("/export/excel")
    @Operation(summary = "Ekspor Excel anggota dalam cakupan, mengikuti filter daftar (anggota.read_*)")
    public ResponseEntity<byte[]> exportToExcel(@AuthenticationPrincipal Jwt jwt, @ParameterObject AnggotaFilter filter) {
        List<AnggotaDto> data = anggotaService.ekspor(jwt, filter);
        ByteArrayInputStream isi = excelExportService.exportToExcel(data);
        String nama = "Data_Anggota_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("ddMMyy_HHmmss")) + ".xlsx";
        log.info("Ekspor Excel {} anggota oleh {}", data.size(), jwt.getSubject());
        return unduhan(isi, nama, "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
    }

    @GetMapping("/export/csv")
    @Operation(summary = "Ekspor CSV anggota dalam cakupan, mengikuti filter daftar (anggota.read_*)")
    public ResponseEntity<byte[]> exportToCsv(@AuthenticationPrincipal Jwt jwt, @ParameterObject AnggotaFilter filter) {
        List<AnggotaDto> data = anggotaService.ekspor(jwt, filter);
        ByteArrayInputStream isi = csvExportService.exportToCsv(data);
        String nama = "DATA_ANGGOTA_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("ddMMyyyy_HHmmss")) + ".CSV";
        log.info("Ekspor CSV {} anggota oleh {}", data.size(), jwt.getSubject());
        return unduhan(isi, nama, "text/csv; charset=UTF-8");
    }

    // ------------------------------------------------------------------ bantuan

    private static <T> ResponseEntity<BaseResponse<T>> respon(HttpStatus status, Supplier<T> kerja) {
        long start = System.nanoTime();
        T data = kerja.get();
        return ResponseEntity.status(status)
                .body(ResponseBuilder.buildResponse(status, (System.nanoTime() - start) / 1_000_000, "Success", data));
    }

    private static ResponseEntity<byte[]> foto(Map<String, Object> hasil) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + hasil.get(AnggotaService.FILE_NAME) + "\"")
                .contentType(MediaType.IMAGE_JPEG)
                .body((byte[]) hasil.get(AnggotaService.DATA));
    }

    private static ResponseEntity<byte[]> unduhan(ByteArrayInputStream isi, String nama, String tipe) {
        try {
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + nama)
                    .header(HttpHeaders.CONTENT_TYPE, tipe)
                    .body(isi.readAllBytes());
        } catch (Exception e) {
            throw new IllegalStateException("Gagal membaca berkas ekspor", e);
        }
    }
}
