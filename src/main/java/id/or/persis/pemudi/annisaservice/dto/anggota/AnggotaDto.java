package id.or.persis.pemudi.annisaservice.dto.anggota;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateSerializer;
import id.or.persis.pemudi.annisaservice.dto.jamiyyah.DesaDto;
import id.or.persis.pemudi.annisaservice.dto.jamiyyah.KabupatenDto;
import id.or.persis.pemudi.annisaservice.dto.jamiyyah.KecamatanDto;
import id.or.persis.pemudi.annisaservice.dto.jamiyyah.MasterPendidikanDto;
import id.or.persis.pemudi.annisaservice.dto.jamiyyah.PcDto;
import id.or.persis.pemudi.annisaservice.dto.jamiyyah.PdDto;
import id.or.persis.pemudi.annisaservice.dto.jamiyyah.ProvinsiDto;
import id.or.persis.pemudi.annisaservice.dto.jamiyyah.PwDto;
import id.or.persis.pemudi.annisaservice.entity.anggota.enumerations.GolDarah;
import id.or.persis.pemudi.annisaservice.entity.anggota.enumerations.StatusAktif;
import id.or.persis.pemudi.annisaservice.service.anggota.JenisKeanggotaan;
import id.or.persis.pemudi.annisaservice.service.anggota.StatusMerital;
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
 * Time: 04.01
 */
@Data
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
public class AnggotaDto {
    /** id_anggota; dipakai untuk ubah, pulihkan dan hapus permanen. */
    private String id;
    private String npa;

    private String nama;

    private String tempat;

    @JsonDeserialize(using = LocalDateDeserializer.class)
    @JsonSerialize(using = LocalDateSerializer.class)
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd-MM-yyyy")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate tanggalLahir;

    private StatusMerital statusMerital;

    private String pekerjaan;

    private PwDto pw;

    private PdDto pd;

    private PcDto pc;

    private String pj;

    private String namaPj;

    private ProvinsiDto provinsi;

    private KabupatenDto kabupaten;

    private KecamatanDto kecamatan;

    private DesaDto desa;

    private GolDarah golDarah;

    private String email;

    private String noTelpon;

    private String noTelpon2;

    private String alamat;

    private JenisKeanggotaan jenisKeanggotaan;

    private StatusAktif statusAktif;

    private String nik;

    private String kk;

    private String ktpImage;

    private String foto;

    private short idOtonom;

    private MasterPendidikanDto jenjangPendidikan;

    private short levelPkp;
    /** BELUM_BAYAR / SUDAH_BAYAR. */
    private String statusHer;
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd-MM-yyyy")
    private LocalDate masaAktifKta;
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd-MM-yyyy HH:mm:ss")
    private LocalDateTime regDate;
    /** Terisi hanya untuk data di tempat sampah. */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd-MM-yyyy HH:mm:ss")
    private LocalDateTime deletedAt;
}