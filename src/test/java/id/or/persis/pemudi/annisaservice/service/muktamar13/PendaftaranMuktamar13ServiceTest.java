package id.or.persis.pemudi.annisaservice.service.muktamar13;

import id.or.persis.pemudi.annisaservice.dto.muktamar13.Muktamar13Dto;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.service.publik.PenjagaPublik;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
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
 * Date: 24/12/26
 * Time: 07.50
 */
@ExtendWith(MockitoExtension.class)
class PendaftaranMuktamar13ServiceTest {

    @Mock
    JdbcTemplate jdbc;
    @Mock
    PenjagaPublik penjaga;
    @Mock
    TiketMuktamar13 tiket;
    @Mock
    NotifikasiMuktamar13 notifikasi;

    PendaftaranMuktamar13Service service;

    @BeforeEach
    void setUp() {
        service = new PendaftaranMuktamar13Service(jdbc, penjaga, tiket, notifikasi, "Ahad", "Soreang", 300);
        lenient().when(jdbc.queryForObject(eq("select count(*) from t_muktamar13_penggembira"), eq(Integer.class))).thenReturn(10);
    }

    static Muktamar13Dto.DaftarPenggembira simpatisan(String pw, String pd, String pc) {
        return new Muktamar13Dto.DaftarPenggembira("simpatisan", null, "SITI CONTOH", "+62 812-0000-0000", "siti@contoh.test", pw, pd, pc, "cap", "");
    }

    @Test
    void normalisasiDanSamarkan() {
        assertThat(PendaftaranMuktamar13Service.normalisasiHp("+62 812-3456-7890")).isEqualTo("081234567890");
        assertThat(PendaftaranMuktamar13Service.normalisasiHp("0812 3456")).isEqualTo("08123456");
        assertThat(PendaftaranMuktamar13Service.samarkanHp("081234567890")).isEqualTo("0812*****890");
        assertThat(PendaftaranMuktamar13Service.samarkanEmail("siti@contoh.test")).isEqualTo("si***@contoh.test");
        assertThat(PendaftaranMuktamar13Service.samarkanEmail("abcdefgh@x.id")).isEqualTo("ab******@x.id");
    }

    @Test
    void simpatisanWajibPdBilaPwPunyaPd() {
        when(jdbc.queryForList(contains("from t_pw"), eq(String.class), eq("PW1"))).thenReturn(List.of("Jawa Barat"));
        when(jdbc.queryForObject(contains("from t_pd where kd_pw = ?"), eq(Integer.class), eq("PW1"))).thenReturn(3);
        assertThatThrownBy(() -> service.daftarPenggembira(simpatisan("PW1", "", ""), "1.1.1.1")).hasMessageContaining("Silakan pilih PD.");
        verify(jdbc, never()).update(startsWith("insert"), any(Object[].class));
    }

    @Test
    void simpatisanPdHarusDiPwYangDipilih() {
        when(jdbc.queryForList(contains("from t_pw"), eq(String.class), eq("PW1"))).thenReturn(List.of("Jawa Barat"));
        when(jdbc.queryForList(contains("from t_pd where kd_pd = ? and kd_pw = ?"), eq(String.class), eq("PD9"), eq("PW1"))).thenReturn(List.of());
        assertThatThrownBy(() -> service.daftarPenggembira(simpatisan("PW1", "PD9", ""), "1.1.1.1")).hasMessageContaining("Silakan pilih PD.");
    }

    @Test
    void simpatisanTersimpanDenganHpTernormalisasi() {
        when(jdbc.queryForList(contains("from t_pw"), eq(String.class), eq("PW1"))).thenReturn(List.of("Jawa Barat"));
        when(jdbc.queryForList(contains("from t_pd where kd_pd"), eq(String.class), eq("PD1"), eq("PW1"))).thenReturn(List.of("Bandung"));
        when(jdbc.queryForList(contains("from t_pc where kd_pc"), eq(String.class), eq("PC1"), eq("PD1"))).thenReturn(List.of("Soreang"));
        when(jdbc.queryForObject(contains("kategori = 'SIMPATISAN' and no_hp = ?"), eq(Integer.class), eq("081200000000"))).thenReturn(0);
        when(tiket.buatKode("PG", "t_muktamar13_penggembira")).thenReturn("PGABC234");
        when(jdbc.queryForObject(contains("for update"), eq(Integer.class))).thenReturn(10);

        var h = service.daftarPenggembira(simpatisan("PW1", "PD1", "PC1"), "1.1.1.1");

        ArgumentCaptor<Object[]> v = ArgumentCaptor.forClass(Object[].class);
        verify(jdbc).update(startsWith("insert into t_muktamar13_penggembira"), v.capture());
        assertThat(v.getValue()).containsExactly("PGABC234", "SIMPATISAN", null, null, "SITI CONTOH", "081200000000", "siti@contoh.test",
                "PW1", "Jawa Barat", "PD1", "Bandung", "PC1", "Soreang");
        assertThat(h.kode()).isEqualTo("PGABC234");
        verify(penjaga).periksaKirim("1.1.1.1", "cap", "");
        verify(notifikasi).penggembira(any());
    }

    @Test
    void kuotaPenuhDitolak() {
        when(jdbc.queryForObject(eq("select count(*) from t_muktamar13_penggembira"), eq(Integer.class))).thenReturn(300);
        assertThatThrownBy(() -> service.daftarPenggembira(simpatisan("PW1", "", ""), "1.1.1.1"))
                .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getHttpStatus()).isEqualTo(HttpStatus.CONFLICT))
                .hasMessageContaining("kuota penggembira (300 orang)");
    }

    @Test
    void anggotaYangSudahTerdaftarDitolak() {
        when(jdbc.queryForList(contains("from t_anggota"), eq("25.0099"))).thenReturn(List.of(Map.of("id_anggota", "A1", "npa", "25.0099", "nama_lengkap", "X")));
        when(jdbc.queryForObject(contains("where id_anggota = ?"), eq(Integer.class), eq("A1"))).thenReturn(1);
        var req = new Muktamar13Dto.DaftarPenggembira("ANGGOTA", "25.0099", null, null, null, null, null, null, "cap", "");
        assertThatThrownBy(() -> service.daftarPenggembira(req, "1.1.1.1")).hasMessage("NPA ini sudah terdaftar sebagai penggembira.");
    }

    @Test
    void undanganOtonomWajibNpaNiatDanHpUnik() {
        var tanpaNpa = new Muktamar13Dto.DaftarUndangan("OTONOM", "", "TAMU", "PP Persis", "081200000000", "t@contoh.test", "cap", "");
        assertThatThrownBy(() -> service.daftarUndangan(tanpaNpa, "1.1.1.1")).hasMessageContaining("NPA/NIAT");
        when(jdbc.queryForObject(contains("from t_muktamar13_undangan where no_hp = ?"), eq(Integer.class), eq("081200000000"))).thenReturn(1);
        var umum = new Muktamar13Dto.DaftarUndangan("UMUM", "", "TAMU", "Instansi", "6281200000000", "t@contoh.test", "cap", "");
        assertThatThrownBy(() -> service.daftarUndangan(umum, "1.1.1.1")).hasMessageContaining("sudah terdaftar sebagai tamu undangan");
    }

    @Test
    @SuppressWarnings("unchecked")
    void tiketKodeTakDikenalTidakMenyentuhDb() {
        assertThatThrownBy(() -> service.tiket("ZZ123456", "1.1.1.1"))
                .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getHttpStatus()).isEqualTo(HttpStatus.NOT_FOUND));
        assertThatThrownBy(() -> service.tiket("'; drop", "1.1.1.1")).isInstanceOf(BusinessException.class);
        verify(jdbc, never()).query(anyString(), any(RowMapper.class), any(Object[].class));
    }
}
