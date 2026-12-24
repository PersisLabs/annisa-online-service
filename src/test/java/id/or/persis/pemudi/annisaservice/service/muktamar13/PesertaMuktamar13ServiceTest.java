package id.or.persis.pemudi.annisaservice.service.muktamar13;

import id.or.persis.pemudi.annisaservice.dto.muktamar13.PesertaMuktamar13Dto;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.service.anggota.StorageService;
import id.or.persis.pemudi.annisaservice.service.publik.PenjagaPublik;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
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
 * Date: 24/12/26
 * Time: 10.25
 */
@ExtendWith(MockitoExtension.class)
class PesertaMuktamar13ServiceTest {

    @Mock
    JdbcTemplate jdbc;
    @Mock
    PenjagaPublik penjaga;
    @Mock
    TiketMuktamar13 tiket;
    @Mock
    NotifikasiMuktamar13 notifikasi;
    @Mock
    KuotaMuktamar13Service kuota;
    @Mock
    StorageService storage;

    PesertaMuktamar13Service service;

    @BeforeEach
    void setUp() {
        service = new PesertaMuktamar13Service(jdbc, penjaga, tiket, notifikasi, kuota, storage, Runnable::run, "Ahad", "Soreang");
    }

    static Jwt jwt(String npa, List<String> roles, List<String> permissions) {
        return Jwt.withTokenValue("t").header("alg", "HS256").subject(npa).claim("roles", roles).claim("permissions", permissions).build();
    }

    static Map<String, Object> anggota(String id, String npa, String pc, String namaPc) {
        Map<String, Object> m = new HashMap<>();
        m.put("id_anggota", id);
        m.put("npa", npa);
        m.put("nama_lengkap", "SITI CONTOH " + npa);
        m.put("no_telpon", null);
        m.put("email", null);
        m.put("pw", "PW1");
        m.put("nama_pw", "Jawa Barat");
        m.put("pd", "PD1");
        m.put("nama_pd", "Kab. Bandung");
        m.put("pc", pc);
        m.put("nama_pc", namaPc);
        return m;
    }

    @Test
    void labelDanStatus() {
        assertThat(PesertaMuktamar13Service.labelKomisi("B")).isEqualTo("Komisi B - Program Jihad");
        assertThat(PesertaMuktamar13Service.labelKomisi("Z")).isEqualTo("-");
        assertThat(PesertaMuktamar13Service.labelUtusan("PD", "Jabar", "Kab. Bandung", "Banjaran")).isEqualTo("PD Kab. Bandung");
        assertThat(PesertaMuktamar13Service.labelUtusan("LHK", null, null, null)).isEqualTo("Lembaga Himpunan & Komunitas (LHK)");
        assertThat(PesertaMuktamar13Service.labelUtusan(null, "a", "b", "c")).isNull();
        assertThat(PesertaMuktamar13Service.labelStatus("peninjau")).isEqualTo("Peninjau");
        assertThat(PesertaMuktamar13Service.status("PESERTA")).isEqualTo("peserta");
        assertThatThrownBy(() -> PesertaMuktamar13Service.status("penggembira")).isInstanceOf(BusinessException.class);
    }

    @Test
    void utusanTersediaSesuaiCakupan() {
        var pp = new PesertaMuktamar13Service.Cakupan(null, null, null, false);
        assertThat(PesertaMuktamar13Service.utusanTersedia(pp, "peserta")).containsExactly("PW", "PD", "PC", "LHK");
        assertThat(PesertaMuktamar13Service.utusanTersedia(pp, "peninjau")).containsExactly("PW", "PD", "PC");
        assertThat(PesertaMuktamar13Service.utusanTersedia(new PesertaMuktamar13Service.Cakupan(null, null, null, true), "peserta")).containsExactly("LHK");
        assertThat(PesertaMuktamar13Service.utusanTersedia(new PesertaMuktamar13Service.Cakupan("pd", "PD1", "Kab. Bandung", false), "peserta"))
                .containsExactly("PD", "PC");
        assertThat(PesertaMuktamar13Service.utusanTersedia(null, "peserta")).isEmpty();
    }

    @Test
    void cakupanAdminWilayahDanLhk() {
        Jwt adminPd = jwt("21.0009", List.of("admin_pd"), List.of("muktamar13.create"));
        when(jdbc.queryForList(contains("where a.npa = ?"), eq("21.0009"))).thenReturn(List.of(anggota("A9", "21.0009", "PC1", "Banjaran")));
        var c = service.cakupan(adminPd, "peserta");
        assertThat(c.level()).isEqualTo("pd");
        assertThat(c.kd()).isEqualTo("PD1");

        Jwt lhk = jwt("21.0010", List.of("tasykil_lhk"), List.of("muktamar13.create"));
        assertThat(service.cakupan(lhk, "peserta").lhkSaja()).isTrue();
        assertThat(service.cakupan(lhk, "peninjau")).isNull();
        assertThat(service.cakupan(jwt("21.0011", List.of("anggota"), List.of()), "peserta")).isNull();
    }

    @Test
    void adminTidakMendaftarDiriDanUtusanHarusValid() {
        Jwt adminPc = jwt("21.0009", List.of("admin_pc"), List.of("muktamar13.create"));
        when(jdbc.queryForList(contains("where a.npa = ?"), eq("21.0009"))).thenReturn(List.of(anggota("A9", "21.0009", "PC1", "Banjaran")));
        assertThatThrownBy(() -> service.daftarDiri(adminPc, "peserta", new PesertaMuktamar13Dto.Daftar("PC", "A")))
                .hasMessageContaining("Akun admin tidak mendaftar diri sendiri");

        Jwt anggota = jwt("21.0001", List.of("anggota"), List.of());
        Map<String, Object> a = anggota("A1", "21.0001", "PC1", "Banjaran");
        a.put("pw", null);
        a.put("nama_pw", null);
        when(jdbc.queryForList(contains("where a.npa = ?"), eq("21.0001"))).thenReturn(List.of(a));
        when(kuota.ringkasan(anyString(), anyString(), anyString())).thenReturn(new PesertaMuktamar13Dto.RingkasanKuota(2, 0, 2));
        // Anggota tanpa PW tidak bisa memilih utusan PW; LHK hanya untuk admin.
        assertThatThrownBy(() -> service.daftarDiri(anggota, "peserta", new PesertaMuktamar13Dto.Daftar("PW", "A")))
                .hasMessageContaining("Pilihan utusan tidak valid.");
        assertThatThrownBy(() -> service.daftarDiri(anggota, "peserta", new PesertaMuktamar13Dto.Daftar("LHK", "A")))
                .hasMessageContaining("Pilihan utusan tidak valid.");
        assertThatThrownBy(() -> service.daftarDiri(anggota, "peserta", new PesertaMuktamar13Dto.Daftar("PC", "D")))
                .hasMessageContaining("Komisi yang dipilih tidak valid.");
    }

    @Test
    void kuotaPenuhDitolakDenganPesanLama() {
        Jwt anggota = jwt("21.0001", List.of("anggota"), List.of());
        when(jdbc.queryForList(contains("where a.npa = ?"), eq("21.0001"))).thenReturn(List.of(anggota("A1", "21.0001", "PC1", "Banjaran")));
        when(kuota.ringkasan(anyString(), anyString(), anyString())).thenReturn(new PesertaMuktamar13Dto.RingkasanKuota(2, 2, 0));
        when(jdbc.queryForList(contains("select status from t_muktamar13_peserta"), eq(String.class), eq("A1"))).thenReturn(List.of());
        when(kuota.kunci("peserta", "PC", "PC1")).thenReturn(2);
        when(kuota.terpakai("peserta", "PC", "PC1")).thenReturn(2);
        assertThatThrownBy(() -> service.daftarDiri(anggota, "peserta", new PesertaMuktamar13Dto.Daftar("PC", "A")))
                .hasMessage("Kuota utusan peserta PC Banjaran (2 orang) sudah terpenuhi.");
        when(kuota.kunci("peserta", "PC", "PC1")).thenReturn(0);
        assertThatThrownBy(() -> service.daftarDiri(anggota, "peserta", new PesertaMuktamar13Dto.Daftar("PC", "A")))
                .hasMessage("PC Banjaran tidak memiliki kuota utusan peserta.");
        verify(jdbc, never()).update(startsWith("insert into t_muktamar13_peserta"), (Object[]) org.mockito.ArgumentMatchers.any());
    }

    @Test
    void tambahMassalValidasi() {
        Jwt pp = jwt("21.0002", List.of("admin_pp"), List.of("muktamar13.create"));
        var baris = new PesertaMuktamar13Dto.BarisTambah("A1", "A", "PC");
        assertThatThrownBy(() -> service.tambah(pp, "peserta", new PesertaMuktamar13Dto.Tambah(Collections.nCopies(201, baris))))
                .hasMessageContaining("Maksimal 200 peserta sekali simpan.");
        assertThatThrownBy(() -> service.tambah(pp, "peserta", new PesertaMuktamar13Dto.Tambah(List.of(baris, baris))))
                .hasMessageContaining("lebih dari sekali");
        assertThatThrownBy(() -> service.tambah(pp, "peninjau", new PesertaMuktamar13Dto.Tambah(List.of(new PesertaMuktamar13Dto.BarisTambah("A1", "A", "LHK")))))
                .hasMessageContaining("Ada pilihan utusan yang tidak valid");
        assertThatThrownBy(() -> service.tambah(jwt("21.0011", List.of("anggota"), List.of()), "peserta", new PesertaMuktamar13Dto.Tambah(List.of(baris))))
                .isInstanceOf(BusinessException.class).hasMessageContaining("tidak memiliki akses");
    }

    @Test
    void pergantianHanyaAdminPpDanPenggantiDariWilayahSama() {
        Jwt adminPw = jwt("21.0003", List.of("admin_pw"), List.of("muktamar13.read", "muktamar13.create"));
        assertThatThrownBy(() -> service.cekPengganti(adminPw, 1, "21.0005")).hasMessageContaining("tidak memiliki akses");

        Jwt pp = jwt("21.0002", List.of("tasykil_pp"), List.of("muktamar13.read"));
        Map<String, Object> slot = new HashMap<>(Map.of("id", 1L, "status", "peserta", "utusan", "PC", "kd_pc", "PC1", "nama_pc", "Banjaran",
                "id_anggota", "A1", "komisi", "A"));
        when(jdbc.queryForList(contains("where p.id = ?"), eq(1L))).thenReturn(List.of(slot));
        when(jdbc.queryForList(contains("where a.npa = ?"), eq("21.0005"))).thenReturn(List.of(anggota("A5", "21.0005", "PC2", "Soreang")));
        when(jdbc.queryForList(contains("select status, komisi from t_muktamar13_peserta"), eq("A5"))).thenReturn(List.of());
        assertThatThrownBy(() -> service.cekPengganti(pp, 1, "21.0005"))
                .hasMessage("Slot ini utusan PC Banjaran; pengganti harus anggota dari PC yang sama.");

        when(jdbc.queryForList(contains("where a.npa = ?"), eq("21.0001"))).thenReturn(List.of(anggota("A1", "21.0001", "PC1", "Banjaran")));
        assertThatThrownBy(() -> service.cekPengganti(pp, 1, "21.0001")).hasMessage("Pengganti sama dengan peserta saat ini.");

        when(jdbc.queryForList(contains("where a.npa = ?"), eq("21.0006"))).thenReturn(List.of(anggota("A6", "21.0006", "PC1", "Banjaran")));
        when(jdbc.queryForList(contains("select status, komisi from t_muktamar13_peserta"), eq("A6"))).thenReturn(List.of());
        var p = service.cekPengganti(pp, 1, "21.0006");
        assertThat(p.npa()).isEqualTo("21.0006");
        assertThat(p.pc()).isEqualTo("Banjaran");
    }
}
