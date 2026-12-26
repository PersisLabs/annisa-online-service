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
/** Daftar tagihan infaq anggota dalam cakupan, per halaman, beserta ringkasan seluruh hasil filter. */
public record DaftarTagihanDto(Ringkasan ringkasan, List<Baris> isi, long total, int page, int size) {

    /** status: TUNGGAK, LUNAS (tidak ada tunggakan) atau TIDAK_WAJIB (status anggota bukan ACTIVE/kosong). */
    public record Baris(String npa, String nama, String foto, String statusAktif, boolean wajib,
                        String namaPw, String namaPd, String namaPc, LocalDate tanggalMulai,
                        int bulanWajib, int bulanLunas, int bulanMenunggu, int bulanTunggak, long nominalTunggak,
                        String terbayarSampai, String status) {
    }

    public record Ringkasan(int anggota, int wajib, int tunggak, int lunas, long nominalTunggak,
                            long diterimaBulanIni, int menungguVerifikasi) {
    }
}
