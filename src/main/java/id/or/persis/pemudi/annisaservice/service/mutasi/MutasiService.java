package id.or.persis.pemudi.annisaservice.service.mutasi;

import id.or.persis.pemudi.annisaservice.dto.auth.CakupanWilayah;
import id.or.persis.pemudi.annisaservice.dto.mutasi.MutasiDto;
import id.or.persis.pemudi.annisaservice.dto.mutasi.MutasiRequest;
import id.or.persis.pemudi.annisaservice.entity.anggota.Anggota;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.repository.anggota.AnggotaRepository;
import id.or.persis.pemudi.annisaservice.service.anggota.CakupanAnggota;
import id.or.persis.pemudi.annisaservice.service.auth.CakupanResolver;
import id.or.persis.pemudi.annisaservice.util.Akses;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 22/12/26
 * Time: 06.52
 */

/**
 * Mutasi anggota antar-PC. Mencatat mutasi langsung memindahkan PC anggota (PD & PW ikut PC tujuan, PJ
 * dikosongkan). Menghapus mutasi terakhir mengembalikan anggota ke PC asal bila PC-nya belum berubah lagi.
 * Pengguna hanya melihat/mengelola mutasi yang PC asal atau tujuannya berada dalam cakupannya.
 */
@Service
@Transactional
@RequiredArgsConstructor
public class MutasiService {

    static final String IZIN_BACA = "mutasi.read";
    static final String IZIN_TAMBAH = "mutasi.create";
    static final String IZIN_HAPUS = "mutasi.delete";

    private static final String PILIH = "select m.id_mutasi, a.npa, a.nama_lengkap, m.asal, pa.nama_pc as nama_asal, m.tujuan, "
            + "pt.nama_pc as nama_tujuan, m.tanggal_mutasi, m.path_s3, a.foto from t_anggota_mutasi m "
            + "join t_anggota a on a.id_anggota = m.id_anggota "
            + "left join t_pc pa on pa.kd_pc = m.asal left join t_pd da on da.kd_pd = pa.kd_pd "
            + "left join t_pc pt on pt.kd_pc = m.tujuan left join t_pd dt on dt.kd_pd = pt.kd_pd "
            + "where m.deleted_at is null";

    private static final RowMapper<MutasiDto> BARIS = (rs, i) -> {
        Timestamp t = rs.getTimestamp("tanggal_mutasi");
        return new MutasiDto(rs.getLong("id_mutasi"), rs.getString("npa"), rs.getString("nama_lengkap"),
                rs.getString("asal"), rs.getString("nama_asal"), rs.getString("tujuan"), rs.getString("nama_tujuan"),
                t == null ? null : t.toLocalDateTime().withSecond(0).withNano(0).toString(),
                rs.getString("path_s3") != null && !rs.getString("path_s3").isBlank(), rs.getString("foto"));
    };

    private final JdbcTemplate jdbc;
    private final AnggotaRepository anggotaRepository;
    private final CakupanAnggota cakupanAnggota;

    @Transactional(readOnly = true)
    public Page<MutasiDto> daftar(Jwt jwt, String npa, String asal, String tujuan, Pageable pageable) {
        Akses.wajib(jwt, IZIN_BACA);
        StringBuilder where = new StringBuilder();
        List<Object> isi = new ArrayList<>();
        cakupanSql(cakupanAnggota.dari(jwt), jwt, where, isi);
        if (npa != null && !npa.isBlank()) {
            where.append(" and a.npa like ?");
            isi.add(npa.trim().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%");
        }
        if (asal != null && !asal.isBlank()) {
            where.append(" and m.asal = ?");
            isi.add(asal.trim());
        }
        if (tujuan != null && !tujuan.isBlank()) {
            where.append(" and m.tujuan = ?");
            isi.add(tujuan.trim());
        }
        Long total = jdbc.queryForObject("select count(*) from (" + PILIH + where + ") x", Long.class, isi.toArray());
        List<Object> halaman = new ArrayList<>(isi);
        halaman.add(pageable.getPageSize());
        halaman.add(pageable.getOffset());
        List<MutasiDto> isiHalaman = jdbc.query(PILIH + where + " order by m.tanggal_mutasi desc, m.id_mutasi desc limit ? offset ?",
                BARIS, halaman.toArray());
        return new PageImpl<>(isiHalaman, pageable, total == null ? 0 : total);
    }

    public MutasiDto tambah(Jwt jwt, MutasiRequest req) {
        Akses.wajib(jwt, IZIN_TAMBAH);
        Anggota a = anggotaRepository.findByNpaAndDeletedAtIsNull(req.npa().trim())
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "ANGGOTA_NOT_FOUND", "Data anggota tidak ditemukan."));
        CakupanAnggota.wajibMencakup(cakupanAnggota.dari(jwt), a);
        String asal = a.getPc() == null ? null : a.getPc().getKdPc();
        if (asal == null || asal.isBlank()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "PC_ASAL_KOSONG", "Anggota belum memiliki PC asal.");
        }
        String tujuan = req.tujuan().trim();
        if (tujuan.equalsIgnoreCase(asal)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "PC_SAMA", "PC tujuan sama dengan PC asal.");
        }
        Integer ada = jdbc.queryForObject("select count(*) from t_pc where kd_pc = ?", Integer.class, tujuan);
        if (ada == null || ada == 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "PC_TIDAK_ADA", "PC tujuan tidak ditemukan: " + tujuan);
        }
        LocalDateTime tanggal = tanggal(req.tanggal());
        KeyHolder key = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                    "insert into t_anggota_mutasi (id_anggota, asal, tujuan, tanggal_mutasi) values (?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, a.getId());
            ps.setString(2, asal);
            ps.setString(3, tujuan);
            ps.setTimestamp(4, Timestamp.valueOf(tanggal));
            return ps;
        }, key);
        pindahkan(a.getId(), tujuan, jwt.getSubject());
        long id = Objects.requireNonNull(key.getKey(), "id mutasi").longValue();
        return satu(id);
    }

    public void hapus(Jwt jwt, long id) {
        Akses.wajib(jwt, IZIN_HAPUS);
        List<String[]> r = jdbc.query("select m.id_anggota, m.asal, m.tujuan, a.pc from t_anggota_mutasi m "
                        + "join t_anggota a on a.id_anggota = m.id_anggota where m.id_mutasi = ? and m.deleted_at is null",
                (rs, i) -> new String[]{rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4)}, id);
        if (r.isEmpty()) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "MUTASI_NOT_FOUND", "Data mutasi tidak ditemukan.");
        }
        String idAnggota = r.getFirst()[0];
        String asal = r.getFirst()[1];
        String tujuan = r.getFirst()[2];
        String pcSekarang = r.getFirst()[3];
        CakupanWilayah c = cakupanAnggota.dari(jwt);
        if (!pcDalamCakupan(c, asal) && !pcDalamCakupan(c, tujuan)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "DI_LUAR_CAKUPAN", CakupanAnggota.PESAN_DI_LUAR);
        }
        Long terakhir = jdbc.queryForObject("select id_mutasi from t_anggota_mutasi where id_anggota = ? and deleted_at is null "
                + "order by tanggal_mutasi desc, id_mutasi desc limit 1", Long.class, idAnggota);
        jdbc.update("update t_anggota_mutasi set deleted_at = ? where id_mutasi = ?", Timestamp.valueOf(LocalDateTime.now()), id);
        if (Objects.equals(terakhir, id) && Objects.equals(pcSekarang, tujuan) && asal != null) {
            pindahkan(idAnggota, asal, jwt.getSubject());
        }
    }

    // ------------------------------------------------------------------ bantuan

    private MutasiDto satu(long id) {
        return jdbc.query(PILIH + " and m.id_mutasi = ?", BARIS, id).stream().findFirst()
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "MUTASI_NOT_FOUND", "Data mutasi tidak ditemukan."));
    }

    /** Pindahkan anggota ke PC {@code kdPc}; PD & PW diturunkan dari master, PJ dikosongkan. */
    private void pindahkan(String idAnggota, String kdPc, String oleh) {
        jdbc.update("update t_anggota a join t_pc c on c.kd_pc = ? join t_pd d on d.kd_pd = c.kd_pd "
                + "set a.pc = c.kd_pc, a.pd = d.kd_pd, a.pw = d.kd_pw, a.pj = null, a.updated_by = ?, a.last_updated = ? "
                + "where a.id_anggota = ?", kdPc, oleh, Timestamp.valueOf(LocalDateTime.now()), idAnggota);
    }

    private boolean pcDalamCakupan(CakupanWilayah c, String kdPc) {
        if (kdPc == null) {
            return false;
        }
        String t = c.getTingkat() == null ? CakupanResolver.ANGGOTA : c.getTingkat();
        return switch (t) {
            case CakupanResolver.PP -> true;
            case CakupanResolver.PW -> isi(c.getPw()) && hitung("select count(*) from t_pc c join t_pd d on d.kd_pd = c.kd_pd "
                    + "where c.kd_pc = ? and d.kd_pw = ?", kdPc, c.getPw()) > 0;
            case CakupanResolver.PD -> isi(c.getPd()) && hitung("select count(*) from t_pc where kd_pc = ? and kd_pd = ?",
                    kdPc, c.getPd()) > 0;
            case CakupanResolver.PC -> isi(c.getPc()) && c.getPc().equals(kdPc);
            default -> false;
        };
    }

    private int hitung(String sql, Object... isi) {
        Integer n = jdbc.queryForObject(sql, Integer.class, isi);
        return n == null ? 0 : n;
    }

    /** Filter SQL: mutasi yang PC asal atau tujuannya dalam cakupan; tingkat PJ/anggota hanya melihat miliknya. */
    static void cakupanSql(CakupanWilayah c, Jwt jwt, StringBuilder where, List<Object> isi) {
        String t = c == null || c.getTingkat() == null ? CakupanResolver.ANGGOTA : c.getTingkat();
        switch (t) {
            case CakupanResolver.PP -> {
            }
            case CakupanResolver.PW -> {
                where.append(" and (da.kd_pw = ? or dt.kd_pw = ?)");
                isi.add(kode(c.getPw()));
                isi.add(kode(c.getPw()));
            }
            case CakupanResolver.PD -> {
                where.append(" and (pa.kd_pd = ? or pt.kd_pd = ?)");
                isi.add(kode(c.getPd()));
                isi.add(kode(c.getPd()));
            }
            case CakupanResolver.PC -> {
                where.append(" and (m.asal = ? or m.tujuan = ?)");
                isi.add(kode(c.getPc()));
                isi.add(kode(c.getPc()));
            }
            default -> {
                where.append(" and a.npa = ?");
                isi.add(jwt.getSubject());
            }
        }
    }

    /** Kode kosong tidak boleh mencocokkan apa pun. */
    private static String kode(String s) {
        return isi(s) ? s : "\u0000";
    }

    private static boolean isi(String s) {
        return s != null && !s.isBlank();
    }

    static LocalDateTime tanggal(String s) {
        String v = s.trim();
        try {
            return v.length() <= 10 ? LocalDate.parse(v).atStartOfDay() : LocalDateTime.parse(v.length() > 16 ? v.substring(0, 16) : v);
        } catch (DateTimeParseException e) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "TANGGAL_TIDAK_VALID",
                    "Tanggal mutasi harus yyyy-MM-dd atau yyyy-MM-ddTHH:mm.");
        }
    }
}
