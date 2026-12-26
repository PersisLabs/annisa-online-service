package id.or.persis.pemudi.annisaservice.dto.infaq;

import java.util.List;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 26/12/26
 * Time: 16.00
 */
/**
 * Laporan infaq setahun dalam cakupan. {@code tingkatRekap}: PW, PD atau PC (tingkat baris {@link #wilayah()}).
 * Nominal per bulan dihitung menurut periode (bulan infaq), kecuali {@code penerimaan} yang menurut tanggal bayar.
 */
public record LaporanInfaqDto(int tahun, String bulanIni, String tingkatRekap, Ringkasan ringkasan, List<Bulan> bulan,
                              List<Wilayah> wilayah) {

    public record Ringkasan(int anggota, int wajib, int menunggak, long ditagih, long lunas, long menunggu, long tunggak,
                            long nominalTunggak, long penerimaan) {
    }

    public record Bulan(String periode, long ditagih, long lunas, long menunggu, long tunggak, long penerimaan) {
    }

    public record Wilayah(String kode, String nama, int anggota, int wajib, int menunggak, long ditagih, long lunas,
                          long menunggu, long nominalTunggak) {
    }
}
