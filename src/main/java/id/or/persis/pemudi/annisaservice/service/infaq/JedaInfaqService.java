package id.or.persis.pemudi.annisaservice.service.infaq;

import id.or.persis.pemudi.annisaservice.entity.anggota.enumerations.StatusAktif;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.sql.Date;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;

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
/**
 * Mencatat masa jeda infaq saat status anggota berpindah antara wajib (ACTIVE/kosong) dan tidak wajib.
 * Bulan berjalan tetap wajib: jeda dimulai bulan berikutnya, dan saat aktif kembali bulan berjalan wajib lagi.
 * Baris jeda tidak dihapus agar riwayatnya bisa diaudit.
 */
@Log4j2
@Service
@RequiredArgsConstructor
public class JedaInfaqService {

    private final JdbcTemplate jdbc;

    public void statusBerubah(String idAnggota, LocalDate tanggalMulai, StatusAktif lama, StatusAktif baru, String oleh) {
        boolean wajibLama = AturanInfaq.wajib(lama);
        boolean wajibBaru = AturanInfaq.wajib(baru);
        if (wajibLama == wajibBaru) {
            return;
        }
        YearMonth bulanIni = AturanInfaq.bulanIni();
        if (!wajibBaru) {
            YearMonth awal = YearMonth.from(tanggalMulai != null ? tanggalMulai : AturanInfaq.MULAI_BERLAKU);
            YearMonth mulai = bulanIni.plusMonths(1).isAfter(awal) ? bulanIni.plusMonths(1) : awal;
            mulaiJeda(idAnggota, mulai, "Status " + label(baru), oleh);
        } else {
            int n = jdbc.update("update t_infaq_jeda set selesai = greatest(mulai, ?), updated_at = ?, updated_by = ?"
                            + " where id_anggota = ? and selesai is null",
                    Date.valueOf(bulanIni.atDay(1)), Timestamp.valueOf(LocalDateTime.now()), oleh, idAnggota);
            log.info("Jeda infaq anggota {} ditutup ({} baris) oleh {}", idAnggota, n, oleh);
        }
    }

    /** Buka jeda baru bila belum ada jeda yang masih berjalan. */
    public void mulaiJeda(String idAnggota, YearMonth mulai, String alasan, String oleh) {
        Integer berjalan = jdbc.queryForObject(
                "select count(*) from t_infaq_jeda where id_anggota = ? and selesai is null", Integer.class, idAnggota);
        if (berjalan != null && berjalan > 0) {
            return;
        }
        jdbc.update("insert into t_infaq_jeda (id_anggota, mulai, alasan, created_at, created_by) values (?, ?, ?, ?, ?)",
                idAnggota, Date.valueOf(mulai.atDay(1)), alasan, Timestamp.valueOf(LocalDateTime.now()), oleh);
        log.info("Jeda infaq anggota {} mulai {} ({}) oleh {}", idAnggota, mulai, alasan, oleh);
    }

    static String label(StatusAktif s) {
        return s == null ? "kosong" : s.name().replace('_', ' ');
    }
}
