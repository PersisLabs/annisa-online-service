package id.or.persis.pemudi.annisaservice.controller;

import id.or.persis.pemudi.annisaservice.dto.publik.CekPramarufDto;
import id.or.persis.pemudi.annisaservice.dto.publik.DariPramarufRequest;
import id.or.persis.pemudi.annisaservice.dto.publik.PendaftaranCalonRequest;
import id.or.persis.pemudi.annisaservice.dto.publik.PendaftaranHasilDto;
import id.or.persis.pemudi.annisaservice.exception.BaseResponse;
import id.or.persis.pemudi.annisaservice.exception.ResponseBuilder;
import id.or.persis.pemudi.annisaservice.service.caang.JenisCalon;
import id.or.persis.pemudi.annisaservice.service.caang.PendaftaranCalonService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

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
@Tag(name = "Formulir publik", description = "Pendaftaran calon anggota & pra ma'ruf tanpa login")
public class PendaftaranPublikController {

    private final PendaftaranCalonService service;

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
