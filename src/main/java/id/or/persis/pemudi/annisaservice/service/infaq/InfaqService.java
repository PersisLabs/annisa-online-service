package id.or.persis.pemudi.annisaservice.service.infaq;

import id.or.persis.pemudi.annisaservice.constant.GlobalMessage;
import id.or.persis.pemudi.annisaservice.dto.infaq.JedaInfaqDto;
import id.or.persis.pemudi.annisaservice.dto.infaq.KewajibanInfaqDto;
import id.or.persis.pemudi.annisaservice.dto.infaq.TarifInfaqDto;
import id.or.persis.pemudi.annisaservice.entity.anggota.Anggota;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.repository.anggota.AnggotaRepository;
import id.or.persis.pemudi.annisaservice.service.anggota.CakupanAnggota;
import id.or.persis.pemudi.annisaservice.util.Akses;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Date;
import java.time.LocalDate;
import java.time.YearMonth;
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
/** Baca tarif dan kewajiban infaq anggota (tahap 1: belum memperhitungkan pembayaran). */
@Service
@RequiredArgsConstructor
public class InfaqService {

    static final String IZIN_BACA = "infaq.read";
    static final int MAKS_PRATINJAU_BULAN = 12;

    private final JdbcTemplate jdbc;
    private final AnggotaRepository anggotaRepository;
    private final CakupanAnggota cakupanAnggota;

    /** Tarif terbuka untuk semua pengguna yang login (anggota perlu tahu besaran infaqnya). */
    @Transactional(readOnly = true)
    public List<TarifInfaqDto> tarif() {
        return jdbc.query("select id, nominal, berlaku_mulai, keterangan from t_infaq_tarif order by berlaku_mulai",
                (rs, i) -> new TarifInfaqDto(rs.getLong("id"), rs.getLong("nominal"),
                        rs.getDate("berlaku_mulai").toLocalDate(), rs.getString("keterangan")));
    }

    /**
     * Kewajiban per bulan sampai bulan {@code sampai} (default bulan berjalan, paling jauh 12 bulan ke depan).
     * Anggota boleh melihat miliknya sendiri; selain itu butuh {@code infaq.read} dan data dalam cakupan wilayah.
     */
    @Transactional(readOnly = true)
    public KewajibanInfaqDto kewajiban(Jwt jwt, String npa, YearMonth sampai) {
        Anggota a = anggotaRepository.findByNpaAndDeletedAtIsNull(npa)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, GlobalMessage.ANGGOTA_NOT_FOUND.code,
                        "Data anggota tidak ditemukan."));
        if (!a.getNpa().equalsIgnoreCase(jwt.getSubject())) {
            Akses.wajib(jwt, IZIN_BACA);
            CakupanAnggota.wajibMencakup(cakupanAnggota.dari(jwt), a);
        }
        YearMonth bulanIni = AturanInfaq.bulanIni();
        YearMonth batas = sampai == null ? bulanIni : sampai;
        if (batas.isAfter(bulanIni.plusMonths(MAKS_PRATINJAU_BULAN))) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "PERIODE_TIDAK_VALID",
                    "Pratinjau kewajiban paling jauh " + MAKS_PRATINJAU_BULAN + " bulan ke depan.");
        }
        LocalDate mulai = a.getTanggalMulaiInfaq() != null ? a.getTanggalMulaiInfaq() : AturanInfaq.tanggalMulai(a.getRegDate());

        List<JedaInfaqDto> jeda = jdbc.query(
                "select id, mulai, selesai, alasan from t_infaq_jeda where id_anggota = ? order by mulai, id",
                (rs, i) -> new JedaInfaqDto(rs.getLong("id"), rs.getDate("mulai").toLocalDate(),
                        tanggal(rs.getDate("selesai")), rs.getString("alasan")),
                a.getId());
        List<KalkulatorInfaq.Tarif> tarif = tarif().stream()
                .map(t -> new KalkulatorInfaq.Tarif(YearMonth.from(t.berlakuMulai()), t.nominal())).toList();
        List<KalkulatorInfaq.Bulan> bulan = KalkulatorInfaq.kewajiban(YearMonth.from(mulai), batas,
                jeda.stream().map(j -> new KalkulatorInfaq.Jeda(KalkulatorInfaq.bulan(j.mulai()), KalkulatorInfaq.bulan(j.selesai()))).toList(),
                tarif);

        return new KewajibanInfaqDto(a.getNpa(), a.getNama(),
                a.getStatusAktif() == null ? "" : a.getStatusAktif().name(), AturanInfaq.wajib(a.getStatusAktif()),
                mulai, batas.toString(), jeda,
                bulan.stream().map(b -> new KewajibanInfaqDto.Bulan(b.periode().toString(), b.nominal())).toList(),
                bulan.size(), KalkulatorInfaq.total(bulan));
    }

    private static LocalDate tanggal(Date d) {
        return d == null ? null : d.toLocalDate();
    }
}
