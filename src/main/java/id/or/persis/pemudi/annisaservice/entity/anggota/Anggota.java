package id.or.persis.pemudi.annisaservice.entity.anggota;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateDeserializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateSerializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import id.or.persis.pemudi.annisaservice.entity.anggota.enumerations.GolDarah;
import id.or.persis.pemudi.annisaservice.entity.anggota.enumerations.StatusAktif;
import id.or.persis.pemudi.annisaservice.entity.jamiyyah.Cabang;
import id.or.persis.pemudi.annisaservice.entity.jamiyyah.Daerah;
import id.or.persis.pemudi.annisaservice.entity.jamiyyah.Desa;
import id.or.persis.pemudi.annisaservice.entity.jamiyyah.Kabupaten;
import id.or.persis.pemudi.annisaservice.entity.jamiyyah.Kecamatan;
import id.or.persis.pemudi.annisaservice.entity.jamiyyah.Provinsi;
import id.or.persis.pemudi.annisaservice.entity.jamiyyah.Wilayah;
import id.or.persis.pemudi.annisaservice.service.anggota.JenisKeanggotaan;
import id.or.persis.pemudi.annisaservice.service.anggota.StatusMerital;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.AttributeOverrides;
import id.or.persis.pemudi.annisaservice.util.converter.StatusMeritalConverter;
import id.or.persis.pemudi.annisaservice.util.converter.GolDarahConverter;
import id.or.persis.pemudi.annisaservice.util.converter.JenisKeanggotaanConverter;
import id.or.persis.pemudi.annisaservice.util.converter.StatusAktifConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Created by IntelliJ IDEA.
 * Project : Annisa Service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Date: 12/04/21
 * Time: 21.24
 */
@Entity
@Table(name = "t_anggota")
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"pw", "pd", "pc", "desa", "provinsi", "kabupaten", "kecamatan", "jenjangPendidikan"})
@AttributeOverrides({
        @AttributeOverride(name = "id", column = @Column(name = "id_anggota", length = 32)),
        @AttributeOverride(name = "createdAt", column = @Column(name = "created_date")),
        @AttributeOverride(name = "updatedAt", column = @Column(name = "last_updated"))
})
public class Anggota extends Auditable {

    private static final long serialVersionUID = -2155753233215409928L;

    @Column(name = "npa")
    private String npa;

    @Column(name = "nama_lengkap")
    private String nama;

    @Column(name = "tempat_lahir")
    private String tempat;

    @Column(name = "tanggal_lahir")
    @JsonDeserialize(using = LocalDateDeserializer.class)
    @JsonSerialize(using = LocalDateSerializer.class)
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd-MM-yyyy")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate tanggalLahir;

    @Column(name = "status_merital", columnDefinition = "ENUM('SINGLE', 'MENIKAH', 'JANDA')")
    @Convert(converter = StatusMeritalConverter.class)
    private StatusMerital statusMerital;

    @Column(name = "pekerjaan")
    private String pekerjaan;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pw")
    private Wilayah pw;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pd")
    private Daerah pd;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pc")
    private Cabang pc;

    @Column(name = "pj")
    private String pj;

    private String namaPj;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "desa")
    private Desa desa;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "provinsi")
    private Provinsi provinsi;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "kota")
    private Kabupaten kabupaten;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "kecamatan")
    private Kecamatan kecamatan;

    @Column(name = "gol_darah", columnDefinition = "varchar(3)")
    @Convert(converter = GolDarahConverter.class)
    private GolDarah golDarah;

    @Email
    @NotBlank(message = "Email is mandatory")
    @Column(name = "email")
    private String email;

    @Column(name = "no_telpon")
    private String noTelpon;

    @Column(name = "no_telpon2")
    private String noTelpon2 = "+6281";

    @Column(name = "alamat")
    private String alamat;

    @Column(name = "jenis_keanggotaan", columnDefinition = "ENUM('TERSIAR', 'BIASA')")
    @Convert(converter = JenisKeanggotaanConverter.class)
    private JenisKeanggotaan jenisKeanggotaan;

    @Column(name = "status_aktif", columnDefinition = "ENUM('ACTIVE', 'NON-ACTIVE', 'TIDAK HEREGISTRASI', 'MUTASI KE " +
            "PERSISTRI', 'MENINGGAL', 'MENGUNDURKAN DIRI')")
    @Convert(converter = StatusAktifConverter.class)
    private StatusAktif statusAktif;

    /** BELUM_BAYAR / SUDAH_BAYAR; hanya dibaca (kolom NOT NULL dengan default di database). */
    @Column(name = "status_her", insertable = false, updatable = false)
    private String statusHer;

    @Column(name = "nik")
    private String nik;

    @Column(name = "kk")
    private String kk;

    @Column(name = "ktp_image")
    private String ktpImage;

    @Column(name = "foto")
    private String foto;

    @Column(name = "id_otonom")
    private short idOtonom;

    @Column(name = "masa_aktif_kta")
    @JsonDeserialize(using = LocalDateDeserializer.class)
    @JsonSerialize(using = LocalDateSerializer.class)
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd-MM-yyyy")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate masaAktifKta;

    @Column(name = "reg_date")
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    @JsonSerialize(using = LocalDateTimeSerializer.class)
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd-MM-yyyy HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime regDate;

    /** Bulan pertama kewajiban infaq (tanggal 1); lihat {@code AturanInfaq.tanggalMulai}. */
    @Column(name = "tanggal_mulai_infaq")
    private LocalDate tanggalMulaiInfaq;

    @ManyToOne
    @JoinColumn(name = "pendidikan_terakhir", nullable = false)
    private MasterPendidikan jenjangPendidikan;

    private short levelPkp;
    /** Kolom lama (NOT NULL tanpa default); diisi 0 saat anggota baru dibuat. */
    @Column(name = "level_tafiq")
    private int levelTafiq;
}
