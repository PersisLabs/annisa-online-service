package id.or.persis.pemudi.annisaservice.controller;

import id.or.persis.pemudi.annisaservice.dto.master.OtonomDto;
import id.or.persis.pemudi.annisaservice.dto.master.OtonomRequest;
import id.or.persis.pemudi.annisaservice.exception.BaseResponse;
import id.or.persis.pemudi.annisaservice.exception.ResponseBuilder;
import id.or.persis.pemudi.annisaservice.service.master.OtonomService;
import id.or.persis.pemudi.annisaservice.util.Akses;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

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
/** Master organisasi otonom; butuh login, tulis butuh permission {@code otonom.*}. */
@RestController
@RequestMapping("/api/v1/otonom")
@RequiredArgsConstructor
@SecurityRequirement(name = "Bearer Authentication")
@Tag(name = "Otonom", description = "Master organisasi otonom")
public class OtonomController {

    private final OtonomService service;

    @GetMapping
    @Operation(summary = "Daftar otonom")
    public ResponseEntity<BaseResponse<List<OtonomDto>>> list() {
        long start = System.nanoTime();
        return ResponseEntity.ok(resp(HttpStatus.OK, start, "Success", service.list()));
    }

    @PostMapping
    @Operation(summary = "Tambah otonom")
    public ResponseEntity<BaseResponse<OtonomDto>> create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody OtonomRequest req) {
        long start = System.nanoTime();
        Akses.wajib(jwt, "otonom.create");
        return ResponseEntity.status(HttpStatus.CREATED).body(resp(HttpStatus.CREATED, start, "Otonom ditambahkan.", service.create(req)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Ubah otonom")
    public ResponseEntity<BaseResponse<OtonomDto>> update(@PathVariable int id, @AuthenticationPrincipal Jwt jwt,
                                                          @Valid @RequestBody OtonomRequest req) {
        long start = System.nanoTime();
        Akses.wajib(jwt, "otonom.update");
        return ResponseEntity.ok(resp(HttpStatus.OK, start, "Otonom diperbarui.", service.update(id, req)));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Hapus otonom (soft delete)")
    public ResponseEntity<BaseResponse<Void>> delete(@PathVariable int id, @AuthenticationPrincipal Jwt jwt) {
        long start = System.nanoTime();
        Akses.wajib(jwt, "otonom.delete");
        service.delete(id, jwt.getSubject());
        return ResponseEntity.ok(resp(HttpStatus.OK, start, "Otonom dihapus.", null));
    }

    private static <T> BaseResponse<T> resp(HttpStatus status, long start, String msg, T data) {
        return ResponseBuilder.buildResponse(status, (System.nanoTime() - start) / 1_000_000, msg, data);
    }
}
