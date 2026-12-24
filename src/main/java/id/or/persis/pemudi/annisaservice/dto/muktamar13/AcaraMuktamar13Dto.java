package id.or.persis.pemudi.annisaservice.dto.muktamar13;

import java.util.List;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 10.54
 */

/** DTO acara Muktamar XIII & check-in kehadiran. Waktu acara: "yyyy-MM-ddTHH:mm" WIB; waktu check-in: ISO-8601 UTC. */
public final class AcaraMuktamar13Dto {

    private AcaraMuktamar13Dto() {
    }

    /** Rekap satu kelompok: kunci peserta/peninjau/penggembira/undangan/panitia/tasykil_lhk/panitia_suara. */
    public record Kelompok(String kunci, String label, int total, int hadir) {
    }

    public record Acara(long id, String nama, String waktuMulai, String tempat, String komisi, boolean aktif, String dibuatOleh,
                        List<Kelompok> ringkasan, int totalHadir, int jumlahKehadiran) {
    }

    public record HalamanAcara(List<Acara> daftar, int terdaftarPeserta, int terdaftarPeninjau) {
    }

    public record SimpanAcara(String nama, String waktuMulai, String tempat, String komisi, Boolean aktif) {
    }

    /** acara: acara yang sedang dilayani petugas (null = check-in umum). */
    public record HalamanCheckin(Acara acara, List<Acara> daftarAcara, List<Kelompok> ringkasan) {
    }

    public record Baris(String waktu, String jenis, String nama, String identitas, String npa, String keterangan) {
    }

    public record Checkin(String kode, Long acaraId) {
    }

    /** status: berhasil / sudah / tidak_ditemukan / bukan_peserta / beda_komisi. */
    public record HasilCheckin(String status, String kode, String jenis, String nama, String identitas, String keterangan, String waktu,
                               String acara, String komisiAcara) {
    }
}
