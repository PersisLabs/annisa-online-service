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

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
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
 * Time: 09.58
 */
@ExtendWith(MockitoExtension.class)
class TasykilLhkMuktamar13ServiceTest {

    @Mock
    JdbcTemplate jdbc;
    @Mock
    PenjagaPublik penjaga;
    @Mock
    TiketMuktamar13 tiket;
    @Mock
    NotifikasiMuktamar13 notifikasi;

    TasykilLhkMuktamar13Service service;

    @BeforeEach
    void setUp() {
        var pendaftaran = new PendaftaranMuktamar13Service(jdbc, penjaga, tiket, notifikasi, "Ahad", "Soreang", 300);
        service = new TasykilLhkMuktamar13Service(jdbc, penjaga, tiket, notifikasi, pendaftaran, "Ahad", "Soreang", 28);
        lenient().when(jdbc.queryForObject(eq("select count(*) from t_muktamar13_tasykil_lhk"), eq(Integer.class))).thenReturn(3);
    }

    static Muktamar13Dto.DaftarTasykil req(String kategori, String npa, String nama, String lhk) {
        return new Muktamar13Dto.DaftarTasykil(kategori, npa, nama, lhk, "Ketua", "0812-0000-2222", "lhk@contoh.test", "cap", "");
    }

    @Test
    void infoMenampilkanSisaKuota() {
        var i = service.info("1.1.1.1");
        assertThat(i.sisa()).isEqualTo(25);
        assertThat(i.lhk()).contains("HIPPI", "Litbang");
    }

    @Test
    void kuotaPenuhDitolak() {
        when(jdbc.queryForObject(eq("select count(*) from t_muktamar13_tasykil_lhk"), eq(Integer.class))).thenReturn(28);
        assertThatThrownBy(() -> service.daftar(req("ALUMNI", null, "NUR CONTOH", "HIPPI"), "1.1.1.1"))
                .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getHttpStatus()).isEqualTo(HttpStatus.CONFLICT))
                .hasMessageContaining("kuota Tasykil LHK (28 orang)");
    }

    @Test
    void lhkHarusDariDaftar() {
        assertThatThrownBy(() -> service.daftar(req("ALUMNI", null, "NUR CONTOH", "LHK Asal"), "1.1.1.1")).hasMessageContaining("Pilihan LHK tidak valid.");
        verify(jdbc, never()).update(startsWith("insert"), any(Object[].class));
    }

    @Test
    void alumniDenganHpSamaDitolak() {
        when(jdbc.queryForObject(contains("kategori = 'ALUMNI' and no_hp = ?"), eq(Integer.class), eq("081200002222"))).thenReturn(1);
        assertThatThrownBy(() -> service.daftar(req("ALUMNI", null, "NUR CONTOH", "SPASI"), "1.1.1.1"))
                .hasMessageContaining("Nomor WhatsApp ini sudah terdaftar sebagai Tasykil LHK.");
    }

    @Test
    void anggotaTersimpanDenganDataAnggota() {
        Map<String, Object> a = new HashMap<>(Map.of("id_anggota", "A1", "npa", "25.0099", "nama_lengkap", "DEWI CONTOH", "nama_pw", "Jawa Barat",
                "nama_pd", "Bandung", "nama_pc", "Soreang"));
        when(jdbc.queryForList(contains("from t_anggota"), eq("25.0099"))).thenReturn(List.of(a));
        when(jdbc.queryForObject(contains("from t_muktamar13_tasykil_lhk where id_anggota = ?"), eq(Integer.class), eq("A1"))).thenReturn(0);
        when(tiket.buatKode("LH", "t_muktamar13_tasykil_lhk")).thenReturn("LHABC234");
        when(jdbc.queryForObject(contains("for update"), eq(Integer.class))).thenReturn(3);

        var h = service.daftar(req("anggota", "25.0099", null, "KOPCA"), "1.1.1.1");

        ArgumentCaptor<Object[]> v = ArgumentCaptor.forClass(Object[].class);
        verify(jdbc).update(startsWith("insert into t_muktamar13_tasykil_lhk"), v.capture());
        assertThat(v.getValue()).containsExactly("LHABC234", "ANGGOTA", "A1", "25.0099", "DEWI CONTOH", "KOPCA", "Ketua", "081200002222",
                "lhk@contoh.test", "Jawa Barat", "Bandung", "Soreang");
        assertThat(h.pesan()).contains("Tasykil LHK KOPCA");
        verify(notifikasi).tasykilLhk(any(), eq("KOPCA"), eq("Ketua"));
    }
}
