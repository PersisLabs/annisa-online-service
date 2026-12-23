package id.or.persis.pemudi.annisaservice.controller;

import id.or.persis.pemudi.annisaservice.dto.publik.CekAnggotaDto;
import id.or.persis.pemudi.annisaservice.dto.publik.CekPramarufDto;
import id.or.persis.pemudi.annisaservice.dto.publik.DariPramarufRequest;
import id.or.persis.pemudi.annisaservice.dto.publik.PendaftaranCalonRequest;
import id.or.persis.pemudi.annisaservice.dto.publik.PendaftaranHasilDto;
import id.or.persis.pemudi.annisaservice.dto.publik.PendaftaranPkpRequest;
import id.or.persis.pemudi.annisaservice.dto.publik.PengajuanPublikRequest;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.exception.BaseResponse;
import id.or.persis.pemudi.annisaservice.exception.ResponseBuilder;
import id.or.persis.pemudi.annisaservice.service.ajuan.PengajuanPublikService;
import id.or.persis.pemudi.annisaservice.service.caang.JenisCalon;
import id.or.persis.pemudi.annisaservice.service.caang.PendaftaranCalonService;
import id.or.persis.pemudi.annisaservice.service.pkp.JenisPkp;
import id.or.persis.pemudi.annisaservice.service.pkp.PendaftaranPkpService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 05.39
 */
@RestController
@RequestMapping("/api/v1/publik")
@RequiredArgsConstructor
@Tag(name = "Formulir publik", description = "Pendaftaran calon anggota, pra ma'ruf, PKP, TAM, registrasi & heregistrasi tanpa login")
public class PendaftaranPublikController {

    private final PendaftaranCalonService service;
    private final PendaftaranPkpService pkpService;
    private final PengajuanPublikService pengajuanService;

    @PostMapping("/caang")
    @Operation(summary = "Daftar sebagai calon anggota (caang)")
    public ResponseEntity<BaseResponse<PendaftaranHasilDto>> caang(@RequestBody PendaftaranCalonRequest req, HttpServletRequest http) {
        long start = System.nanoTime();
        return dibuat(start, "Pendaftaran calon anggota diterima.", service.daftar(JenisCalon.CAANG, req, ip(http)));
    }

    @PostMapping("/pramaruf")
    @Operation(summary = "Daftar sebagai peserta pra ma'ruf")
    public ResponseEntity<BaseResponse<PendaftaranHasilDto>> pramaruf(@RequestBody PendaftaranCalonRequest req, HttpServletRequest http) {
        long start = System.nanoTime();
        return dibuat(start, "Pendaftaran pra ma'ruf diterima.", service.daftar(JenisCalon.MUHADLOROH, req, ip(http)));
    }

    @GetMapping("/pramaruf/cek")
    @Operation(summary = "Cek email peserta pra ma'ruf yang sudah disetujui PP")
    public ResponseEntity<BaseResponse<CekPramarufDto>> cek(@RequestParam String email, HttpServletRequest http) {
        long start = System.nanoTime();
        return ResponseEntity.ok(ResponseBuilder.buildResponse(HttpStatus.OK, lama(start), "Success", service.cekPramaruf(email, ip(http))));
    }

    @PostMapping("/caang/dari-pramaruf")
    @Operation(summary = "Peserta pra ma'ruf (disetujui PP) mendaftar sebagai calon anggota")
    public ResponseEntity<BaseResponse<PendaftaranHasilDto>> dariPramaruf(@RequestBody DariPramarufRequest req, HttpServletRequest http) {
        long start = System.nanoTime();
        return dibuat(start, "Pendaftaran calon anggota diterima.", service.dariPramaruf(req, ip(http)));
    }

    @GetMapping("/anggota/{npa}")
    @Operation(summary = "Cek NPA anggota aktif sebelum mendaftar PKP/TAM (nama, PC, HP tersamar)")
    public ResponseEntity<BaseResponse<CekAnggotaDto>> cekAnggota(@PathVariable String npa, HttpServletRequest http) {
        long start = System.nanoTime();
        return ResponseEntity.ok(ResponseBuilder.buildResponse(HttpStatus.OK, lama(start), "Success", pkpService.cekAnggota(npa, ip(http))));
    }

    @PostMapping("/pkp1")
    @Operation(summary = "Daftar sebagai peserta PKP")
    public ResponseEntity<BaseResponse<PendaftaranHasilDto>> pkp(@RequestBody PendaftaranPkpRequest req, HttpServletRequest http) {
        long start = System.nanoTime();
        return dibuat(start, "Pendaftaran PKP diterima.", pkpService.daftar(JenisPkp.PKP1, req, null, null, ip(http)));
    }

    @PostMapping(value = "/pkp2", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Daftar sebagai peserta TAM (surat rekomendasi & bukti transfer, maks. 5 MB)")
    public ResponseEntity<BaseResponse<PendaftaranHasilDto>> tam(@RequestParam String npa, @RequestParam String lokasi,
                                                                 @RequestParam String tanggal, @RequestParam String tanggalSelesai,
                                                                 @RequestParam(required = false) String captcha,
                                                                 @RequestParam(required = false) String situs,
                                                                 @RequestParam(required = false) MultipartFile rekomendasi,
                                                                 @RequestParam(required = false) MultipartFile buktiTransfer,
                                                                 HttpServletRequest http) {
        long start = System.nanoTime();
        PendaftaranPkpRequest req = new PendaftaranPkpRequest(npa, lokasi, tanggal, tanggalSelesai, captcha, situs);
        return dibuat(start, "Pendaftaran TAM diterima.",
                pkpService.daftar(JenisPkp.PKP2, req, berkas(rekomendasi), berkas(buktiTransfer), ip(http)));
    }

    @PostMapping(value = "/registrasi", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Registrasi (rekap pembayaran) peserta ma'ruf / pra ma'ruf: daftar peserta Excel & bukti transfer")
    public ResponseEntity<BaseResponse<PendaftaranHasilDto>> registrasi(@RequestParam(required = false) String jenis,
                                                                        @RequestParam(required = false) String npa,
                                                                        @RequestParam(required = false) String nama,
                                                                        @RequestParam(required = false) String email,
                                                                        @RequestParam(required = false) String noHp,
                                                                        @RequestParam(required = false) String tanggalMaruf,
                                                                        @RequestParam(required = false) Integer jumlah,
                                                                        @RequestParam(required = false) String captcha,
                                                                        @RequestParam(required = false) String situs,
                                                                        @RequestParam(required = false) List<MultipartFile> excel,
                                                                        @RequestParam(required = false) List<MultipartFile> bukti,
                                                                        HttpServletRequest http) {
        long start = System.nanoTime();
        PengajuanPublikRequest req = new PengajuanPublikRequest(jenis, npa, nama, email, noHp, tanggalMaruf, jumlah, captcha, situs);
        return dibuat(start, "Registrasi diterima.", pengajuanService.registrasi(req, daftar(excel), daftar(bukti), ip(http)));
    }

    @PostMapping(value = "/heregistrasi", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Heregistrasi anggota: bukti transfer (wajib) & daftar anggota Excel (kolektif PC)")
    public ResponseEntity<BaseResponse<PendaftaranHasilDto>> heregistrasi(@RequestParam(required = false) String npa,
                                                                          @RequestParam(required = false) String nama,
                                                                          @RequestParam(required = false) String email,
                                                                          @RequestParam(required = false) String noHp,
                                                                          @RequestParam(required = false) String captcha,
                                                                          @RequestParam(required = false) String situs,
                                                                          @RequestParam(required = false) List<MultipartFile> excel,
                                                                          @RequestParam(required = false) List<MultipartFile> bukti,
                                                                          HttpServletRequest http) {
        long start = System.nanoTime();
        PengajuanPublikRequest req = new PengajuanPublikRequest(null, npa, nama, email, noHp, null, null, captcha, situs);
        return dibuat(start, "Heregistrasi diterima.", pengajuanService.heregistrasi(req, daftar(excel), daftar(bukti), ip(http)));
    }

    private static List<PengajuanPublikService.Berkas> daftar(List<MultipartFile> l) {
        List<PengajuanPublikService.Berkas> out = new ArrayList<>();
        if (l == null) {
            return out;
        }
        for (MultipartFile f : l) {
            if (f == null || f.isEmpty()) {
                continue;
            }
            try {
                out.add(new PengajuanPublikService.Berkas(f.getOriginalFilename(), f.getBytes()));
            } catch (IOException e) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "BERKAS_TIDAK_TERBACA", "Berkas tidak dapat dibaca.");
            }
        }
        return out;
    }

    private static PendaftaranPkpService.Berkas berkas(MultipartFile f) {
        if (f == null || f.isEmpty()) {
            return null;
        }
        try {
            return new PendaftaranPkpService.Berkas(f.getOriginalFilename(), f.getBytes());
        } catch (IOException e) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "BERKAS_TIDAK_TERBACA", "Berkas tidak dapat dibaca.");
        }
    }

    private static ResponseEntity<BaseResponse<PendaftaranHasilDto>> dibuat(long start, String pesan, PendaftaranHasilDto d) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ResponseBuilder.buildResponse(HttpStatus.CREATED, lama(start), pesan, d));
    }

    private static long lama(long start) {
        return (System.nanoTime() - start) / 1_000_000;
    }

    /** IP klien: Cloudflare → nginx (X-Real-IP) → alamat koneksi. */
    static String ip(HttpServletRequest r) {
        for (String h : new String[]{"CF-Connecting-IP", "X-Real-IP"}) {
            String v = r.getHeader(h);
            if (v != null && !v.isBlank() && v.length() <= 45) {
                return v.trim();
            }
        }
        return r.getRemoteAddr();
    }
}
