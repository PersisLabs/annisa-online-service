package id.or.persis.pemudi.annisaservice.util.converter;

import id.or.persis.pemudi.annisaservice.entity.anggota.enumerations.GolDarah;
import id.or.persis.pemudi.annisaservice.entity.anggota.enumerations.Hubungan;
import id.or.persis.pemudi.annisaservice.entity.anggota.enumerations.JenisPendidikan;
import id.or.persis.pemudi.annisaservice.entity.anggota.enumerations.JenisTraining;
import id.or.persis.pemudi.annisaservice.entity.anggota.enumerations.Status;
import id.or.persis.pemudi.annisaservice.entity.anggota.enumerations.StatusAktif;
import id.or.persis.pemudi.annisaservice.service.anggota.JenisKeanggotaan;
import id.or.persis.pemudi.annisaservice.service.anggota.StatusMerital;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 21/12/26
 * Time: 09.06
 */
/** Nilai di sini diambil dari daftar ENUM skema produksi annisaOnline dan migrasi Flyway (tanpa data pribadi). */
class DbEnumConverterTest {

    private final StatusAktifConverter statusAktif = new StatusAktifConverter();
    private final StatusMeritalConverter statusMerital = new StatusMeritalConverter();
    private final JenisKeanggotaanConverter jenisKeanggotaan = new JenisKeanggotaanConverter();
    private final GolDarahConverter golDarah = new GolDarahConverter();
    private final HubunganConverter hubungan = new HubunganConverter();
    private final StatusKeanggotaanKeluargaConverter statusKeluarga = new StatusKeanggotaanKeluargaConverter();
    private final JenisPendidikanConverter jenisPendidikan = new JenisPendidikanConverter();
    private final JenisTrainingConverter jenisTraining = new JenisTrainingConverter();

    @ParameterizedTest
    @CsvSource({
            "ACTIVE, ACTIVE", "NON ACTIVE, NON_ACTIVE", "NON-ACTIVE, NON_ACTIVE", "NON_ACTIVE, NON_ACTIVE",
            "TIDAK HEREGISTRASI, TIDAK_HEREGISTRASI", "MUTASI, MUTASI", "MUTASI KE PERSISTRI, MUTASI_KE_PERSISTRI",
            "MENINGGAL, MENINGGAL", "MENGUNDURKAN DIRI, MENGUNDURKAN_DIRI", "active, ACTIVE"
    })
    void statusAktifDariDatabase(String db, StatusAktif expected) {
        assertThat(statusAktif.convertToEntityAttribute(db)).isEqualTo(expected);
    }

    @Test
    void statusAktifDitulisDenganFormatProduksi() {
        assertThat(statusAktif.convertToDatabaseColumn(StatusAktif.NON_ACTIVE)).isEqualTo("NON ACTIVE");
        assertThat(statusAktif.convertToDatabaseColumn(StatusAktif.TIDAK_HEREGISTRASI)).isEqualTo("TIDAK HEREGISTRASI");
        assertThat(statusAktif.convertToDatabaseColumn(null)).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "  ", "-"})
    void nilaiKosongDibacaNull(String db) {
        assertThat(statusAktif.convertToEntityAttribute(db)).isNull();
        assertThat(statusMerital.convertToEntityAttribute(db)).isNull();
        assertThat(golDarah.convertToEntityAttribute(db)).isEqualTo("-".equals(db) ? GolDarah.TIDAK_TAHU : null);
    }

    @Test
    void golDarahTidakTahuDisimpanStrip() {
        assertThat(golDarah.convertToDatabaseColumn(GolDarah.TIDAK_TAHU)).isEqualTo("-");
        assertThat(golDarah.convertToDatabaseColumn(GolDarah.AB)).isEqualTo("AB");
        assertThat(golDarah.convertToEntityAttribute(" - ")).isEqualTo(GolDarah.TIDAK_TAHU);
    }

    @Test
    void nilaiTakDikenalDibacaNullTanpaError() {
        assertThat(statusAktif.convertToEntityAttribute("ENTAH")).isNull();
        assertThat(statusAktif.convertToEntityAttribute(null)).isNull();
    }

    @Test
    void statusMeritalDanJenisKeanggotaan() {
        assertThat(statusMerital.convertToEntityAttribute("DUDA")).isEqualTo(StatusMerital.DUDA);
        assertThat(statusMerital.convertToEntityAttribute("Menikah")).isEqualTo(StatusMerital.MENIKAH);
        assertThat(statusMerital.convertToDatabaseColumn(StatusMerital.SINGLE)).isEqualTo("SINGLE");
        assertThat(jenisKeanggotaan.convertToEntityAttribute("KEHORMATAN")).isEqualTo(JenisKeanggotaan.KEHORMATAN);
        assertThat(jenisKeanggotaan.convertToDatabaseColumn(JenisKeanggotaan.TERSIAR)).isEqualTo("TERSIAR");
    }

    @ParameterizedTest
    @CsvSource({"A, A", "AB, AB", "'AB ', AB", "AB+, AB", "B+, B", "'O ', O", "o, O"})
    void golDarahVarchar(String db, GolDarah expected) {
        assertThat(golDarah.convertToEntityAttribute(db)).isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource({"Ayah, AYAH", "Ibu, IBU", "Istri, ISTRI", "Suami, SUAMI", "Anak, ANAK", "AYAH, AYAH"})
    void hubunganDariDatabase(String db, Hubungan expected) {
        assertThat(hubungan.convertToEntityAttribute(db)).isEqualTo(expected);
    }

    @Test
    void formatTulisHurufJudul() {
        assertThat(hubungan.convertToDatabaseColumn(Hubungan.ISTRI)).isEqualTo("Istri");
        assertThat(jenisPendidikan.convertToDatabaseColumn(JenisPendidikan.NON_FORMAL)).isEqualTo("Non Formal");
        assertThat(jenisTraining.convertToDatabaseColumn(JenisTraining.TRAINING_LUAR_PEMUDA)).isEqualTo("Training Luar Pemuda");
        assertThat(statusKeluarga.convertToDatabaseColumn(Status.NON_ANGGOTA)).isEqualTo("Bukan Anggota");
    }

    @Test
    void enumKeluargaPendidikanTraining() {
        assertThat(statusKeluarga.convertToEntityAttribute("Bukan Anggota")).isEqualTo(Status.NON_ANGGOTA);
        assertThat(statusKeluarga.convertToEntityAttribute("NON ANGGOTA")).isEqualTo(Status.NON_ANGGOTA);
        assertThat(statusKeluarga.convertToEntityAttribute("Anggota")).isEqualTo(Status.ANGGOTA);
        assertThat(jenisPendidikan.convertToEntityAttribute("Non Formal")).isEqualTo(JenisPendidikan.NON_FORMAL);
        assertThat(jenisPendidikan.convertToEntityAttribute("FORMAL")).isEqualTo(JenisPendidikan.FORMAL);
        assertThat(jenisTraining.convertToEntityAttribute("Training Pemuda")).isEqualTo(JenisTraining.TRAINING_PEMUDA);
        assertThat(JenisTraining.fromJson("TRAINING LUAR PEMUDA")).isEqualTo(JenisTraining.TRAINING_LUAR_PEMUDA);
    }
}
