package id.or.persis.pemudi.annisaservice.dto.infaq;

import java.time.LocalDate;
import java.util.List;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 26/12/26
 * Time: 13.58
 */
/**
 * Kartu infaq seorang anggota: bulan wajib dari bulan mulai sampai batas bayar di muka, beserta statusnya
 * (LUNAS, MENUNGGU, TUNGGAK, MENDATANG). Bulan di masa jeda tidak ada di {@code bulan}.
 */
public record KartuInfaqDto(String npa, String nama, String foto, String statusAktif, boolean wajib,
                            LocalDate tanggalMulai, String namaPw, String namaPd, String namaPc,
                            String bulanIni, String batasBayarDiMuka, long tarifBerlaku,
                            List<JedaInfaqDto> jeda, List<Bulan> bulan, Ringkasan ringkasan,
                            List<PembayaranInfaqDto> pembayaran) {

    public record Bulan(String periode, long nominal, String status, Long idPembayaran, String noTransaksi) {
    }

    /** Hitungan s.d. bulan berjalan; {@code bisaDibayar} = bulan yang masih bisa dibayar sampai batas di muka. */
    public record Ringkasan(int bulanWajib, int bulanLunas, int bulanMenunggu, int bulanTunggak, long nominalTunggak,
                            String terbayarSampai, int bisaDibayar) {
    }
}
