package id.or.persis.pemudi.annisaservice.dto.anggota;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateDeserializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateSerializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import id.or.persis.pemudi.annisaservice.dto.jamiyyah.DesaDto;
import id.or.persis.pemudi.annisaservice.dto.jamiyyah.KabupatenDto;
import id.or.persis.pemudi.annisaservice.dto.jamiyyah.KecamatanDto;
import id.or.persis.pemudi.annisaservice.dto.jamiyyah.MasterPendidikanDto;
import id.or.persis.pemudi.annisaservice.dto.jamiyyah.ProvinsiDto;
import id.or.persis.pemudi.annisaservice.dto.jamiyyah.WilayahDto;
import id.or.persis.pemudi.annisaservice.request.CabangRequest;
import id.or.persis.pemudi.annisaservice.request.DaerahRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Created by IntelliJ IDEA.
 * Project : Annisa Service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Date: 13/04/21
 * Time: 04.02
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@SuperBuilder
public class AnggotaRequestDto {
    @NotEmpty(message = "NPA wajib diisi")
    /** Format 00.0000 diperiksa saat tambah saja (data lama bisa berbeda). */
    private String npa;
    @Size(max = 50, message = "Nama maksimal 50 karakter")
    private String nama;
    @Size(max = 50, message = "Tempat lahir maksimal 50 karakter")
    private String tempat;
    @JsonDeserialize(using = LocalDateDeserializer.class)
    @JsonSerialize(using = LocalDateSerializer.class)
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd-MM-yyyy")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate tanggalLahir;
    /** SINGLE, MENIKAH, JANDA (DUDA dibaca JANDA). */
    private String statusMerital;
    @Size(max = 25, message = "Pekerjaan maksimal 25 karakter")
    private String pekerjaan;
    @Valid
    private WilayahDto pw;
    @Valid
    private DaerahRequest pd;
    @Valid
    private CabangRequest pc;
    @Size(max = 10, message = "Kode PJ maksimal 10 karakter")
    private String pj;
    @Size(max = 100, message = "Nama PJ maksimal 100 karakter")
    private String namaPj;
    private DesaDto desa;
    @Valid
    private ProvinsiDto provinsi;
    @Valid
    private KabupatenDto kabupaten;
    @Valid
    private KecamatanDto kecamatan;
    /** A, B, AB, O. */
    private String golDarah;
    @Email(message = "Format email tidak valid")
    @NotBlank(message = "Email wajib diisi")
    @Size(max = 50, message = "Email maksimal 50 karakter")
    private String email;
    @Size(max = 15, message = "Nomor telepon maksimal 15 karakter")
    private String noTelpon;
    @Size(max = 15, message = "Nomor telepon kedua maksimal 15 karakter")
    private String noTelpon2;
    @Size(max = 100, message = "Alamat maksimal 100 karakter")
    private String alamat;
    @Pattern(regexp = "^$|^\\d{16}$", message = "NIK harus 16 digit angka")
    private String nik;
    @Pattern(regexp = "^$|^\\d{16}$", message = "Nomor KK harus 16 digit angka")
    private String kk;
    /** BIASA, TERSIAR, KEHORMATAN. */
    private String jenisKeanggotaan;
    /** Nama enum StatusAktif (mis. ACTIVE, NON_ACTIVE, MUTASI_KE_PERSISTRI) atau label lama. */
    private String statusAktif;
    /** Diabaikan; foto diubah lewat endpoint foto. */
    private String foto;
    private Integer idOtonom;
    @Valid
    private MasterPendidikanDto jenjangPendidikan;
    @JsonDeserialize(using = LocalDateDeserializer.class)
    @JsonSerialize(using = LocalDateSerializer.class)
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd-MM-yyyy")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate masaAktifKta;
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    @JsonSerialize(using = LocalDateTimeSerializer.class)
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd-MM-yyyy HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime regDate;
    @Min(value = 0, message = "Level PKP minimal 0")
    @Max(value = 5, message = "Level PKP maksimal 5")
    private Short levelPkp;
    /** Tidak dipakai lagi; dipertahankan agar klien lama tidak gagal. */
    private String levelTafiq;
}
