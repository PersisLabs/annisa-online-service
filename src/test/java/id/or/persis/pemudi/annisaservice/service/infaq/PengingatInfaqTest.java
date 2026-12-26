package id.or.persis.pemudi.annisaservice.service.infaq;

import id.or.persis.pemudi.annisaservice.dto.infaq.RekeningInfaqDto;
import id.or.persis.pemudi.annisaservice.entity.anggota.enumerations.StatusAktif;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.service.anggota.CakupanAnggota;
import id.or.persis.pemudi.annisaservice.service.infaq.InfaqService.DataAnggota;
import id.or.persis.pemudi.annisaservice.service.infaq.KalkulatorInfaq.BulanStatus;
import id.or.persis.pemudi.annisaservice.service.infaq.KalkulatorInfaq.StatusBulan;
import id.or.persis.pemudi.annisaservice.service.infaq.LaporanInfaqService.Hitung;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.security.oauth2.jwt.Jwt;

import java.sql.ResultSet;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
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
 * Time: 17.18
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PengingatInfaqTest {

    @Mock
    JdbcTemplate jdbc;
    @Mock
    CakupanAnggota cakupan;
    @Mock
    LaporanInfaqService laporan;
    @Mock
    NotifikasiInfaq notifikasi;
    @Mock
    RekeningInfaq rekening;
    @InjectMocks
    PengingatInfaq service;

    private static final YearMonth JAN = YearMonth.of(2027, 1);

    private static Hitung menunggak(String id, String npa) {
        DataAnggota a = new DataAnggota(id, npa, "Anggota " + npa, null, StatusAktif.ACTIVE, LocalDate.of(2027, 1, 1),
                "PW001", "PD001", "PC001", null, null, null);
        List<BulanStatus> b = List.of(new BulanStatus(JAN, 15_000, StatusBulan.TUNGGAK, null));
        return new Hitung(a, true, b, new KalkulatorInfaq.Ringkasan(1, 0, 0, 1, 15_000, null, 12));
    }

    @BeforeEach
    void siapkan() throws Exception {
        when(rekening.rekening()).thenReturn(new RekeningInfaqDto(true, "Bank Contoh", "1234567890", "PP Contoh"));
        when(laporan.hitung(any(), any(), any(), any())).thenReturn(List.of(menunggak("a1", "99.0001"),
                menunggak("a2", "99.0002"), menunggak("a3", "99.0003")));
        // a1 berkontak, a2 tanpa kontak, a3 berkontak tetapi sudah diingatkan bulan ini.
        String[][] kontak = {{"a1", "Anggota 1", "080000000001", null}, {"a2", "Anggota 2", null, " "},
                {"a3", "Anggota 3", null, "a3@example.com"}};
        doAnswer(i -> {
            RowCallbackHandler h = i.getArgument(1);
            for (String[] r : kontak) {
                ResultSet rs = mock(ResultSet.class);
                when(rs.getString("id_anggota")).thenReturn(r[0]);
                when(rs.getString("nama_lengkap")).thenReturn(r[1]);
                when(rs.getString("no_telpon")).thenReturn(r[2]);
                when(rs.getString("email")).thenReturn(r[3]);
                h.processRow(rs);
            }
            return null;
        }).when(jdbc).query(startsWith("select id_anggota, nama_lengkap, no_telpon, email from t_anggota where deleted_at"),
                any(RowCallbackHandler.class));
        when(jdbc.update(startsWith("insert ignore into t_infaq_pengingat"), eq("a1"), any(), any(), any())).thenReturn(1);
        when(jdbc.update(startsWith("insert ignore into t_infaq_pengingat"), eq("a3"), any(), any(), any())).thenReturn(0);
        when(notifikasi.pengingat(any(), any())).thenReturn("WA");
    }

    @Test
    void kirimBulananSekaliPerAnggotaDanLewatiTanpaKontak() {
        assertThat(service.kirimBulanan(JAN)).isEqualTo(1);
        verify(notifikasi, times(1)).pengingat(any(), any());
        verify(jdbc).update(startsWith("update t_infaq_pengingat set kanal"), eq("WA"), eq("a1"), any());
    }

    @Test
    void kirimBulananDilewatiBilaRekeningBelumAda() {
        when(rekening.rekening()).thenReturn(new RekeningInfaqDto(false, null, null, null));
        assertThat(service.kirimBulanan(JAN)).isZero();
        verify(notifikasi, never()).pengingat(any(), any());
    }

    @Test
    void terjadwalDilewatiBilaNotifikasiNonaktif() {
        when(notifikasi.aktif()).thenReturn(false);
        service.terjadwal();
        verify(laporan, never()).hitung(any(), any(), any(), any());
    }

    @Test
    void ujiTanpaKontakDitolak() {
        Jwt jwt = Jwt.withTokenValue("t").header("alg", "HS256").subject("99.0099")
                .claim("roles", List.of("bendahara_pp")).claim("permissions", List.of("infaq.report")).build();
        when(jdbc.queryForList(startsWith("select id_anggota, nama_lengkap, no_telpon, email from t_anggota where npa"), eq("99.0099")))
                .thenReturn(List.of(Map.of("id_anggota", "x", "nama_lengkap", "Hasanah Contoh")));
        assertThatThrownBy(() -> service.uji(jwt))
                .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getHttpStatus()).isEqualTo(HttpStatus.CONFLICT));
        verify(notifikasi, never()).pengingat(any(), any());
    }

    @Test
    void kontakDisamarkan() {
        assertThat(PengingatInfaq.samarTelp("0800-0000-0123")).isEqualTo("0800****123");
        assertThat(PengingatInfaq.samarEmail("fulanah@example.com")).isEqualTo("fu***@example.com");
        assertThat(PengingatInfaq.samarEmail(null)).isNull();
        assertThat(PengingatInfaq.samarTelp(" ")).isNull();
    }
}
