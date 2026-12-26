package id.or.persis.pemudi.annisaservice.service.infaq;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;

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

    /** Status satu bulan wajib di kartu infaq. */
    public enum StatusBulan { LUNAS, MENUNGGU, TUNGGAK, MENDATANG }

    /** Pembayaran aktif (MENUNGGU/TERVERIFIKASI) yang mengikat sebuah bulan. */
    public record Terikat(long idPembayaran, String noTransaksi, String statusPembayaran) {
    }

    public record BulanStatus(YearMonth periode, long nominal, StatusBulan status, Terikat terikat) {
    }

    public record Ringkasan(int bulanWajib, int bulanLunas, int bulanMenunggu, int bulanTunggak, long nominalTunggak,
                            YearMonth terbayarSampai, int bisaDibayar) {
    }

    /** Status tiap bulan wajib: terikat pembayaran terverifikasi = LUNAS, masih menunggu = MENUNGGU, selain itu TUNGGAK/MENDATANG. */
    public static List<BulanStatus> statusBulan(List<Bulan> wajib, Map<YearMonth, Terikat> alokasi, YearMonth bulanIni) {
        List<BulanStatus> hasil = new ArrayList<>(wajib.size());
        for (Bulan b : wajib) {
            Terikat t = alokasi.get(b.periode());
            StatusBulan st;
            if (t != null) {
                st = "TERVERIFIKASI".equals(t.statusPembayaran()) ? StatusBulan.LUNAS : StatusBulan.MENUNGGU;
            } else {
                st = b.periode().isAfter(bulanIni) ? StatusBulan.MENDATANG : StatusBulan.TUNGGAK;
            }
            hasil.add(new BulanStatus(b.periode(), b.nominal(), st, t));
        }
        return hasil;
    }

    /** {@code n} bulan wajib tertua yang belum terikat pembayaran (bisa kurang dari n bila tidak cukup). */
    public static List<Bulan> pilihUntukBayar(List<Bulan> wajib, Set<YearMonth> terikat, int n) {
        return wajib.stream().filter(b -> !terikat.contains(b.periode())).limit(Math.max(n, 0)).toList();
    }

    /** Ringkasan sampai bulan berjalan; terbayarSampai = bulan terakhir dari deret terbayar sejak awal (boleh di muka). */
    public static Ringkasan ringkas(List<BulanStatus> bulan, YearMonth bulanIni) {
        int wajib = 0;
        int lunas = 0;
        int menunggu = 0;
        int tunggak = 0;
        int bebas = 0;
        long nominalTunggak = 0;
        YearMonth sampai = null;
        boolean deret = true;
        for (BulanStatus b : bulan) {
            boolean terbayar = b.status() == StatusBulan.LUNAS || b.status() == StatusBulan.MENUNGGU;
            if (deret && terbayar) {
                sampai = b.periode();
            } else {
                deret = false;
            }
            if (!terbayar) {
                bebas++;
            }
            if (b.periode().isAfter(bulanIni)) {
                continue;
            }
            wajib++;
            switch (b.status()) {
                case LUNAS -> lunas++;
                case MENUNGGU -> menunggu++;
                case TUNGGAK -> {
                    tunggak++;
                    nominalTunggak += b.nominal();
                }
                default -> {
                    // bulan mendatang tidak masuk hitungan s.d. bulan berjalan
                }
            }
        }
        return new Ringkasan(wajib, lunas, menunggu, tunggak, nominalTunggak, sampai, bebas);
    }
}
