package id.or.persis.pemudi.annisaservice.service.infaq;

import id.or.persis.pemudi.annisaservice.entity.anggota.enumerations.StatusAktif;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;

import java.sql.Date;
import java.time.LocalDate;
import java.time.YearMonth;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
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
 * Date: 26/12/26
 * Time: 12.12
 */
@ExtendWith(MockitoExtension.class)
class JedaInfaqServiceTest {

    @Mock
    JdbcTemplate jdbc;
    @InjectMocks
    JedaInfaqService service;

    @Test
    void tanpaPerubahanKewajibanTidakMenyentuhDatabase() {
        service.statusBerubah("a1", LocalDate.of(2027, 1, 1), StatusAktif.ACTIVE, null, "21.0002");
        service.statusBerubah("a1", LocalDate.of(2027, 1, 1), StatusAktif.MUTASI, StatusAktif.MENINGGAL, "21.0002");
        verifyNoInteractions(jdbc);
    }

    @Test
    void berhentiWajibMembukaJedaMulaiBulanDepanAtauBulanMulai() {
        when(jdbc.queryForObject(anyString(), eq(Integer.class), eq("a1"))).thenReturn(0);
        LocalDate mulaiInfaq = LocalDate.of(2027, 1, 1);
        YearMonth depan = AturanInfaq.bulanIni().plusMonths(1);
        YearMonth harap = depan.isAfter(YearMonth.from(mulaiInfaq)) ? depan : YearMonth.from(mulaiInfaq);

        service.statusBerubah("a1", mulaiInfaq, StatusAktif.ACTIVE, StatusAktif.MENINGGAL, "21.0002");

        verify(jdbc).update(startsWith("insert into t_infaq_jeda"), eq("a1"), eq(Date.valueOf(harap.atDay(1))),
                eq("Status MENINGGAL"), any(), eq("21.0002"));
    }

    @Test
    void jedaYangMasihBerjalanTidakDigandakan() {
        when(jdbc.queryForObject(anyString(), eq(Integer.class), eq("a1"))).thenReturn(1);
        service.mulaiJeda("a1", YearMonth.of(2027, 1), "Status MUTASI", "21.0002");
        verify(jdbc, never()).update(startsWith("insert"), any(Object[].class));
    }

    @Test
    void aktifKembaliMenutupJedaDiBulanBerjalan() {
        service.statusBerubah("a1", LocalDate.of(2027, 1, 1), StatusAktif.NON_ACTIVE, StatusAktif.ACTIVE, "21.0002");
        verify(jdbc).update(startsWith("update t_infaq_jeda set selesai"),
                eq(Date.valueOf(AturanInfaq.bulanIni().atDay(1))), any(), eq("21.0002"), eq("a1"));
    }
}
