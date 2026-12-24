package id.or.persis.pemudi.annisaservice.service.acara;

import id.or.persis.pemudi.annisaservice.dto.acara.AcaraPublikDto;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.service.anggota.StorageService;
import id.or.persis.pemudi.annisaservice.service.publik.PenjagaPublik;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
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
 * Time: 07.05
 */
@ExtendWith(MockitoExtension.class)
class AcaraServiceTest {

    @Mock
    JdbcTemplate jdbc;
    @Mock
    StorageService storage;
    @Mock
    PenjagaPublik penjaga;
    @Mock
    NotifikasiAcara notifikasi;

    AcaraService service;
    TandaTiket tanda = new TandaTiket("rahasia-uji-yang-cukup-panjang-untuk-hmac");
    static final JenisAcara S = JenisAcara.SEMINAR;
    static final AcaraService.Berkas BUKTI = new AcaraService.Berkas("bukti.jpg", new byte[]{1, 2});

    @BeforeEach
    void setUp() {
        AcaraProperties props = new AcaraProperties();
        AcaraProperties.Info i = new AcaraProperties.Info();
        i.setKuota(2);
        i.setKuotaCadangan(1);
        i.setNama("Seminar Kesehatan");
        i.setJudul("Seminar Kesehatan");
        props.getAcara().put("seminar", i);
        service = new AcaraService(jdbc, storage, penjaga, props, notifikasi, tanda);
    }

    void kuota(int terisi, int cadangan) {
        lenient().when(jdbc.queryForObject(contains("where status_pendaftaran = 'terdaftar'"), eq(Integer.class), eq(48))).thenReturn(terisi);
        lenient().when(jdbc.queryForObject(eq("select count(*) from t_seminar_registrasi where status_pendaftaran = 'cadangan'"), eq(Integer.class)))
                .thenReturn(cadangan);
    }

    void kunciDanNomor() {
        when(jdbc.queryForObject(eq("select get_lock(?, 10)"), eq(Integer.class), eq("kuota_seminar"))).thenReturn(1);
        when(jdbc.queryForObject(contains("where registration_id = ?"), eq(Integer.class), anyString())).thenReturn(0);
    }

    static Peserta peserta(String status, Instant dinaikkan, Instant checkin) {
        return new Peserta(7, "AB2C", status, "umum", null, "Rina Contoh", "081234567890", "rina@example.com", null, 50000, checkin, dinaikkan, "t".repeat(40));
    }

    @SuppressWarnings("unchecked")
    void barisPeserta(Peserta p) {
        lenient().when(jdbc.queryForObject(contains("where id = ?"), any(RowMapper.class), eq(7L))).thenReturn(p);
    }

    static AcaraPublikDto.Daftar umum(String jalur) {
        return new AcaraPublikDto.Daftar(jalur, "umum", null, "Rina Contoh", "0812-3456-7890", "rina@example.com", "P", 25, 50000, "tok", "");
    }

    @Test
    void daftarUtamaMenyimpanBuktiDanMengirimETiket() {
        kuota(0, 0);
        kunciDanNomor();
        when(jdbc.queryForObject(eq("select last_insert_id()"), eq(Long.class))).thenReturn(7L);
        barisPeserta(peserta("terdaftar", null, null));

        var h = service.daftar(S, umum("utama"), BUKTI, "ip");

        assertThat(h.status()).isEqualTo("terdaftar");
        assertThat(h.registrationId()).hasSize(4).matches("[A-HJ-NP-Z2-9]{4}");
        assertThat(tanda.sah(S, h.registrationId(), h.tandaTiket())).isTrue();
        verify(penjaga).periksaKirim("ip", "tok", "");
        verify(storage).simpan(eq("seminar/bukti-transfer/" + h.registrationId() + ".jpg"), any(byte[].class), eq("image/jpeg"));
        verify(jdbc).update(startsWith("insert into t_seminar_registrasi"), any(Object[].class));
        verify(jdbc).queryForObject(eq("select release_lock(?)"), eq(Integer.class), eq("kuota_seminar"));
        verify(notifikasi).eTiket(eq(S), any(Peserta.class));
    }

    @Test
    void anggotaMemakaiDataDariTAnggota() {
        kuota(0, 0);
        kunciDanNomor();
        when(jdbc.queryForList(contains("from t_anggota a"), eq("25.0099")))
                .thenReturn(List.of(Map.of("npa", "25.0099", "nama_lengkap", "Maki Contoh", "no_telpon", "0811", "nama_pc", "Banjaran")));
        when(jdbc.queryForObject(eq("select last_insert_id()"), eq(Long.class))).thenReturn(7L);
        barisPeserta(peserta("terdaftar", null, null));
        var req = new AcaraPublikDto.Daftar("utama", "anggota", "25.0099", "", "", "", null, null, 20000, "tok", "");

        var h = service.daftar(S, req, BUKTI, "ip");

        assertThat(h.nama()).isEqualTo("Maki Contoh");
        verify(jdbc).update(startsWith("insert into t_seminar_registrasi"), any(Object[].class));
    }

    @Test
    void cadanganSaatPenuhTanpaBayar() {
        kuota(2, 0);
        kunciDanNomor();
        when(jdbc.queryForObject(eq("select last_insert_id()"), eq(Long.class))).thenReturn(7L);
        barisPeserta(peserta("cadangan", null, null));
        when(jdbc.queryForObject(contains("status_pendaftaran = 'cadangan' and id <= ?"), eq(Integer.class), eq(7L))).thenReturn(1);

        var h = service.daftar(S, umum("cadangan"), null, "ip");

        assertThat(h.status()).isEqualTo("cadangan");
        assertThat(h.nomorAntrean()).isEqualTo(1);
        assertThat(h.tandaTiket()).isNull();
        verifyNoInteractions(storage);
        verify(notifikasi).cadangan(eq(S), any(Peserta.class), eq(1));
    }

    @Test
    void utamaDitolakSaatPenuhDanCadanganSaatMasihAdaKursi() {
        kuota(2, 1);
        assertThatThrownBy(() -> service.daftar(S, umum("utama"), BUKTI, "ip"))
                .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getHttpStatus()).isEqualTo(HttpStatus.CONFLICT))
                .hasMessageContaining("Pendaftaran ditutup");
        kuota(1, 0);
        assertThatThrownBy(() -> service.daftar(S, umum("cadangan"), null, "ip")).hasMessageContaining("Kursi peserta tersedia kembali");
        verifyNoInteractions(storage, notifikasi);
    }

    @Test
    void kursiTerakhirDiambilOrangLainMenghapusBukti() {
        when(jdbc.queryForObject(contains("where status_pendaftaran = 'terdaftar'"), eq(Integer.class), eq(48))).thenReturn(1, 2, 2);
        lenient().when(jdbc.queryForObject(eq("select count(*) from t_seminar_registrasi where status_pendaftaran = 'cadangan'"), eq(Integer.class))).thenReturn(0);
        kunciDanNomor();

        assertThatThrownBy(() -> service.daftar(S, umum("utama"), BUKTI, "ip")).hasMessageContaining("cadangan");
        verify(storage).deleteFile(startsWith("seminar/bukti-transfer/"));
        verify(jdbc, never()).update(startsWith("insert"), any(Object[].class));
        verifyNoInteractions(notifikasi);
    }

    @Test
    void validasiDikumpulkan() {
        var req = new AcaraPublikDto.Daftar("utama", "umum", null, "", "12", "x", "Z", 0, 500, "t", "");
        var exe = new AcaraService.Berkas("a.exe", new byte[]{1});
        assertThatThrownBy(() -> service.daftar(S, req, exe, "ip"))
                .hasMessageContaining("Infaq minimal")
                .hasMessageContaining("JPG, PNG, WEBP, atau BMP")
                .hasMessageContaining("Nama lengkap wajib")
                .hasMessageContaining("Nomor WhatsApp tidak valid")
                .hasMessageContaining("Email tidak valid")
                .hasMessageContaining("jenis kelamin")
                .hasMessageContaining("Usia");
        verifyNoInteractions(storage);
    }

    @Test
    @SuppressWarnings("unchecked")
    void bayarLewatTenggatDitolak() {
        Peserta p = peserta("menunggu_bayar", Instant.now().minus(49, ChronoUnit.HOURS), null);
        when(jdbc.query(contains("where token_bayar = ?"), any(RowMapper.class), eq("t".repeat(40)))).thenReturn(List.of(p));
        assertThatThrownBy(() -> service.bayar(S, "t".repeat(40), 50000, BUKTI, "c", "", "ip"))
                .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getHttpStatus()).isEqualTo(HttpStatus.GONE))
                .hasMessageContaining("batas waktu pembayaran telah berakhir pada");
        verifyNoInteractions(storage);
    }

    @Test
    @SuppressWarnings("unchecked")
    void bayarSuksesLaluKlikGanda() {
        Peserta p = peserta("menunggu_bayar", Instant.now().minus(1, ChronoUnit.HOURS), null);
        when(jdbc.query(contains("where token_bayar = ?"), any(RowMapper.class), eq("t".repeat(40)))).thenReturn(List.of(p));
        when(jdbc.update(startsWith("update t_seminar_registrasi set status_pendaftaran = 'terdaftar'"), eq(50000), eq("seminar/bukti-transfer/AB2C.jpg"), eq(7L), eq(48)))
                .thenReturn(1, 0);
        barisPeserta(p);

        var h = service.bayar(S, "t".repeat(40), 50000, BUKTI, "c", "", "ip");
        assertThat(h.status()).isEqualTo("terdaftar");
        verify(notifikasi).eTiket(eq(S), any(Peserta.class));

        assertThatThrownBy(() -> service.bayar(S, "t".repeat(40), 50000, BUKTI, "c", "", "ip"))
                .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getHttpStatus()).isEqualTo(HttpStatus.CONFLICT));
        verify(storage, never()).deleteFile(anyString());
    }

    @Test
    @SuppressWarnings("unchecked")
    void checkinButuhTandaSahDanStatusTerdaftar() {
        assertThatThrownBy(() -> service.checkin(S, "AB2C", "palsu", "ip")).hasMessageContaining("tidak ditemukan");

        String t = tanda.buat(S, "AB2C");
        when(jdbc.query(contains("where registration_id = ?"), any(RowMapper.class), eq("AB2C")))
                .thenReturn(List.of(peserta("cadangan", null, null)), List.of(peserta("terdaftar", null, null)));
        assertThatThrownBy(() -> service.checkin(S, "ab2c", t, "ip")).hasMessageContaining("cadangan");

        barisPeserta(peserta("terdaftar", null, Instant.now()));
        var c = service.checkin(S, "ab2c", t, "ip");
        assertThat(c.sudahSebelumnya()).isFalse();
        assertThat(c.checkedInAt()).endsWith("WIB");
        verify(jdbc).update(contains("set checked_in_at = now()"), eq(7L));
    }

    @Test
    void eTiketPdfBerisiNomorDanNama() throws Exception {
        AcaraProperties.Info i = new AcaraProperties.Info();
        i.setJudul("Seminar Kesehatan");
        i.setTema("Tema uji");
        i.setPengisi("Bersama Pemateri");
        i.setWaktu("Ahad");
        i.setTempat("Aula");
        byte[] pdf = ETiketPdf.buat(i, peserta("terdaftar", null, null), "https://contoh.test/seminar/checkin/AB2C?t=x");
        try (var doc = Loader.loadPDF(pdf)) {
            String teks = new PDFTextStripper().getText(doc);
            assertThat(teks).contains("AB2C", "Rina Contoh", "Seminar Kesehatan", "Scan QR Code");
        }
    }

    @Test
    void formatWibDanEmailHtml() {
        assertThat(AcaraService.formatWib(Instant.parse("2026-09-29T07:00:00Z"))).isEqualTo("Selasa, 29 September 2026 pukul 14.00 WIB");
        assertThat(NotifikasiAcara.keHtml("Halo *Rina*,\nlink https://contoh.test/x")).contains("<b>Rina</b>", "<a href=\"https://contoh.test/x\">");
        assertThat(NotifikasiAcara.rupiah(50000)).isEqualTo("Rp 50.000");
    }
}
