package id.or.persis.pemudi.annisaservice.service.infaq;

import id.or.persis.pemudi.annisaservice.dto.infaq.PembayaranInfaqDto;
import id.or.persis.pemudi.annisaservice.entity.anggota.enumerations.StatusAktif;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.request.infaq.CatatPembayaranRequest;
import id.or.persis.pemudi.annisaservice.service.anggota.CakupanAnggota;
import id.or.persis.pemudi.annisaservice.service.anggota.StorageService;
import id.or.persis.pemudi.annisaservice.service.berkas.BerkasS3;
import id.or.persis.pemudi.annisaservice.service.infaq.InfaqService.DataAnggota;
import id.or.persis.pemudi.annisaservice.service.infaq.KalkulatorInfaq.Terikat;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.PreparedStatementCreator;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.oauth2.jwt.Jwt;

import java.sql.Date;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.doAnswer;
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
 * Date: 26/12/26
 * Time: 12.12
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PembayaranInfaqServiceTest {

    @Mock
    JdbcTemplate jdbc;
    @Mock
    InfaqService infaq;
    @Mock
    CakupanAnggota cakupan;
    @Mock
    AuditInfaq audit;
    @Mock
    StorageService storage;
    @Mock
    NotifikasiInfaq notifikasi;
    @InjectMocks
    PembayaranInfaqService service;

    private static final DataAnggota FULANAH = new DataAnggota("a1", "27.0001", "Fulanah Contoh", "default.png",
            StatusAktif.ACTIVE, LocalDate.of(2027, 1, 1), "PW001", "PD001", "PC002", null, null, null);
    private static final YearMonth AWAL = YearMonth.of(2027, 1);

    private static Jwt bendahara() {
        return Jwt.withTokenValue("t").header("alg", "HS256").subject("21.0002")
                .claim("roles", List.of("bendahara_pc"))
                .claim("permissions", List.of("infaq.read", "infaq.create", "infaq.cancel")).build();
    }

    private static PembayaranInfaqDto dto(String status) {
        return new PembayaranInfaqDto(7, "INF-202612-000007", "27.0001", "Fulanah Contoh", LocalDate.now(AturanInfaq.WIB),
                40_000, 2, List.of("2027-01", "2027-02"), "TUNAI", null, status, "BENDAHARA", "Andir",
                "21.0002", null, null, null, null, null, null, false);
    }

    private static CatatPembayaranRequest req(int bulan, Long diharapkan) {
        return new CatatPembayaranRequest("27.0001", bulan, LocalDate.now(AturanInfaq.WIB), "tunai", " ", diharapkan);
    }

    /** Banyak bulan wajib dari Januari 2027 sampai batas bayar di muka. */
    private static int bulanTersedia() {
        YearMonth batas = AturanInfaq.bulanIni().plusMonths(12);
        return batas.isBefore(AWAL) ? 0 : (int) (AWAL.until(batas, java.time.temporal.ChronoUnit.MONTHS) + 1);
    }

    @BeforeEach
    @SuppressWarnings("unchecked")
    void siapkan() {
        when(infaq.cariAnggota("27.0001")).thenReturn(FULANAH);
        when(infaq.jedaDto("a1")).thenReturn(List.of());
        when(infaq.tarifKalkulator()).thenReturn(List.of(new KalkulatorInfaq.Tarif(AWAL, 20_000)));
        when(infaq.alokasi("a1")).thenReturn(Map.of(AWAL, new Terikat(1, "INF-1", "TERVERIFIKASI")));
        doAnswer(i -> {
            ((GeneratedKeyHolder) i.getArgument(1)).getKeyList().add(Map.of("GENERATED_KEY", 7L));
            return 1;
        }).when(jdbc).update(any(PreparedStatementCreator.class), any(GeneratedKeyHolder.class));
        when(jdbc.query(eq(InfaqService.SELECT_PEMBAYARAN + " and p.id = ?"), any(RowMapper.class), eq(7L)))
                .thenReturn(List.of(dto("MENUNGGU")));
    }

    @Test
    @SuppressWarnings("unchecked")
    void catatMengisiBulanTertuaYangBelumTerbayar() {
        if (bulanTersedia() < 3) {
            return;
        }
        PembayaranInfaqDto d = service.catat(bendahara(), req(2, 40_000L), "10.0.0.1");

        assertThat(d.status()).isEqualTo("MENUNGGU");
        verify(jdbc).update("update t_infaq_pembayaran set no_transaksi = ? where id = ?",
                PembayaranInfaqService.noTransaksi(LocalDate.now(AturanInfaq.WIB), 7), 7L);
        ArgumentCaptor<List<Object[]>> alokasi = ArgumentCaptor.forClass(List.class);
        verify(jdbc).batchUpdate(startsWith("insert into t_infaq_alokasi"), alokasi.capture());
        assertThat(alokasi.getValue()).extracting(o -> o[2])
                .containsExactly(Date.valueOf(LocalDate.of(2027, 2, 1)), Date.valueOf(LocalDate.of(2027, 3, 1)));
        verify(audit).catat(eq("PEMBAYARAN"), eq(7L), eq("CATAT"), isNull(), any(), eq("21.0002"), eq("10.0.0.1"));
    }

    @Test
    void nominalBerbedaDariPratinjauDitolak() {
        if (bulanTersedia() < 3) {
            return;
        }
        assertThatThrownBy(() -> service.catat(bendahara(), req(2, 20_000L), null))
                .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getHttpStatus()).isEqualTo(HttpStatus.CONFLICT));
        verify(jdbc, never()).batchUpdate(anyString(), anyList());
    }

    @Test
    void melebihiBatasDiMukaDitolak() {
        assertThatThrownBy(() -> service.catat(bendahara(), req(24, null), null))
                .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getHttpStatus()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void metodeDanTanggalDivalidasi() {
        CatatPembayaranRequest metode = new CatatPembayaranRequest("27.0001", 1, LocalDate.now(AturanInfaq.WIB), "QRIS", null, null);
        CatatPembayaranRequest besok = new CatatPembayaranRequest("27.0001", 1, LocalDate.now(AturanInfaq.WIB).plusDays(1), "TUNAI", null, null);
        for (CatatPembayaranRequest r : List.of(metode, besok)) {
            assertThatThrownBy(() -> service.catat(bendahara(), r, null))
                    .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getHttpStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
        }
    }

    @Test
    void tanpaIzinCatatDitolak() {
        Jwt anggota = Jwt.withTokenValue("t").header("alg", "HS256").subject("27.0001")
                .claim("roles", List.of("anggota")).claim("permissions", List.of()).build();
        assertThatThrownBy(() -> service.catat(anggota, req(1, null), null))
                .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getHttpStatus()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    void batalMenonaktifkanAlokasiDanMencatatAudit() {
        service.batal(bendahara(), 7, "  Salah input nominal  ", "10.0.0.1");
        verify(jdbc).update(startsWith("update t_infaq_pembayaran set status = 'DIBATALKAN'"), eq("21.0002"),
                eq("Salah input nominal"), eq(7L));
        verify(jdbc).update("update t_infaq_alokasi set aktif = 0 where id_pembayaran = ?", 7L);
        verify(audit).catat(eq("PEMBAYARAN"), eq(7L), eq("BATAL"), any(), any(), eq("21.0002"), eq("10.0.0.1"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void pembayaranYangSudahDibatalkanTidakBisaDibatalkanLagi() {
        when(jdbc.query(eq(InfaqService.SELECT_PEMBAYARAN + " and p.id = ?"), any(RowMapper.class), eq(7L)))
                .thenReturn(List.of(dto("DIBATALKAN")));
        assertThatThrownBy(() -> service.batal(bendahara(), 7, "Salah input", null))
                .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getHttpStatus()).isEqualTo(HttpStatus.CONFLICT));
    }

    private static Jwt verifikator() {
        return Jwt.withTokenValue("t").header("alg", "HS256").subject("21.0099")
                .claim("roles", List.of("bendahara_pd"))
                .claim("permissions", List.of("infaq.read", "infaq.create", "infaq.verify")).build();
    }

    @Test
    void verifikasiOlehBendaharaLainMengabariAnggota() {
        when(jdbc.update(startsWith("update t_infaq_pembayaran set status = 'TERVERIFIKASI'"), eq("21.0099"), eq(7L))).thenReturn(1);
        when(jdbc.queryForList(startsWith("select nama_lengkap, no_telpon"), eq("27.0001")))
                .thenReturn(List.of(Map.of("nama_lengkap", "Fulanah Contoh", "no_telpon", "0811", "email", "fulanah@example.com")));

        service.verifikasi(verifikator(), 7, "10.0.0.2");

        verify(audit).catat(eq("PEMBAYARAN"), eq(7L), eq("VERIFIKASI"), any(), any(), eq("21.0099"), eq("10.0.0.2"));
        verify(notifikasi).setelahVerifikasi(eq(new NotifikasiInfaq.Penerima("Fulanah Contoh", "0811", "fulanah@example.com")), any());
    }

    @Test
    void pencatatTidakBolehMemverifikasiCatatannyaSendiri() {
        Jwt pencatat = Jwt.withTokenValue("t").header("alg", "HS256").subject("21.0002")
                .claim("roles", List.of("bendahara_pc")).claim("permissions", List.of("infaq.verify")).build();
        assertThatThrownBy(() -> service.verifikasi(pencatat, 7, null))
                .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getHttpStatus()).isEqualTo(HttpStatus.FORBIDDEN));
        verify(notifikasi, never()).setelahVerifikasi(any(), any());
    }

    @Test
    void verifikasiYangKeduluanPenggunaLain409() {
        when(jdbc.update(startsWith("update t_infaq_pembayaran set status = 'TERVERIFIKASI'"), eq("21.0099"), eq(7L))).thenReturn(0);
        assertThatThrownBy(() -> service.verifikasi(verifikator(), 7, null))
                .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getHttpStatus()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void tolakMelepasBulanDanMencatatAudit() {
        when(jdbc.update(startsWith("update t_infaq_pembayaran set status = 'DITOLAK'"), eq("21.0099"), eq("Bukti tidak sesuai"), eq(7L)))
                .thenReturn(1);
        service.tolak(verifikator(), 7, " Bukti tidak sesuai ", null);
        verify(jdbc).update("update t_infaq_alokasi set aktif = 0 where id_pembayaran = ?", 7L);
        verify(audit).catat(eq("PEMBAYARAN"), eq(7L), eq("TOLAK"), any(), any(), eq("21.0099"), isNull());
    }

    @Test
    void tipeBuktiDikenaliDariIsiBerkas() {
        assertThat(PembayaranInfaqService.tipeBukti(new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0})).isEqualTo("image/jpeg");
        assertThat(PembayaranInfaqService.tipeBukti(new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A})).isEqualTo("image/png");
        assertThat(PembayaranInfaqService.tipeBukti("%PDF-1.7".getBytes())).isEqualTo("application/pdf");
        assertThat(PembayaranInfaqService.tipeBukti("<html>".getBytes())).isNull();
    }

    @Test
    void unggahBuktiMenolakBerkasSelainFotoAtauPdf() {
        MockMultipartFile palsu = new MockMultipartFile("file", "bukti.jpg", "image/jpeg", "<script>".getBytes());
        assertThatThrownBy(() -> service.unggahBukti(bendahara(), 7, palsu, null))
                .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getHttpStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
        verify(storage, never()).simpan(anyString(), any(), anyString());
    }

    @Test
    void unggahBuktiMenyimpanKeS3DanMencatatAudit() {
        MockMultipartFile png = new MockMultipartFile("file", "bukti.png", "image/png",
                new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1, 2});
        service.unggahBukti(bendahara(), 7, png, "10.0.0.1");
        verify(storage).simpan(startsWith("infaq/bukti/7-"), any(), eq("image/png"));
        verify(jdbc).update(eq("update t_infaq_pembayaran set bukti = ? where id = ?"), startsWith("infaq/bukti/7-"), eq(7L));
        verify(audit).catat(eq("PEMBAYARAN"), eq(7L), eq("BUKTI"), any(), any(), eq("21.0002"), eq("10.0.0.1"));
    }

    @Test
    void kwitansiHanyaUntukPembayaranTerverifikasi() {
        assertThatThrownBy(() -> service.kwitansi(bendahara(), 7))
                .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getHttpStatus()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    @SuppressWarnings("unchecked")
    void anggotaBolehMengunduhKwitansiSendiri() {
        when(jdbc.query(eq(InfaqService.SELECT_PEMBAYARAN + " and p.id = ?"), any(RowMapper.class), eq(7L)))
                .thenReturn(List.of(dto("TERVERIFIKASI")));
        Jwt anggota = Jwt.withTokenValue("t").header("alg", "HS256").subject("27.0001")
                .claim("roles", List.of("anggota")).claim("permissions", List.of()).build();
        BerkasS3.Unduhan u = service.kwitansi(anggota, 7);
        assertThat(u.tipe()).isEqualTo("application/pdf");
        assertThat(new String(u.isi(), 0, 5)).isEqualTo("%PDF-");
    }

    private static Jwt anggota() {
        return Jwt.withTokenValue("t").header("alg", "HS256").subject("27.0001")
                .claim("roles", List.of("anggota")).claim("permissions", List.of()).build();
    }

    private static MockMultipartFile pngBukti() {
        return new MockMultipartFile("bukti", "bukti.png", "image/png", new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1});
    }

    @Test
    @SuppressWarnings("unchecked")
    void anggotaMengonfirmasiTransferDenganBukti() {
        if (bulanTersedia() < 2) {
            return;
        }
        when(jdbc.queryForObject(startsWith("select count(*) from t_infaq_pembayaran"), eq(Integer.class), eq("a1"))).thenReturn(0);

        service.ajukanSaya(anggota(), 1, LocalDate.now(AturanInfaq.WIB), "Transfer BSI", 20_000L, pngBukti(), "10.0.0.3");

        ArgumentCaptor<Map<String, Object>> baru = ArgumentCaptor.forClass(Map.class);
        verify(audit).catat(eq("PEMBAYARAN"), eq(7L), eq("CATAT"), isNull(), baru.capture(), eq("27.0001"), eq("10.0.0.3"));
        assertThat(baru.getValue()).containsEntry("sumber", "ANGGOTA").containsEntry("metode", "TRANSFER");
        verify(storage).simpan(startsWith("infaq/bukti/7-"), any(), eq("image/png"));
        verify(audit).catat(eq("PEMBAYARAN"), eq(7L), eq("BUKTI"), any(), any(), eq("27.0001"), eq("10.0.0.3"));
    }

    @Test
    void konfirmasiAnggotaTanpaBuktiDitolak() {
        assertThatThrownBy(() -> service.ajukanSaya(anggota(), 1, LocalDate.now(AturanInfaq.WIB), null, null, null, null))
                .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getHttpStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
        verify(jdbc, never()).update(any(PreparedStatementCreator.class), any(GeneratedKeyHolder.class));
    }

    @Test
    void konfirmasiMenungguTerlaluBanyakDitolak() {
        when(jdbc.queryForObject(startsWith("select count(*) from t_infaq_pembayaran"), eq(Integer.class), eq("a1"))).thenReturn(3);
        assertThatThrownBy(() -> service.ajukanSaya(anggota(), 1, LocalDate.now(AturanInfaq.WIB), null, null, pngBukti(), null))
                .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getHttpStatus()).isEqualTo(HttpStatus.CONFLICT));
        verify(storage, never()).simpan(anyString(), any(), anyString());
    }

    @Test
    void anggotaTidakBolehMembatalkanCatatanBendahara() {
        assertThatThrownBy(() -> service.batalSaya(anggota(), 7, "Salah bulan", null))
                .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getHttpStatus()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    @SuppressWarnings("unchecked")
    void anggotaMembatalkanKonfirmasinyaSendiri() {
        PembayaranInfaqDto milikAnggota = new PembayaranInfaqDto(7, "INF-202612-000007", "27.0001", "Fulanah Contoh",
                LocalDate.now(AturanInfaq.WIB), 20_000, 1, List.of("2027-01"), "TRANSFER", null, "MENUNGGU", "ANGGOTA", "Andir",
                "27.0001", null, null, null, null, null, null, true);
        when(jdbc.query(eq(InfaqService.SELECT_PEMBAYARAN + " and p.id = ?"), any(RowMapper.class), eq(7L)))
                .thenReturn(List.of(milikAnggota));
        when(jdbc.update(startsWith("update t_infaq_pembayaran set status = 'DIBATALKAN'"), eq("27.0001"), eq("Salah nominal"), eq(7L)))
                .thenReturn(1);

        service.batalSaya(anggota(), 7, "Salah nominal", null);

        verify(jdbc).update("update t_infaq_alokasi set aktif = 0 where id_pembayaran = ?", 7L);
        verify(audit).catat(eq("PEMBAYARAN"), eq(7L), eq("BATAL"), any(), any(), eq("27.0001"), isNull());
    }

    @Test
    void konfirmasiAnggotaMengabariBendaharaBilaNotifikasiAktif() {
        if (bulanTersedia() < 2) {
            return;
        }
        when(jdbc.queryForObject(startsWith("select count(*) from t_infaq_pembayaran"), eq(Integer.class), eq("a1"))).thenReturn(0);
        when(notifikasi.aktif()).thenReturn(true);
        service.ajukanSaya(anggota(), 1, LocalDate.now(AturanInfaq.WIB), null, 20_000L, pngBukti(), null);
        verify(notifikasi).konfirmasiBaru(any(), any());
    }
}
