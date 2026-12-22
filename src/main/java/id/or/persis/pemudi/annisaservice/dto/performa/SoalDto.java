package id.or.persis.pemudi.annisaservice.dto.performa;

import id.or.persis.pemudi.annisaservice.service.performa.SoalPerforma.Isian;
import id.or.persis.pemudi.annisaservice.service.performa.SoalPerforma.Pilihan;
import id.or.persis.pemudi.annisaservice.service.performa.SoalPerforma.Syarat;

import java.util.List;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 23/12/26
 * Time: 03.45
 */

/** Kuesioner IPJ untuk satu tingkat: kategori berisi soal bernilai, isian bebas, dan poin maksimal. */
public record SoalDto(String tingkat, int maksTotal, List<Kategori> kategori, List<Isian> isian) {

    public record Kategori(String kode, String nama, int maks, List<Soal> soal) {
    }

    public record Soal(String kode, String teks, List<Pilihan> pilihan, Syarat syarat) {
    }
}
