package id.or.persis.pemudi.annisaservice.dto.dashboard;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;
import java.util.Map;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 23/12/26
 * Time: 03.10
 */
@Schema(description = "Ringkasan dashboard dalam cakupan wilayah user yang login")
public record DashboardDto(
        @Schema(description = "PP, PW, PD, PC, PJ atau ANGGOTA") String tingkat,
        Ringkasan ringkasan,
        Pengaderan pengaderan,
        List<Struktur> struktur,
        List<Tahunan> anggotaBaruPerTahun,
        List<Tahunan> pertumbuhanAnggotaAktif,
        List<HeregistrasiPc> heregistrasiPerPc,
        @Schema(description = "usia, pendidikan, marital, darah, jenis, status, orangtua") Map<String, List<Item>> statistik) {

    public record Ringkasan(long anggotaAktif, long sudahHeregistrasi, long userTeregistrasi,
                            int tahunIni, long anggotaBaruTahunIni, long anggotaBaruTahunLalu) {
    }

    public record Pengaderan(long praMaruf, long maruf, long pkp, long tam, long belumDiisi) {
    }

    public record Struktur(String tingkat, long monografi, long performa) {
    }

    /** {@code total} hanya diisi untuk pertumbuhan anggota aktif (kumulatif). */
    public record Tahunan(String tahun, long baru, Long total) {
    }

    public record HeregistrasiPc(String kdPc, String pc, String pd, String pw, long jumlah, long sudah) {
    }

    public record Item(String label, long value, boolean kosong) {
    }
}
