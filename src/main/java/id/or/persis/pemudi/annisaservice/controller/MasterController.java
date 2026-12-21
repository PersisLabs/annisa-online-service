package id.or.persis.pemudi.annisaservice.controller;

import id.or.persis.pemudi.annisaservice.dto.master.OpsiDto;
import id.or.persis.pemudi.annisaservice.exception.BaseResponse;
import id.or.persis.pemudi.annisaservice.exception.ResponseBuilder;
import id.or.persis.pemudi.annisaservice.repository.jamiyyah.MasterPendidikanRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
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
 * Time: 06.17
 */
/**
 * Data master umum untuk pilihan di formulir (publik, tanpa login).
 */
@RestController
@RequestMapping("/api/v1/master")
@RequiredArgsConstructor
@Tag(name = "Master", description = "Data master untuk pilihan formulir")
public class MasterController {

    private final MasterPendidikanRepository masterPendidikanRepository;

    @GetMapping("/pendidikan")
    @Operation(summary = "Daftar jenjang pendidikan terakhir")
    public ResponseEntity<BaseResponse<List<OpsiDto>>> pendidikan() {
        long start = System.nanoTime();
        List<OpsiDto> data = masterPendidikanRepository.findAll(Sort.by("id")).stream()
                .map(p -> new OpsiDto(String.valueOf(p.getId()), p.getPendidikan()))
                .toList();
        return ResponseEntity.ok(ResponseBuilder.buildResponse(HttpStatus.OK,
                (System.nanoTime() - start) / 1_000_000, "Success", data));
    }
}
