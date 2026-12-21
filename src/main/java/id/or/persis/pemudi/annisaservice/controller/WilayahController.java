package id.or.persis.pemudi.annisaservice.controller;

import id.or.persis.pemudi.annisaservice.dto.master.OpsiDto;
import id.or.persis.pemudi.annisaservice.exception.BaseResponse;
import id.or.persis.pemudi.annisaservice.exception.ResponseBuilder;
import id.or.persis.pemudi.annisaservice.service.master.WilayahAdministratifService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.function.Supplier;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 22/12/26
 * Time: 06.00
 */
/** Dropdown wilayah administratif (publik, dipakai juga formulir pendaftaran). */
@RestController
@RequestMapping("/api/v1/wilayah")
@RequiredArgsConstructor
@Tag(name = "Wilayah", description = "Provinsi, kabupaten/kota, kecamatan, dan desa")
public class WilayahController {

    private final WilayahAdministratifService service;

    @GetMapping("/provinsi")
    @Operation(summary = "Daftar provinsi")
    public ResponseEntity<BaseResponse<List<OpsiDto>>> provinsi() {
        return ok(service::provinsi);
    }

    @GetMapping("/kabupaten")
    @Operation(summary = "Daftar kabupaten/kota dalam satu provinsi")
    public ResponseEntity<BaseResponse<List<OpsiDto>>> kabupaten(@RequestParam(required = false) String provinsiId) {
        return ok(() -> service.kabupaten(provinsiId));
    }

    @GetMapping("/kecamatan")
    @Operation(summary = "Daftar kecamatan dalam satu kabupaten/kota")
    public ResponseEntity<BaseResponse<List<OpsiDto>>> kecamatan(@RequestParam(required = false) String kabupatenId) {
        return ok(() -> service.kecamatan(kabupatenId));
    }

    @GetMapping("/desa")
    @Operation(summary = "Daftar desa/kelurahan dalam satu kecamatan")
    public ResponseEntity<BaseResponse<List<OpsiDto>>> desa(@RequestParam(required = false) String kecamatanId) {
        return ok(() -> service.desa(kecamatanId));
    }

    private static ResponseEntity<BaseResponse<List<OpsiDto>>> ok(Supplier<List<OpsiDto>> s) {
        long start = System.nanoTime();
        List<OpsiDto> data = s.get();
        return ResponseEntity.ok(ResponseBuilder.buildResponse(HttpStatus.OK, (System.nanoTime() - start) / 1_000_000, "Success", data));
    }
}
