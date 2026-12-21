package id.or.persis.pemudi.annisaservice.service.anggota.riwayat;

import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import org.springframework.http.HttpStatus;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import static id.or.persis.pemudi.annisaservice.service.anggota.riwayat.Kolom.angka;
import static id.or.persis.pemudi.annisaservice.service.anggota.riwayat.Kolom.pilihan;
import static id.or.persis.pemudi.annisaservice.service.anggota.riwayat.Kolom.rujukan;
import static id.or.persis.pemudi.annisaservice.service.anggota.riwayat.Kolom.tahun;
import static id.or.persis.pemudi.annisaservice.service.anggota.riwayat.Kolom.tanggal;
import static id.or.persis.pemudi.annisaservice.service.anggota.riwayat.Kolom.teks;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 22/12/26
 * Time: 06.44
 */
/**
 * Spesifikasi tabel riwayat anggota (t_anggota_*). Semua nama tabel/kolom adalah konstanta di sini,
 * sehingga SQL dinamis di {@link RiwayatService} tidak pernah memuat masukan pengguna.
 *
 * @param path        segmen URL
 * @param judul       nama untuk pesan
 * @param tabel       nama tabel
 * @param idKolom     primary key
 * @param audit       tabel punya kolom audit (created, updated, deleted, deleted_by)
 * @param urut        ORDER BY
 * @param pengurusSaja hanya pengurus (anggota.update_*) yang boleh mengubah, bukan pemilik data
 * @param awal        json kolom awal periode (untuk cek urutan), boleh null
 * @param akhir       json kolom akhir periode
 */
public enum JenisRiwayat {

    KELUARGA("keluarga", "keluarga", "t_anggota_keluarga", "id_keluarga", true, "id_keluarga", false, null, null, List.of(
            teks("namaKeluarga", "nama_keluarga", "nama", 70, true),
            pilihan("hubungan", "hubungan", "hubungan", true,
                    "AYAH", "AYAH", "IBU", "IBU", "SUAMI", "SUAMI", "ISTRI", "ISTRI", "ANAK", "ANAK"),
            pilihan("statusAnggota", "status_anggota", "status keanggotaan", true,
                    "ANGGOTA", "Anggota", "NON_ANGGOTA", "Bukan Anggota"),
            rujukan("idOtonom", "id_otonom", "otonom", false,
                    new Kolom.Rujukan("t_master_otonom", "id_otonom", "nama_otonom", "otonom")),
            angka("jumlahAnak", "jumlah_anak", "jumlah anak", 50),
            teks("alamat", "alamat", "alamat", 1000, false),
            teks("keterangan", "keterangan", "keterangan", 191, false))),

    PENDIDIKAN("pendidikan", "pendidikan", "t_anggota_pendidikan", "id_pendidikan", true, "tahun_masuk, id_pendidikan", false,
            "tahunMasuk", "tahunKeluar", List.of(
            rujukan("idJenjang", "id_master_pendidikan", "jenjang", true,
                    new Kolom.Rujukan("t_master_pendidikan", "id_tingkat_pendidikan", "pendidikan", "jenjang")),
            pilihan("jenisPendidikan", "jenis_pendidikan", "jenis pendidikan", true,
                    "FORMAL", "FORMAL", "NON_FORMAL", "NON FORMAL"),
            teks("instansi", "instansi", "instansi", 100, true),
            teks("jurusan", "jurusan", "jurusan", 100, false),
            tahun("tahunMasuk", "tahun_masuk", "tahun masuk", true, false),
            tahun("tahunKeluar", "tahun_keluar", "tahun keluar", false, true))),

    PEKERJAAN("pekerjaan", "pekerjaan", "t_anggota_pekerjaan", "id_pekerjaan", true, "tahun_mulai, id_pekerjaan", false,
            "tahunMulai", "tahunSelesai", List.of(
            teks("pekerjaan", "pekerjaan", "pekerjaan", 130, true),
            tahun("tahunMulai", "tahun_mulai", "tahun mulai", true, false),
            tahun("tahunSelesai", "tahun_selesai", "tahun selesai", false, true),
            teks("alamat", "alamat", "lokasi", 1000, false),
            teks("keterangan", "keterangan", "keterangan", 2000, false))),

    KETERAMPILAN("keterampilan", "keterampilan", "t_anggota_keterampilan", "id_keterampilan", true, "id_keterampilan", false,
            null, null, List.of(
            teks("keterampilan", "keterampilan", "keterampilan", 100, true))),

    ORGANISASI("organisasi", "organisasi", "t_anggota_organisasi", "id_organisasi", true, "tahun_mulai, id_organisasi", false,
            "tahunMulai", "tahunSelesai", List.of(
            teks("namaOrganisasi", "nama_organisasi", "nama organisasi", 100, true),
            teks("jabatan", "jabatan", "jabatan", 50, false),
            teks("tingkat", "tingkat", "tingkat", 20, false),
            teks("lokasi", "lokasi", "lokasi", 191, true),
            tahun("tahunMulai", "tahun_mulai", "tahun mulai", false, false),
            tahun("tahunSelesai", "tahun_selesai", "tahun selesai", false, false))),

    TRAINING("training", "training", "t_anggota_training", "id_training", true, "tanggal_mulai, id_training", false,
            "tanggalMulai", "tanggalSelesai", List.of(
            teks("namaTraining", "nama_training", "nama training", 50, true),
            pilihan("jenis", "jenis", "jenis training", true,
                    "TRAINING_PEMUDA", "TRAINING PEMUDA", "TRAINING_LUAR_PEMUDA", "TRAINING LUAR PEMUDA"),
            teks("penyelenggara", "penyelenggara", "penyelenggara", 50, false),
            teks("tempat", "tempat", "tempat", 1000, false),
            tanggal("tanggalMulai", "tanggal_mulai", "tanggal mulai", true),
            tanggal("tanggalSelesai", "tanggal_selesai", "tanggal selesai", false))),

    /** Riwayat pengaderan (tafiq). Mengubah level pengaderan anggota, jadi hanya pengurus. */
    TAFIQ("tafiq", "pengaderan", "t_anggota_tafiq", "id_tafiq", false, "tanggal_masuk, id_tafiq", true,
            "tanggalMasuk", "tanggalSelesai", List.of(
            pilihan("jenjang", "level_tafiq", "jenjang", true,
                    "PRAMARUF", "PRAMARUF", "MARUF", "MARUF", "PKP", "PKP", "TAM", "TAM"),
            tanggal("tanggalMasuk", "tanggal_masuk", "tanggal masuk", true),
            tanggal("tanggalSelesai", "tanggal_selesai", "tanggal selesai", true),
            teks("lokasi", "lokasi", "lokasi", 100, true)));

    public final String path;
    public final String judul;
    public final String tabel;
    public final String idKolom;
    public final boolean audit;
    public final String urut;
    public final boolean pengurusSaja;
    public final String awal;
    public final String akhir;
    public final List<Kolom> kolom;

    JenisRiwayat(String path, String judul, String tabel, String idKolom, boolean audit, String urut,
                 boolean pengurusSaja, String awal, String akhir, List<Kolom> kolom) {
        this.path = path;
        this.judul = judul;
        this.tabel = tabel;
        this.idKolom = idKolom;
        this.audit = audit;
        this.urut = urut;
        this.pengurusSaja = pengurusSaja;
        this.awal = awal;
        this.akhir = akhir;
        this.kolom = kolom;
    }

    public static JenisRiwayat dari(String path) {
        String p = path == null ? "" : path.trim().toLowerCase(Locale.ROOT);
        return Arrays.stream(values()).filter(j -> j.path.equals(p)).findFirst()
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "JENIS_TIDAK_DIKENAL",
                        "Jenis data anggota tidak dikenal: " + path));
    }
}
