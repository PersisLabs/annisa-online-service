package id.or.persis.pemudi.annisaservice.service.infaq;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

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
 * Menghitung kewajiban infaq per bulan dari bulan mulai sampai bulan tertentu (inklusif). Bulan di dalam masa
 * jeda dilewati; nominal tiap bulan memakai tarif terakhir yang berlaku pada bulan itu. Tanpa akses database.
 */
public final class KalkulatorInfaq {

    /** Bulan [mulai, selesai) tidak wajib; {@code selesai} null berarti masih berjalan. */
    public record Jeda(YearMonth mulai, YearMonth selesai) {
        boolean mencakup(YearMonth b) {
            return !b.isBefore(mulai) && (selesai == null || b.isBefore(selesai));
        }
    }

    public record Tarif(YearMonth berlakuMulai, long nominal) {
    }

    public record Bulan(YearMonth periode, long nominal) {
    }

    private KalkulatorInfaq() {
    }

    public static YearMonth bulan(LocalDate tanggal) {
        return tanggal == null ? null : YearMonth.from(tanggal);
    }

    public static List<Bulan> kewajiban(YearMonth mulai, YearMonth sampai, List<Jeda> jeda, List<Tarif> tarif) {
        List<Bulan> hasil = new ArrayList<>();
        if (mulai == null || sampai == null || sampai.isBefore(mulai)) {
            return hasil;
        }
        List<Tarif> urut = tarif.stream().sorted(Comparator.comparing(Tarif::berlakuMulai)).toList();
        for (YearMonth b = mulai; !b.isAfter(sampai); b = b.plusMonths(1)) {
            YearMonth bulanIni = b;
            if (jeda.stream().anyMatch(j -> j.mencakup(bulanIni))) {
                continue;
            }
            Long nominal = null;
            for (Tarif t : urut) {
                if (!t.berlakuMulai().isAfter(b)) {
                    nominal = t.nominal();
                }
            }
            if (nominal != null && nominal > 0) {
                hasil.add(new Bulan(b, nominal));
            }
        }
        return hasil;
    }

    public static long total(List<Bulan> bulan) {
        return bulan.stream().mapToLong(Bulan::nominal).sum();
    }
}
