package id.or.persis.pemudi.annisaservice.service.acara;

import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.service.anggota.StorageService;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.time.Instant;
import java.util.List;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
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
 * Time: 07.15
 */
@ExtendWith(MockitoExtension.class)
class AcaraAdminServiceTest {

    @Mock
    JdbcTemplate jdbc;
    @Mock
    StorageService storage;
    @Mock
    AcaraService acara;
    @Mock
    NotifikasiAcara notifikasi;
    @Mock
    EsyahadahAcaraPdf pdf;

    AcaraAdminService service;
    static final JenisAcara S = JenisAcara.SEMINAR;
    static final Jwt ADMIN = jwt(List.of("superadmin"), List.of());

    static Jwt jwt(List<String> roles, List<String> perms) {
        return Jwt.withTokenValue("t").header("alg", "none").claim("roles", roles).claim("permissions", perms).build();
    }

    @BeforeEach
    void setUp() {
        AcaraProperties props = new AcaraProperties();
        AcaraProperties.Info i = new AcaraProperties.Info();
        i.setTemplatSyahadah("https://contoh.test/templat.png");
        props.getAcara().put("seminar", i);
        service = new AcaraAdminService(jdbc, storage, acara, props, notifikasi, pdf, Runnable::run);
    }

    static Peserta peserta(String status, Instant checkin, String email) {
        return new Peserta(5, "QW7E", status, "umum", null, "SITI CONTOH", "0812", email, null, null, checkin, Instant.now(), "tok");
    }

    @SuppressWarnings("unchecked")
    void lewatKunci() {
        when(acara.terkunci(eq(S), any())).thenAnswer(inv -> ((Supplier<Object>) inv.getArgument(1)).get());
    }

    @SuppressWarnings("unchecked")
    void baris(Peserta p) {
        when(jdbc.query(contains("where id = ?"), eq(AcaraService.PETA), eq(5L))).thenReturn(List.of(p));
    }

    @Test
    void kunciBuktiHanyaDiFolderAcara() {
        assertThat(AcaraAdminService.kunciBukti(S, "seminar/bukti-transfer/AB2C.jpg")).isEqualTo("seminar/bukti-transfer/AB2C.jpg");
        assertThat(AcaraAdminService.kunciBukti(S, "https://ember.s3.ap-southeast-1.amazonaws.com/seminar/bukti-transfer/AB%202C.png?X-Amz=1"))
                .isEqualTo("seminar/bukti-transfer/AB 2C.png");
        assertThat(AcaraAdminService.kunciBukti(S, "talkshow/bukti-transfer/x.jpg")).isNull();
        assertThat(AcaraAdminService.kunciBukti(S, "seminar/../images/anggota/x.jpg")).isNull();
        assertThat(AcaraAdminService.kunciBukti(S, null)).isNull();
    }

    @Test
    void naikkanCadanganMengirimLinkBayar() {
        lewatKunci();
        baris(peserta("cadangan", null, "s@contoh.test"));
        when(acara.peserta(eq(S), eq("id = ?"), eq(5L))).thenReturn(peserta("cadangan", null, "s@contoh.test"), peserta("menunggu_bayar", null, "s@contoh.test"));
        when(acara.kuota(S)).thenReturn(new AcaraService.Kuota(10, 9, 5, 1));
        when(acara.batasBayar(eq(S), any())).thenReturn(Instant.parse("2026-12-26T00:00:00Z"));
        when(notifikasi.urlBayar(eq(S), anyString())).thenAnswer(inv -> "https://web.test/seminar/bayar/" + inv.getArgument(1));

        var n = service.naikkan(ADMIN, S, 5);

        assertThat(n.linkBayar()).matches("https://web.test/seminar/bayar/[A-Za-z0-9]{40}");
        assertThat(n.batasBayar()).isEqualTo("Sabtu, 26 Desember 2026 pukul 07.00 WIB");
        verify(jdbc).update(contains("set status_pendaftaran = 'menunggu_bayar'"), anyString(), eq(5L));
        verify(notifikasi).dinaikkan(eq(S), any(Peserta.class), eq(n.linkBayar()), eq(n.batasBayar()));
    }

    @Test
    void naikkanDitolakBilaBukanCadanganAtauKursiPenuh() {
        lewatKunci();
        baris(peserta("cadangan", null, null));
        when(acara.peserta(eq(S), eq("id = ?"), eq(5L))).thenReturn(peserta("menunggu_bayar", null, null), peserta("cadangan", null, null));
        assertThatThrownBy(() -> service.naikkan(ADMIN, S, 5)).hasMessageContaining("bukan cadangan");
        when(acara.kuota(S)).thenReturn(new AcaraService.Kuota(10, 10, 5, 1));
        assertThatThrownBy(() -> service.naikkan(ADMIN, S, 5)).hasMessageContaining("Kursi utama masih penuh (10 peserta)");
        verify(jdbc, never()).update(contains("menunggu_bayar"), any(Object[].class));
    }

    @Test
    void tanpaIzinDitolak() {
        Jwt biasa = jwt(List.of("admin_pc"), List.of("seminar.read"));
        assertThatThrownBy(() -> service.hapus(biasa, S, 5))
                .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getHttpStatus()).isEqualTo(HttpStatus.FORBIDDEN));
        assertThatThrownBy(() -> service.naikkan(biasa, S, 5)).isInstanceOf(BusinessException.class);
    }

    @Test
    void hapusMenghapusBuktiDiFolderAcara() {
        when(jdbc.queryForList(contains("select bukti_transfer_url"), eq(String.class), eq(5L))).thenReturn(List.of("seminar/bukti-transfer/QW7E.jpg"));
        service.hapus(ADMIN, S, 5);
        verify(jdbc).update("delete from t_seminar_registrasi where id = ?", 5L);
        verify(storage).deleteFile("seminar/bukti-transfer/QW7E.jpg");
    }

    @Test
    void lepasKedaluwarsaHanyaYangBerhasilDitandai() {
        when(acara.jam(S)).thenReturn(48);
        when(jdbc.queryForList(contains("dinaikkan_at < now() - interval ? hour"), eq(Long.class), eq(48))).thenReturn(List.of(5L, 6L));
        when(jdbc.update(contains("set status_pendaftaran = 'kedaluwarsa'"), eq(5L))).thenReturn(1);
        when(jdbc.update(contains("set status_pendaftaran = 'kedaluwarsa'"), eq(6L))).thenReturn(0);
        when(acara.peserta(eq(S), eq("id = ?"), eq(5L))).thenReturn(peserta("kedaluwarsa", null, "s@contoh.test"));

        assertThat(service.lepasKedaluwarsa(S)).isEqualTo(1);
        verify(notifikasi).kedaluwarsa(eq(S), any(Peserta.class), any());
    }

    @Test
    void esyahadahHanyaUntukYangCheckinDanBerEmail() {
        baris(peserta("terdaftar", null, "s@contoh.test"));
        assertThatThrownBy(() -> service.kirimEsyahadah(ADMIN, S, 5)).hasMessageContaining("sudah check-in");
        assertThatThrownBy(() -> service.esyahadah(ADMIN, JenisAcara.TALKSHOW, 5)).hasMessageContaining("tidak memiliki e-syahadah");
    }

    @Test
    void kirimEsyahadahMenandaiTerkirim() {
        baris(peserta("terdaftar", Instant.now(), "s@contoh.test"));
        when(pdf.buat(anyString(), eq("Siti Contoh"))).thenReturn(new byte[]{1});
        when(notifikasi.esyahadah(eq(S), any(Peserta.class), eq("Siti Contoh"), any(byte[].class))).thenReturn(true);
        assertThat(service.kirimEsyahadah(ADMIN, S, 5)).contains("SITI CONTOH", "s@contoh.test");
        verify(jdbc).update(startsWith("update t_seminar_registrasi set esyahadah_sent_at = now()"), eq(5L));
    }

    @Test
    void rapikanNamaDanPdfEsyahadah() throws Exception {
        assertThat(EsyahadahAcaraPdf.rapikanNama("  SITI   NUR'AINI  ")).isEqualTo("Siti Nur'aini");
        assertThat(EsyahadahAcaraPdf.rapikanNama("siti aminah")).isEqualTo("Siti Aminah");
        assertThat(EsyahadahAcaraPdf.rapikanNama("Siti McLaren")).isEqualTo("Siti McLaren");

        BufferedImage img = new BufferedImage(450, 318, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        ImageIO.write(img, "png", png);
        EsyahadahAcaraPdf gen = new EsyahadahAcaraPdf() {
            @Override
            byte[] templat(String url) {
                try {
                    return perkecil(png.toByteArray());
                } catch (Exception e) {
                    throw new IllegalStateException(e);
                }
            }
        };
        byte[] hasil = gen.buat("https://contoh.test/t.png", "siti contoh");
        try (var doc = Loader.loadPDF(hasil)) {
            assertThat(doc.getPage(0).getMediaBox().getWidth()).isGreaterThan(doc.getPage(0).getMediaBox().getHeight());
            assertThat(new PDFTextStripper().getText(doc)).contains("Siti Contoh");
        }
    }
}
