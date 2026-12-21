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
import id.or.persis.pemudi.annisaservice.util.validation.ValidateString;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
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

    @NotEmpty(message = "npa is Mandatory")
    private String npa;

    private String nama;

    private String tempat;

    @JsonDeserialize(using = LocalDateDeserializer.class)
    @JsonSerialize(using = LocalDateSerializer.class)
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd-MM-yyyy")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate tanggalLahir;

    @ValidateString(acceptedValues = {"SINGLE", "Single", "MENIKAH", "Menikah", "JANDA", "Janda", "DUDA", "Duda"})
    private String statusMerital;

    private String pekerjaan;

    @Valid
    private WilayahDto pw;

    @Valid
    private DaerahRequest pd;

    @Valid
    private CabangRequest pc;

    private String pj;

    private String namaPj;

    private DesaDto desa;

    @Valid
    private ProvinsiDto provinsi;

    @Valid
    private KabupatenDto kabupaten;

    @Valid
    private KecamatanDto kecamatan;

    private String golDarah;

    @Email
    @NotBlank(message = "Email is mandatory")
    private String email;

    private String noTelpon;

    private String alamat;

    @ValidateString(
            acceptedValues = {
                    "BIASA",
                    "Biasa",
                    "TERSIAR",
                    "Tersiar",
                    "Kehormatan"
            },
            message = "Jenis Keanggotaan must be one of {acceptedValues}"
    )
    private String jenisKeanggotaan;

    @ValidateString(
            acceptedValues = {
                    "ACTIVE",
                    "Aktif",
                    "MENINGGAL",
                    "Meninggal",
                    "NON_ACTIVE",
                    "Non Aktif",
                    "TIDAK_HEREGISTRASI",
                    "Belum Heregistrasi",
                    "Anggota Baru"
            },
            message = "Status Aktif must be one of {acceptedValues}"
    )
    private String statusAktif;

    private String foto;

    private int idOtonom;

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

    private String levelTafiq;

}
