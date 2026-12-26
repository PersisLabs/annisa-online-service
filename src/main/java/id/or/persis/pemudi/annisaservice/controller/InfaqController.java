package id.or.persis.pemudi.annisaservice.controller;

import id.or.persis.pemudi.annisaservice.dto.infaq.AuditInfaqDto;
import id.or.persis.pemudi.annisaservice.dto.infaq.LaporanInfaqDto;
import id.or.persis.pemudi.annisaservice.dto.infaq.PengingatInfaqDto;
import id.or.persis.pemudi.annisaservice.dto.infaq.RekeningInfaqDto;
import id.or.persis.pemudi.annisaservice.dto.infaq.DaftarTagihanDto;
import id.or.persis.pemudi.annisaservice.dto.infaq.KartuInfaqDto;
import id.or.persis.pemudi.annisaservice.dto.infaq.KewajibanInfaqDto;
import id.or.persis.pemudi.annisaservice.dto.infaq.PembayaranInfaqDto;
import id.or.persis.pemudi.annisaservice.dto.infaq.TarifInfaqDto;
import id.or.persis.pemudi.annisaservice.exception.BaseResponse;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.exception.ResponseBuilder;
import id.or.persis.pemudi.annisaservice.request.infaq.AlasanRequest;
import id.or.persis.pemudi.annisaservice.request.infaq.CatatPembayaranRequest;
import id.or.persis.pemudi.annisaservice.service.berkas.BerkasS3;
import id.or.persis.pemudi.annisaservice.service.infaq.InfaqService;
import id.or.persis.pemudi.annisaservice.service.infaq.LaporanInfaqService;
import id.or.persis.pemudi.annisaservice.service.infaq.PengingatInfaq;
import id.or.persis.pemudi.annisaservice.service.infaq.RekeningInfaq;
import id.or.persis.pemudi.annisaservice.service.infaq.PembayaranInfaqService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.nio.charset.StandardCharsets;

import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;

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
@RestController
@RequestMapping("/api/v1/infaq")
@RequiredArgsConstructor
@Tag(name = "Infaq", description = "Infaq (iuran) bulanan anggota")
@SecurityRequirement(name = "Bearer Authentication")
public class InfaqController {

    private final InfaqService service;
    private final PembayaranInfaqService pembayaranService;
    private final RekeningInfaq rekeningInfaq;
    private final LaporanInfaqService laporanService;
    private final PengingatInfaq pengingat;

    @GetMapping("/saya")
    @Operation(summary = "Kartu infaq milik anggota yang login")
    public ResponseEntity<BaseResponse<KartuInfaqDto>> kartuSaya(@AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        return ok(start, service.kartu(jwt, jwt.getSubject()));
    }

    @PostMapping(value = "/saya/pembayaran", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Konfirmasi transfer infaq oleh anggota sendiri (bukti wajib); menunggu verifikasi bendahara")
    public ResponseEntity<BaseResponse<PembayaranInfaqDto>> ajukanSaya(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam("jumlahBulan") int jumlahBulan,
            @RequestParam("tanggalBayar") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tanggalBayar,
            @RequestParam(value = "catatan", required = false) String catatan,
            @RequestParam(value = "jumlahDiharapkan", required = false) Long jumlahDiharapkan,
            @RequestParam("bukti") MultipartFile bukti,
            HttpServletRequest http) {
        long start = System.nanoTime();
        PembayaranInfaqDto d = pembayaranService.ajukanSaya(jwt, jumlahBulan, tanggalBayar, catatan, jumlahDiharapkan, bukti,
                PendaftaranPublikController.ip(http));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ResponseBuilder.buildResponse(HttpStatus.CREATED, (System.nanoTime() - start) / 1_000_000, "Success", d));
    }

    @PostMapping("/saya/pembayaran/{id}/batal")
    @Operation(summary = "Anggota membatalkan konfirmasi transfernya sendiri selama menunggu verifikasi")
    public ResponseEntity<BaseResponse<PembayaranInfaqDto>> batalSaya(@AuthenticationPrincipal Jwt jwt, @PathVariable long id,
                                                                      @Valid @RequestBody AlasanRequest req, HttpServletRequest http) {
        long start = System.nanoTime();
        return ok(start, pembayaranService.batalSaya(jwt, id, req.alasan(), PendaftaranPublikController.ip(http)));
    }

    @GetMapping("/laporan")
    @Operation(summary = "Laporan infaq setahun: ringkasan, rekap per bulan dan per wilayah (infaq.report)")
    public ResponseEntity<BaseResponse<LaporanInfaqDto>> laporan(@AuthenticationPrincipal Jwt jwt, @RequestParam int tahun,
                                                                 @RequestParam(required = false) String pw,
                                                                 @RequestParam(required = false) String pd,
                                                                 @RequestParam(required = false) String pc) {
        long start = System.nanoTime();
        return ok(start, laporanService.laporan(jwt, tahun, pw, pd, pc));
    }

    @GetMapping("/laporan/ekspor")
    @Operation(summary = "Ekspor laporan infaq setahun ke Excel (infaq.report)")
    public ResponseEntity<byte[]> eksporLaporan(@AuthenticationPrincipal Jwt jwt, @RequestParam int tahun,
                                                @RequestParam(required = false) String pw,
                                                @RequestParam(required = false) String pd,
                                                @RequestParam(required = false) String pc) {
        return berkas(new BerkasS3.Unduhan("Laporan-Infaq-" + tahun + ".xlsx", BerkasS3.tipeKonten("x.xlsx"),
                laporanService.ekspor(jwt, tahun, pw, pd, pc)));
    }

    @GetMapping("/audit")
    @Operation(summary = "Jejak audit infaq, terbaru dulu (infaq.report)")
    public ResponseEntity<BaseResponse<Page<AuditInfaqDto>>> audit(@AuthenticationPrincipal Jwt jwt,
                                                                   @RequestParam(required = false) String aksi,
                                                                   @RequestParam(required = false) String cari,
                                                                   @RequestParam(defaultValue = "0") int page,
                                                                   @RequestParam(defaultValue = "20") int size) {
        long start = System.nanoTime();
        return ok(start, laporanService.audit(jwt, aksi, cari, page, size));
    }

    @GetMapping("/pengingat")
    @Operation(summary = "Status pengingat tunggakan dalam cakupan: aktif, jadwal, jumlah calon penerima (infaq.report)")
    public ResponseEntity<BaseResponse<PengingatInfaqDto.Status>> statusPengingat(@AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        return ok(start, pengingat.status(jwt));
    }

    @PostMapping("/pengingat/uji")
    @Operation(summary = "Kirim contoh pengingat tunggakan hanya ke kontak pengguna sendiri (infaq.report)")
    public ResponseEntity<BaseResponse<PengingatInfaqDto.HasilUji>> ujiPengingat(@AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        return ok(start, pengingat.uji(jwt));
    }

    @GetMapping("/rekening")
    @Operation(summary = "Rekening tujuan transfer infaq (satu rekening PP Pemudi PERSIS)")
    public ResponseEntity<BaseResponse<RekeningInfaqDto>> rekening() {
        long start = System.nanoTime();
        return ok(start, rekeningInfaq.rekening());
    }

    @GetMapping("/tarif")
    @Operation(summary = "Riwayat tarif infaq bulanan beserta tanggal berlakunya")
    public ResponseEntity<BaseResponse<List<TarifInfaqDto>>> tarif() {
        long start = System.nanoTime();
        List<TarifInfaqDto> d = service.tarif();
        return ResponseEntity.ok(ResponseBuilder.buildResponse(HttpStatus.OK, (System.nanoTime() - start) / 1_000_000, "Success", d));
    }

    @GetMapping("/anggota/{npa}/kewajiban")
    @Operation(summary = "Kewajiban infaq per bulan seorang anggota (diri sendiri, atau infaq.read dalam cakupan)")
    public ResponseEntity<BaseResponse<KewajibanInfaqDto>> kewajiban(@AuthenticationPrincipal Jwt jwt,
                                                                    @PathVariable String npa,
                                                                    @RequestParam(required = false) String sampai) {
        long start = System.nanoTime();
        KewajibanInfaqDto d = service.kewajiban(jwt, npa, periode(sampai));
        return ResponseEntity.ok(ResponseBuilder.buildResponse(HttpStatus.OK, (System.nanoTime() - start) / 1_000_000, "Success", d));
    }

    @GetMapping("/anggota/{npa}/kartu")
    @Operation(summary = "Kartu infaq: status tiap bulan wajib (LUNAS/MENUNGGU/TUNGGAK/MENDATANG) dan riwayat pembayaran")
    public ResponseEntity<BaseResponse<KartuInfaqDto>> kartu(@AuthenticationPrincipal Jwt jwt, @PathVariable String npa) {
        long start = System.nanoTime();
        return ok(start, service.kartu(jwt, npa));
    }

    @GetMapping("/tagihan")
    @Operation(summary = "Daftar tagihan anggota dalam cakupan (infaq.read); status: TUNGGAK, LUNAS, TIDAK_WAJIB")
    public ResponseEntity<BaseResponse<DaftarTagihanDto>> tagihan(@AuthenticationPrincipal Jwt jwt,
                                                                @RequestParam(required = false) String pw,
                                                                @RequestParam(required = false) String pd,
                                                                @RequestParam(required = false) String pc,
                                                                @RequestParam(required = false) String cari,
                                                                @RequestParam(required = false) String status,
                                                                @RequestParam(defaultValue = "0") int page,
                                                                @RequestParam(defaultValue = "20") int size) {
        long start = System.nanoTime();
        return ok(start, service.tagihan(jwt, pw, pd, pc, cari, status, page, size));
    }

    @GetMapping("/pembayaran")
    @Operation(summary = "Daftar transaksi infaq dalam cakupan (infaq.read), terbaru dulu")
    public ResponseEntity<BaseResponse<Page<PembayaranInfaqDto>>> daftarPembayaran(@AuthenticationPrincipal Jwt jwt,
                                                                                 @RequestParam(required = false) String status,
                                                                                 @RequestParam(required = false) String npa,
                                                                                 @RequestParam(defaultValue = "0") int page,
                                                                                 @RequestParam(defaultValue = "20") int size) {
        long start = System.nanoTime();
        return ok(start, pembayaranService.daftar(jwt, status, npa, page, size));
    }

    @PostMapping("/pembayaran")
    @Operation(summary = "Catat pembayaran infaq (infaq.create); dialokasikan ke bulan tertua yang belum terbayar")
    public ResponseEntity<BaseResponse<PembayaranInfaqDto>> catat(@AuthenticationPrincipal Jwt jwt,
                                                                  @Valid @RequestBody CatatPembayaranRequest req,
                                                                  HttpServletRequest http) {
        long start = System.nanoTime();
        PembayaranInfaqDto d = pembayaranService.catat(jwt, req, PendaftaranPublikController.ip(http));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ResponseBuilder.buildResponse(HttpStatus.CREATED, (System.nanoTime() - start) / 1_000_000, "Success", d));
    }

    @PostMapping("/pembayaran/{id}/batal")
    @Operation(summary = "Batalkan pembayaran infaq beserta alasannya (infaq.cancel)")
    public ResponseEntity<BaseResponse<PembayaranInfaqDto>> batal(@AuthenticationPrincipal Jwt jwt, @PathVariable long id,
                                                                  @Valid @RequestBody AlasanRequest req, HttpServletRequest http) {
        long start = System.nanoTime();
        return ok(start, pembayaranService.batal(jwt, id, req.alasan(), PendaftaranPublikController.ip(http)));
    }

    @PostMapping("/pembayaran/{id}/verifikasi")
    @Operation(summary = "Verifikasi pembayaran infaq oleh bendahara selain pencatat (infaq.verify)")
    public ResponseEntity<BaseResponse<PembayaranInfaqDto>> verifikasi(@AuthenticationPrincipal Jwt jwt, @PathVariable long id,
                                                                       HttpServletRequest http) {
        long start = System.nanoTime();
        return ok(start, pembayaranService.verifikasi(jwt, id, PendaftaranPublikController.ip(http)));
    }

    @PostMapping("/pembayaran/{id}/tolak")
    @Operation(summary = "Tolak pembayaran infaq beserta alasannya (infaq.verify, bukan pencatat)")
    public ResponseEntity<BaseResponse<PembayaranInfaqDto>> tolak(@AuthenticationPrincipal Jwt jwt, @PathVariable long id,
                                                                  @Valid @RequestBody AlasanRequest req, HttpServletRequest http) {
        long start = System.nanoTime();
        return ok(start, pembayaranService.tolak(jwt, id, req.alasan(), PendaftaranPublikController.ip(http)));
    }

    @PostMapping(value = "/pembayaran/{id}/bukti", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Lampirkan bukti transfer JPG/PNG/PDF maks 5 MB (infaq.create, selama menunggu verifikasi)")
    public ResponseEntity<BaseResponse<PembayaranInfaqDto>> unggahBukti(@AuthenticationPrincipal Jwt jwt, @PathVariable long id,
                                                                        @RequestParam("file") MultipartFile file,
                                                                        HttpServletRequest http) {
        long start = System.nanoTime();
        return ok(start, pembayaranService.unggahBukti(jwt, id, file, PendaftaranPublikController.ip(http)));
    }

    @GetMapping("/pembayaran/{id}/bukti")
    @Operation(summary = "Unduh bukti transfer (anggota pemilik, atau infaq.read dalam cakupan)")
    public ResponseEntity<byte[]> bukti(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        return berkas(pembayaranService.bukti(jwt, id));
    }

    @GetMapping("/pembayaran/{id}/kwitansi")
    @Operation(summary = "Kwitansi PDF pembayaran terverifikasi (anggota pemilik, atau infaq.read dalam cakupan)")
    public ResponseEntity<byte[]> kwitansi(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        return berkas(pembayaranService.kwitansi(jwt, id));
    }

    private static ResponseEntity<byte[]> berkas(BerkasS3.Unduhan u) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(u.tipe()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline()
                        .filename(u.nama(), StandardCharsets.UTF_8).build().toString())
                .header(HttpHeaders.CACHE_CONTROL, "private, no-store")
                .body(u.isi());
    }

    private static <T> ResponseEntity<BaseResponse<T>> ok(long start, T d) {
        return ResponseEntity.ok(ResponseBuilder.buildResponse(HttpStatus.OK, (System.nanoTime() - start) / 1_000_000, "Success", d));
    }

    private static YearMonth periode(String v) {
        if (v == null || v.isBlank()) {
            return null;
        }
        try {
            return YearMonth.parse(v.trim());
        } catch (DateTimeParseException e) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "PERIODE_TIDAK_VALID", "Format periode harus yyyy-MM, mis. 2027-06.");
        }
    }
}
