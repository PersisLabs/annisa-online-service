package id.or.persis.pemudi.annisaservice.service.acara;

import id.or.persis.pemudi.annisaservice.dto.acara.FunwalkDto;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.service.anggota.StorageService;
import id.or.persis.pemudi.annisaservice.service.publik.PenjagaPublik;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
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
 * Time: 07.34
 */
@ExtendWith(MockitoExtension.class)
class FunwalkServiceTest {

    @Mock
    JdbcTemplate jdbc;
    @Mock
    StorageService storage;
    @Mock
    PenjagaPublik penjaga;
    @Mock
    NotifikasiAcara notifikasi;

    final TandaTiket tanda = new TandaTiket("rahasia-uji");
    FunwalkService service;
    static final Jwt ADMIN = Jwt.withTokenValue("t").header("alg", "none").claim("roles", List.of("superadmin")).build();

    @BeforeEach
    void setUp() {
        AcaraProperties props = new AcaraProperties();
        AcaraProperties.Info i = new AcaraProperties.Info();
        i.setNama("Fun Walk GLM");
        i.setJudul("Fun Walk GLM");
        i.setTema("GLM");
        i.setWaktu("Ahad, 11 Oktober 2026");
        props.getAcara().put("funwalk", i);
        service = new FunwalkService(jdbc, storage, penjaga, props, notifikasi, tanda, "6280000000000", "62 811-0000-000");
        lenient().when(jdbc.queryForObject(contains("count(*)"), eq(Integer.class), anyString())).thenReturn(0);
    }

    static FunwalkService.Baris baris(String status, String jk, String ketua, Instant checkin) {
        return new FunwalkService.Baris(new Peserta(7, "FW2K", AcaraService.TERDAFTAR, status, "anggota".equals(status) ? "25.0099" : null,
                "SITI CONTOH", "081200000000", "siti@contoh.test", null, null, checkin, null, null), jk, ketua, ketua == null ? null : "081300000000");
    }

    static FunwalkDto.Daftar anggota(String ketua, String kontak) {
        return new FunwalkDto.Daftar("anggota", "25.0099", null, null, null, null, null, ketua, kontak, "cap", "");
    }

    @Test
    void anggotaWajibKetuaRegu() {
        assertThatThrownBy(() -> service.daftar(anggota("", "12"), "1.1.1.1"))
                .isInstanceOfSatisfying(BusinessException.class, e -> {
                    assertThat(e.getHttpStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(e.getMessage()).contains("Ketua Regu wajib").contains("kontak Ketua Regu tidak valid");
                });
        verify(jdbc, never()).update(startsWith("insert"), any(Object[].class));
    }

    @Test
    @SuppressWarnings("unchecked")
    void daftarAnggotaMemakaiDataNpaDanMengirimNotifikasi() {
        when(jdbc.queryForList(contains("from t_anggota"), eq("25.0099"))).thenReturn(List.of(Map.of("npa", "25.0099", "nama_lengkap", "SITI CONTOH",
                "no_telpon", "081200000000", "email", "siti@contoh.test", "nama_pc", "Contoh")));
        FunwalkService.Baris b = baris("anggota", null, "KETUA CONTOH", null);
        when(jdbc.queryForObject(contains("where registration_id = ?"), any(RowMapper.class), anyString())).thenReturn(b);

        var h = service.daftar(anggota(" KETUA CONTOH ", "0813-0000-0000"), "1.1.1.1");

        ArgumentCaptor<Object[]> nilai = ArgumentCaptor.forClass(Object[].class);
        verify(jdbc).update(startsWith("insert into t_funwalk_registrasi"), nilai.capture());
        Object[] v = nilai.getValue();
        assertThat(v[1]).isEqualTo("anggota");
        assertThat(v[3]).isEqualTo("SITI CONTOH");
        assertThat(v[6]).isEqualTo("Contoh");
        assertThat(v[7]).isEqualTo("KETUA CONTOH");
        assertThat(v[8]).isEqualTo("081300000000");
        assertThat(v[9]).isNull();
        assertThat(h.status()).isEqualTo("terdaftar");
        assertThat(tanda.sah("funwalk", h.registrationId(), h.tandaTiket())).isTrue();
        verify(penjaga).periksaKirim("1.1.1.1", "cap", "");
        verify(notifikasi).eTiketFunwalk(b.p(), "KETUA CONTOH", "081300000000", false, "62 811-0000-000");
        verify(notifikasi).adminFunwalk(b.p(), "6280000000000");
    }

    @Test
    void umumDivalidasiDanKetuaReguDiabaikan() {
        var req = new FunwalkDto.Daftar("umum", null, "", "12", "bukan-email", "X", 0, "KETUA", "0813", "cap", "");
        assertThatThrownBy(() -> service.daftar(req, "1.1.1.1"))
                .hasMessageContaining("Nama lengkap").hasMessageContaining("WhatsApp").hasMessageContaining("Email")
                .hasMessageContaining("jenis kelamin").hasMessageContaining("Usia");
    }

    @Test
    void ikhwanHanyaUntukNonAnggotaLakiLaki() {
        assertThat(baris("umum", "L", null, null).ikhwan()).isTrue();
        assertThat(baris("umum", "P", null, null).ikhwan()).isFalse();
        assertThat(baris("anggota", null, "K", null).ikhwan()).isFalse();
    }

    @Test
    void tiketTanpaTandaTanganTidakDitemukan() {
        assertThatThrownBy(() -> service.tiket("FW2K", "palsu", "1.1.1.1"))
                .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getHttpStatus()).isEqualTo(HttpStatus.NOT_FOUND));
        // tanda tangan seminar tidak berlaku untuk funwalk
        assertThatThrownBy(() -> service.checkin("FW2K", tanda.buat(JenisAcara.SEMINAR, "FW2K"), "1.1.1.1")).isInstanceOf(BusinessException.class);
        verify(jdbc, never()).query(anyString(), any(RowMapper.class), any(Object[].class));
    }

    @Test
    @SuppressWarnings("unchecked")
    void checkinIdempoten() {
        Instant dulu = Instant.parse("2026-10-11T00:30:00Z");
        when(jdbc.query(contains("where registration_id = ?"), any(RowMapper.class), eq("FW2K"))).thenReturn(List.of(baris("umum", "P", null, dulu)));
        var c = service.checkin("fw2k", tanda.buat("funwalk", "FW2K"), "1.1.1.1");
        assertThat(c.sudahSebelumnya()).isTrue();
        assertThat(c.checkedInAt()).contains("11 Oktober 2026").contains("07.30 WIB");
        verify(jdbc, never()).update(startsWith("update"), any(Object[].class));
    }

    @Test
    void pdfEtiketMemuatDoorprizeKetuaReguDanJersey() throws Exception {
        AcaraProperties.Info i = new AcaraProperties.Info();
        i.setJudul("Fun Walk GLM");
        i.setTema("GLM");
        i.setWaktu("Ahad, 11 Oktober 2026");
        byte[] pdf = NotifikasiAcara.eTiketFunwalkPdf(i, baris("anggota", null, "KETUA CONTOH", null).p(), "https://contoh.test/funwalk/checkin/FW2K?t=x",
                "KETUA CONTOH", "081300000000", "62 811-0000-000");
        try (var doc = Loader.loadPDF(pdf)) {
            String teks = new PDFTextStripper().getText(doc);
            assertThat(teks).contains("Nomor Registrasi / Doorprize").contains("FW2K").contains("KETUA CONTOH (081300000000)")
                    .contains("Jersey Pemudi").contains("+628110000000").doesNotContain("Lokasi:");
        }
        assertThat(NotifikasiAcara.tautanJersey("62 811-0000-000")).startsWith("https://wa.me/628110000000?text=Bismillah%2C%20mau");
        assertThat(NotifikasiAcara.tautanJersey("")).isNull();
    }

    @Test
    void hapusMembersihkanBerkasLama() {
        when(jdbc.queryForList(contains("select registration_id"), eq(String.class), eq(7L))).thenReturn(List.of("FW2K"));
        service.hapus(ADMIN, 7);
        verify(jdbc).update("delete from t_funwalk_registrasi where id = ?", 7L);
        verify(storage).deleteFile("funwalk/qrcode/FW2K.png");
        verify(storage).deleteFile("funwalk/eticket/FW2K.pdf");
    }

    @Test
    void adminButuhIzinFunwalk() {
        Jwt pc = Jwt.withTokenValue("t").header("alg", "none").claim("roles", List.of("admin_pc")).claim("permissions", List.of("seminar.read")).build();
        assertThatThrownBy(() -> service.daftarAdmin(pc))
                .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getHttpStatus()).isEqualTo(HttpStatus.FORBIDDEN));
        when(jdbc.update(anyString(), eq(99L))).thenReturn(0);
        assertThatThrownBy(() -> service.checkinAdmin(ADMIN, 99, true))
                .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getHttpStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }
}
