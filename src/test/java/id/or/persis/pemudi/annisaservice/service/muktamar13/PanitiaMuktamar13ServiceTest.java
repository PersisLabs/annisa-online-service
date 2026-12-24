package id.or.persis.pemudi.annisaservice.service.muktamar13;

import id.or.persis.pemudi.annisaservice.dto.muktamar13.Muktamar13Dto;
import id.or.persis.pemudi.annisaservice.service.anggota.StorageService;
import id.or.persis.pemudi.annisaservice.service.publik.PenjagaPublik;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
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
class PanitiaMuktamar13ServiceTest {

    @Mock
    JdbcTemplate jdbc;
    @Mock
    PenjagaPublik penjaga;
    @Mock
    TiketMuktamar13 tiket;
    @Mock
    NotifikasiMuktamar13 notifikasi;
    @Mock
    StorageService storage;

    PanitiaMuktamar13Service service;

    static final Jwt ADMIN = Jwt.withTokenValue("t").header("alg", "HS256").subject("uji")
            .claim("roles", List.of("superadmin")).claim("permissions", List.of()).build();

    @BeforeEach
    void setUp() {
        var pendaftaran = new PendaftaranMuktamar13Service(jdbc, penjaga, tiket, notifikasi, "Ahad", "Soreang", 300);
        service = new PanitiaMuktamar13Service(jdbc, penjaga, tiket, notifikasi, pendaftaran, storage, "Ahad", "Soreang");
    }

    static byte[] png(int w, int h) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB), "png", out);
        return out.toByteArray();
    }

    static Muktamar13Dto.DaftarPanitia nonPemudi(String bagian) {
        return new Muktamar13Dto.DaftarPanitia("NON_PEMUDI", bagian, null, "RINA CONTOH", "NIAT-01", "+62 812-0000-1111", "rina@contoh.test", "cap", "");
    }

    @Test
    void labelBagianDanKategori() {
        assertThat(PanitiaMuktamar13Service.labelBagian("PERSIS_LAB")).isEqualTo("PERSIS Labs");
        assertThat(PanitiaMuktamar13Service.labelBagian("HUMAS")).isEqualTo("Hubungan Masyarakat");
        assertThat(PanitiaMuktamar13Service.labelBagian("ASAL")).isEqualTo("-");
        assertThat(PanitiaMuktamar13Service.labelKategori("ANGGOTA")).isEqualTo("Pemudi");
        assertThat(PanitiaMuktamar13Service.labelKategori("NON_PEMUDI")).isEqualTo("Non-Pemudi");
        assertThat(service.info("1.1.1.1").bagian()).hasSize(18).first().extracting(Muktamar13Dto.Opsi::value).isEqualTo("PENASEHAT");
    }

    @Test
    void bagianLamaTidakBisaDipilih() {
        assertThatThrownBy(() -> service.daftar(nonPemudi("HUMAS"), null, "1.1.1.1")).hasMessageContaining("Bagian kepanitiaan tidak valid.");
        verifyNoInteractions(storage);
    }

    @Test
    void nonPemudiWajibFoto() {
        when(tiket.buatKode("PT", "t_muktamar13_panitia")).thenReturn("PTABC234");
        assertThatThrownBy(() -> service.daftar(nonPemudi("ACARA"), null, "1.1.1.1")).hasMessageContaining("Silakan unggah foto.");
        verifyNoInteractions(storage);
        verify(jdbc, never()).update(startsWith("insert"), any(Object[].class));
    }

    @Test
    void nonPemudiTersimpanDenganFotoTernormalisasi() throws IOException {
        when(tiket.buatKode("PT", "t_muktamar13_panitia")).thenReturn("PTABC234");
        when(jdbc.queryForObject(contains("kategori = 'NON_PEMUDI' and no_hp = ?"), eq(Integer.class), eq("081200001111"))).thenReturn(0);

        var h = service.daftar(nonPemudi("PERSIS_LAB"), png(600, 600), "1.1.1.1");

        ArgumentCaptor<String> kunci = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<byte[]> isi = ArgumentCaptor.forClass(byte[].class);
        verify(storage).simpan(kunci.capture(), isi.capture(), eq("image/jpeg"));
        assertThat(kunci.getValue()).startsWith("images/muktamar13/panitia/").endsWith(".jpg");
        BufferedImage foto = ImageIO.read(new java.io.ByteArrayInputStream(isi.getValue()));
        assertThat(foto.getHeight() * 3).isEqualTo(foto.getWidth() * 4);
        ArgumentCaptor<Object[]> v = ArgumentCaptor.forClass(Object[].class);
        verify(jdbc).update(startsWith("insert into t_muktamar13_panitia"), v.capture());
        assertThat(v.getValue()).containsExactly("PTABC234", "NON_PEMUDI", "NIAT-01", "RINA CONTOH", "081200001111", "rina@contoh.test",
                kunci.getValue(), "PERSIS_LAB");
        assertThat(h.kode()).isEqualTo("PTABC234");
        verify(notifikasi).panitia(any(), eq("PERSIS Labs"), eq("NPA/NIAT"));
    }

    @Test
    void pemudiYangSudahTerdaftarDitolak() {
        when(tiket.buatKode("PT", "t_muktamar13_panitia")).thenReturn("PTABC234");
        when(jdbc.queryForList(contains("from t_anggota"), eq("25.0099"))).thenReturn(List.of(Map.of("id_anggota", "A1", "npa", "25.0099", "nama_lengkap", "X")));
        when(jdbc.queryForObject(contains("from t_muktamar13_panitia where id_anggota = ?"), eq(Integer.class), eq("A1"))).thenReturn(1);
        var req = new Muktamar13Dto.DaftarPanitia(null, "acara", "25.0099", null, null, null, null, "cap", "");
        assertThatThrownBy(() -> service.daftar(req, null, "1.1.1.1")).hasMessageContaining("NPA ini sudah terdaftar sebagai panitia.");
    }

    @Test
    void hapusIkutMenghapusFotoNonPemudi() {
        when(jdbc.queryForList(contains("select foto from t_muktamar13_panitia"), eq(String.class), eq(7L))).thenReturn(List.of("images/muktamar13/panitia/x.jpg"));
        when(jdbc.update(contains("delete from t_muktamar13_panitia"), eq(7L))).thenReturn(1);
        service.hapus(ADMIN, 7L);
        verify(storage).deleteFile("images/muktamar13/panitia/x.jpg");
    }

    @Test
    void hapusIdTakAda404() {
        when(jdbc.queryForList(contains("select foto from t_muktamar13_panitia"), eq(String.class), eq(9L))).thenReturn(List.of());
        assertThatThrownBy(() -> service.hapus(ADMIN, 9L)).hasMessageContaining("Data tidak ditemukan.");
        verifyNoInteractions(storage);
    }
}
