package id.or.persis.pemudi.annisaservice.dto.performa;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Map;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 23/12/26
 * Time: 03.45
 */

/** Isian survei Index Performa Jam'iyyah. */
public record PerformaRequest(
        @Schema(description = "Kode unit: kd_pw/kd_pd/kd_pc dari master, atau kode PJ (diketik)", example = "PC002")
        @NotBlank @Size(max = 10) String kode,
        @Schema(description = "Nama PJ (khusus tingkat PJ)") @Size(max = 50) String namaPj,
        @Schema(description = "Kode PC induk (khusus tingkat PJ)") @Size(max = 10) String pc,
        @NotBlank @Size(max = 191) String ketua,
        @Size(max = 191) String noHp,
        @Size(max = 2000) String alamat,
        @Size(max = 2) String provinsi,
        @Size(max = 4) String kota,
        @Size(max = 7) String kecamatan,
        @Size(max = 10) String desa,
        @Schema(description = "yyyy-MM atau yyyy-MM-dd; dibulatkan ke awal bulan", example = "2025-01")
        @NotBlank String periodeMulai,
        @Schema(description = "yyyy-MM atau yyyy-MM-dd; dibulatkan ke akhir bulan", example = "2028-12")
        @NotBlank String periodeAkhir,
        @Schema(description = "Jawaban per kode soal (q1a..q7f), berupa label pilihan atau isian teks")
        @NotNull Map<String, String> jawaban) {
}
