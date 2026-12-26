package id.or.persis.pemudi.annisaservice.service.infaq;

import id.or.persis.pemudi.annisaservice.entity.anggota.enumerations.StatusAktif;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;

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
/** Aturan dasar infaq anggota, dipakai bersama oleh migrasi data, pendaftaran anggota dan kalkulator. */
public final class AturanInfaq {

    /** Kewajiban infaq anggota berlaku mulai bulan ini; anggota yang sudah ada sebelumnya mulai di sini. */
    public static final LocalDate MULAI_BERLAKU = LocalDate.of(2027, 1, 1);

    public static final ZoneId WIB = ZoneId.of("Asia/Jakarta");

    private AturanInfaq() {
    }

    /** MAX(1 Januari 2027, tanggal 1 bulan resmi menjadi anggota). Bulan resmi masuk ikut dihitung. */
    public static LocalDate tanggalMulai(LocalDateTime regDate) {
        if (regDate == null) {
            return MULAI_BERLAKU;
        }
        LocalDate awalBulan = regDate.toLocalDate().withDayOfMonth(1);
        return awalBulan.isAfter(MULAI_BERLAKU) ? awalBulan : MULAI_BERLAKU;
    }

    /** Hanya anggota berstatus ACTIVE atau kosong yang wajib infaq. */
    public static boolean wajib(StatusAktif status) {
        return status == null || status == StatusAktif.ACTIVE;
    }

    public static YearMonth bulanIni() {
        return YearMonth.now(WIB);
    }
}
