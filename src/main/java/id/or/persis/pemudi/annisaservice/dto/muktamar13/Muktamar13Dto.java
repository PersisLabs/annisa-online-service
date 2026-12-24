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
 * Time: 07.50
 */

/** Pendaftaran Muktamar XIII. Waktu admin dalam ISO-8601 UTC, waktu publik dalam teks WIB. */
public final class Muktamar13Dto {

    private Muktamar13Dto() {
    }

    public record InfoPenggembira(String waktu, String tempat, int kuota, int terisi, int sisa) {
    }

    /** HP & email disamarkan (formulir publik). */
    public record CekAnggota(String npa, String nama, String noHp, String email, String pc, String pd, String pw, boolean terdaftar) {
    }

    /** kategori: ANGGOTA / SIMPATISAN. */
    public record DaftarPenggembira(String kategori, String npa, String namaLengkap, String noHp, String email, String kdPw, String kdPd,
                                    String kdPc, String captcha, String situs) {
    }

    /** kategori: OTONOM / UMUM. */
    public record DaftarUndangan(String kategori, String npaNiat, String namaLengkap, String delegasi, String noHp, String email,
                                 String captcha, String situs) {
    }

    public record Hasil(String kode, String nama, String pesan) {
    }

    /** jenis: penggembira / undangan / panitia / tasykil-lhk. kartu: punya name tag PDF (panitia). */
    public record Tiket(String kode, String jenis, String kategori, String nama, String npa, String delegasi, String pc, String pd,
                        String pw, String waktu, String tempat, String checkedInAt, String urlCheckin, String bagian, String lhk,
                        String amanah, boolean kartu, String komisi, String utusan) {
    }

    public record Opsi(String value, String label) {
    }

    public record InfoPanitia(String waktu, String tempat, List<Opsi> bagian) {
    }

    /** kategori: ANGGOTA (Pemudi, lewat NPA) / NON_PEMUDI (isi sendiri + foto). */
    public record DaftarPanitia(String kategori, String bagian, String npa, String namaLengkap, String npaNiat, String noHp, String email,
                                String captcha, String situs) {
    }

    public record InfoTasykil(String waktu, String tempat, int kuota, int terisi, int sisa, List<String> lhk) {
    }

    /** kategori: ANGGOTA (lewat NPA) / ALUMNI (isi nama). */
    public record DaftarTasykil(String kategori, String npa, String namaLengkap, String namaLhk, String amanah, String noHp, String email,
                                String captcha, String situs) {
    }

    public record Panitia(long id, String kode, String kategori, String bagian, String labelBagian, String npa, String npaNiat, String nama,
                          String noHp, String email, String pc, String pd, String pw, boolean punyaFoto, String checkedInAt, String createdAt) {
    }

    public record TasykilLhk(long id, String kode, String kategori, String npa, String nama, String lhk, String amanah, String noHp,
                             String email, String pc, String pd, String pw, String checkedInAt, String createdAt) {
    }

    public record Penggembira(long id, String kode, String kategori, String npa, String nama, String noHp, String email, String pc,
                              String pd, String pw, String checkedInAt, String createdAt) {
    }

    public record Undangan(long id, String kode, String kategori, String npaNiat, String nama, String delegasi, String noHp, String email,
                           String checkedInAt, String createdAt) {
    }
}
