package id.or.persis.pemudi.annisaservice.service.anggota.riwayat;

import id.or.persis.pemudi.annisaservice.dto.auth.CakupanWilayah;
import id.or.persis.pemudi.annisaservice.entity.anggota.Anggota;
import id.or.persis.pemudi.annisaservice.entity.jamiyyah.Cabang;
import id.or.persis.pemudi.annisaservice.entity.jamiyyah.Daerah;
import id.or.persis.pemudi.annisaservice.entity.jamiyyah.Wilayah;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.repository.anggota.AnggotaRepository;
import id.or.persis.pemudi.annisaservice.service.anggota.CakupanAnggota;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;

import java.sql.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 22/12/26
 * Time: 06.44
 */
@ExtendWith(MockitoExtension.class)
class RiwayatServiceTest {

    @Mock
    JdbcTemplate jdbc;
    @Mock
    AnggotaRepository repo;
    @Mock
    CakupanAnggota cakupan;
    @InjectMocks
    RiwayatService service;

    private static Jwt jwt(String npa, List<String> roles, List<String> permissions) {
        return Jwt.withTokenValue("t").header("alg", "HS256").subject(npa)
                .claim("roles", roles).claim("permissions", permissions).build();
    }

    private static Anggota anggota(String npa, String pc) {
        Anggota a = new Anggota();
        a.setId("ID-" + npa);
        a.setNpa(npa);
        a.setPw(Wilayah.builder().kdPw("PW001").build());
        a.setPd(Daerah.builder().kdPd("PD001").kdPw("PW001").build());
        a.setPc(Cabang.builder().kdPc(pc).kdPd("PD001").build());
        return a;
    }

    private static final CakupanWilayah PC002 = CakupanWilayah.builder().tingkat("PC").pw("PW001").pd("PD001").pc("PC002").build();

    // ------------------------------------------------------------- validasi

    @Test
    void wajibDanPilihanDikumpulkanDalamSatuPesan() {
        Map<String, Object> b = Map.of("hubungan", "sepupu");
        assertThatThrownBy(() -> RiwayatService.bersihkan(JenisRiwayat.KELUARGA, b))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("nama wajib diisi")
                .hasMessageContaining("hubungan harus salah satu dari AYAH, IBU, SUAMI, ISTRI, ANAK")
                .hasMessageContaining("status keanggotaan wajib diisi");
    }

    @Test
    void pilihanDipetakanKeNilaiDatabase() {
        Map<Kolom, Object> v = RiwayatService.bersihkan(JenisRiwayat.KELUARGA, Map.of(
                "namaKeluarga", " Siti Contoh ", "hubungan", "ayah", "statusAnggota", "non anggota", "jumlahAnak", "2"));
        Map<String, Object> per = new HashMap<>();
        v.forEach((k, x) -> per.put(k.json(), x));
        assertThat(per).containsEntry("namaKeluarga", "Siti Contoh").containsEntry("hubungan", "AYAH")
                .containsEntry("statusAnggota", "Bukan Anggota").containsEntry("jumlahAnak", 2)
                .containsEntry("alamat", null);
    }

    @Test
    void tahunSelesaiKosongDisimpanNolDanDibacaNull() {
        Map<Kolom, Object> v = RiwayatService.bersihkan(JenisRiwayat.PEKERJAAN,
                Map.of("pekerjaan", "Guru", "tahunMulai", 2015));
        Kolom selesai = JenisRiwayat.PEKERJAAN.kolom.stream().filter(k -> k.json().equals("tahunSelesai")).findFirst().orElseThrow();
        assertThat(v.get(selesai)).isEqualTo(0);
        assertThat(RiwayatService.keJson(selesai, 0)).isNull();
    }

    @Test
    void periodeTerbalikDitolak() {
        assertThatThrownBy(() -> RiwayatService.bersihkan(JenisRiwayat.PEKERJAAN,
                Map.of("pekerjaan", "Guru", "tahunMulai", 2020, "tahunSelesai", 2018)))
                .hasMessageContaining("periode berakhir sebelum dimulai");
        assertThatThrownBy(() -> RiwayatService.bersihkan(JenisRiwayat.TAFIQ, Map.of("jenjang", "PKP",
                "tanggalMasuk", "2024-05-10", "tanggalSelesai", "2024-05-01", "lokasi", "Bandung")))
                .hasMessageContaining("periode berakhir sebelum dimulai");
    }

    @Test
    void teksTerlaluPanjangDanTanggalSalahDitolak() {
        assertThatThrownBy(() -> RiwayatService.bersihkan(JenisRiwayat.KETERAMPILAN, Map.of("keterampilan", "x".repeat(101))))
                .hasMessageContaining("keterampilan maksimal 100 karakter");
        assertThatThrownBy(() -> RiwayatService.bersihkan(JenisRiwayat.TRAINING, Map.of("namaTraining", "Dasar",
                "jenis", "TRAINING_PEMUDA", "tanggalMulai", "10-05-2024")))
                .hasMessageContaining("tanggal mulai harus tanggal yyyy-MM-dd");
    }

    @Test
    void nilaiDatabaseDiubahKeJson() {
        Kolom status = JenisRiwayat.KELUARGA.kolom.get(2);
        assertThat(RiwayatService.keJson(status, "Bukan Anggota")).isEqualTo("NON_ANGGOTA");
        Kolom jenis = JenisRiwayat.PENDIDIKAN.kolom.get(1);
        assertThat(RiwayatService.keJson(jenis, "NON FORMAL")).isEqualTo("NON_FORMAL");
        Kolom masuk = JenisRiwayat.TAFIQ.kolom.get(1);
        assertThat(RiwayatService.keJson(masuk, Date.valueOf("2024-05-01"))).isEqualTo("2024-05-01");
    }

    @Test
    void jenisTidakDikenal404() {
        assertThat(JenisRiwayat.dari("Pendidikan")).isEqualTo(JenisRiwayat.PENDIDIKAN);
        assertThatThrownBy(() -> JenisRiwayat.dari("mutasi"))
                .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getHttpStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    // ------------------------------------------------------------- akses

    @Test
    void pemilikBolehMembacaTanpaPermission() {
        when(repo.findByNpaAndDeletedAtIsNull("21.0101")).thenReturn(Optional.of(anggota("21.0101", "PC002")));
        assertThat(service.daftar(jwt("21.0101", List.of("anggota"), List.of()), "21.0101", JenisRiwayat.KELUARGA)).isEmpty();
        verify(cakupan, never()).dari(any());
    }

    @Test
    void anggotaLainTanpaPermissionDitolak() {
        when(repo.findByNpaAndDeletedAtIsNull("21.0101")).thenReturn(Optional.of(anggota("21.0101", "PC002")));
        assertThatThrownBy(() -> service.daftar(jwt("21.0102", List.of("anggota"), List.of()), "21.0101", JenisRiwayat.KELUARGA))
                .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getHttpStatus()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    void pengurusDiLuarCakupanDitolak() {
        when(repo.findByNpaAndDeletedAtIsNull("21.0101")).thenReturn(Optional.of(anggota("21.0101", "PC009")));
        when(cakupan.dari(any())).thenReturn(PC002);
        Jwt admin = jwt("21.0002", List.of("admin_pc"), List.of("anggota.read_pc", "anggota.update_pc"));
        assertThatThrownBy(() -> service.daftar(admin, "21.0101", JenisRiwayat.PENDIDIKAN))
                .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getHttpStatus()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    void pemilikTidakBolehMengubahPengaderanSendiri() {
        when(repo.findByNpaAndDeletedAtIsNull("21.0101")).thenReturn(Optional.of(anggota("21.0101", "PC002")));
        Jwt diri = jwt("21.0101", List.of("anggota"), List.of());
        assertThatThrownBy(() -> service.hapus(diri, "21.0101", JenisRiwayat.TAFIQ, 5))
                .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getHttpStatus()).isEqualTo(HttpStatus.FORBIDDEN));
        verify(jdbc, never()).update(anyString(), any(Object[].class));
    }

    @Test
    void hapusPengaderanOlehPengurusMenyinkronkanLevel() {
        when(repo.findByNpaAndDeletedAtIsNull("21.0101")).thenReturn(Optional.of(anggota("21.0101", "PC002")));
        when(cakupan.dari(any())).thenReturn(PC002);
        lenient().when(jdbc.update(anyString(), any(Object[].class))).thenReturn(1);
        Jwt admin = jwt("21.0002", List.of("admin_pc"), List.of("anggota.update_pc"));
        service.hapus(admin, "21.0101", JenisRiwayat.TAFIQ, 5);
        verify(jdbc).update(eq("update t_anggota_tafiq set deleted_at = ? where id_tafiq = ? and id_anggota = ? and deleted_at is null"),
                any(Object[].class));
        verify(jdbc).update(org.mockito.ArgumentMatchers.startsWith("update t_anggota set level_tafiq = coalesce("), any(Object[].class));
    }

    @Test
    void hapusDataYangTidakAda404() {
        when(repo.findByNpaAndDeletedAtIsNull("21.0101")).thenReturn(Optional.of(anggota("21.0101", "PC002")));
        when(jdbc.update(anyString(), any(Object[].class))).thenReturn(0);
        assertThatThrownBy(() -> service.hapus(jwt("21.0101", List.of("anggota"), List.of()), "21.0101", JenisRiwayat.KELUARGA, 99))
                .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getHttpStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void sampahDanPulihkanMilikSendiriDanTerhapusSaja() {
        when(repo.findByNpaAndDeletedAtIsNull("21.0101")).thenReturn(Optional.of(anggota("21.0101", "PC002")));
        Jwt diri = jwt("21.0101", List.of("anggota"), List.of());

        assertThat(service.sampah(diri, "21.0101", JenisRiwayat.KELUARGA)).isEmpty();
        verify(jdbc).query(org.mockito.ArgumentMatchers.contains("deleted_at is not null order by t.deleted_at desc"),
                any(org.springframework.jdbc.core.RowMapper.class), eq("ID-21.0101"));

        when(jdbc.update(org.mockito.ArgumentMatchers.contains("set deleted_at = null, deleted = 0"), any(), any(), eq(9L), eq("ID-21.0101")))
                .thenReturn(0);
        assertThatThrownBy(() -> service.pulihkan(diri, "21.0101", JenisRiwayat.KELUARGA, 9L))
                .hasMessageContaining("terhapus tidak ditemukan");
    }

    @Test
    void sampahOrangLainTanpaIzinUbahDitolak() {
        when(repo.findByNpaAndDeletedAtIsNull("21.0101")).thenReturn(Optional.of(anggota("21.0101", "PC002")));
        Jwt lain = jwt("21.0102", List.of("anggota"), List.of("anggota.read_pc"));
        assertThatThrownBy(() -> service.sampah(lain, "21.0101", JenisRiwayat.PENDIDIKAN))
                .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getHttpStatus()).isEqualTo(HttpStatus.FORBIDDEN));
        assertThatThrownBy(() -> service.pulihkan(lain, "21.0101", JenisRiwayat.PENDIDIKAN, 1L))
                .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getHttpStatus()).isEqualTo(HttpStatus.FORBIDDEN));
    }
}
