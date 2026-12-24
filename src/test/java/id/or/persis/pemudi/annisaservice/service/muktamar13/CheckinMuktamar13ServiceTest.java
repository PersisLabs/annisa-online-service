package id.or.persis.pemudi.annisaservice.service.muktamar13;

import id.or.persis.pemudi.annisaservice.dto.muktamar13.AcaraMuktamar13Dto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.security.oauth2.jwt.Jwt;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
@ExtendWith(MockitoExtension.class)
class CheckinMuktamar13ServiceTest {

    @Mock
    JdbcTemplate jdbc;

    CheckinMuktamar13Service service;

    static final Jwt PETUGAS = Jwt.withTokenValue("t").header("alg", "HS256").subject("21.0100")
            .claim("roles", List.of("admin_pp")).claim("permissions", List.of("muktamar13.checkin", "muktamar13.read", "muktamar13.delete")).build();
    static final Jwt ANGGOTA = Jwt.withTokenValue("t").header("alg", "HS256").subject("21.0101")
            .claim("roles", List.of("anggota")).claim("permissions", List.of()).build();

    @BeforeEach
    void setUp() {
        service = new CheckinMuktamar13Service(jdbc);
    }

    static Map<String, Object> baris(Object... kv) {
        Map<String, Object> m = new HashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put((String) kv[i], kv[i + 1]);
        }
        return m;
    }

    @SuppressWarnings("unchecked")
    void acaraAktif(long id, String nama, String komisi) {
        when(jdbc.query(contains("where aktif = 1"), any(RowMapper.class)))
                .thenReturn(List.of(new CheckinMuktamar13Service.AcaraData(id, nama, null, null, komisi, true, null)));
    }

    @Test
    void waktuAcaraJamDindingWib() {
        // Jam dinding WIB disimpan apa adanya (sama dengan aplikasi lama).
        assertThat(CheckinMuktamar13Service.keWib("2026-12-20 15:00:00")).isEqualTo("2026-12-20T15:00");
        assertThat(CheckinMuktamar13Service.keDb("2026-12-20T08:30")).isEqualTo("2026-12-20 08:30:00");
        assertThat(CheckinMuktamar13Service.keDb(" ")).isNull();
        assertThatThrownBy(() -> CheckinMuktamar13Service.keDb("20 Desember")).hasMessageContaining("Waktu mulai tidak valid.");
    }

    @Test
    void ringkasanTeksSamaDenganAplikasiLama() {
        var peserta = new CheckinMuktamar13Service.Pendaftar(CheckinMuktamar13Service.Kelompok.PESERTA, baris("id", 1L, "status", "peserta",
                "npa", "21.0001", "nama_lengkap", "SITI CONTOH", "komisi", "A", "utusan", "PC", "nama_pc", "Banjaran", "kode_tiket", "PSABCDEF"));
        var r = CheckinMuktamar13Service.ringkas(peserta, null);
        assertThat(r.jenis()).isEqualTo("Peserta");
        assertThat(r.identitas()).isEqualTo("21.0001");
        assertThat(r.keterangan()).isEqualTo("Komisi A - Qanun Asasi & Qanun Dakhili (QA-QD) · Utusan PC Banjaran");

        var panitia = new CheckinMuktamar13Service.Pendaftar(CheckinMuktamar13Service.Kelompok.PANITIA, baris("id", 2L, "kategori", "NON_PEMUDI",
                "hak_suara", 1, "bagian", "ACARA", "nama_lengkap", "RINA CONTOH", "kode_tiket", "PTABCDEF", "npa_niat", "NIAT-1"));
        var rp = CheckinMuktamar13Service.ringkas(panitia, null);
        assertThat(rp.keterangan()).isEqualTo("Hak suara · Non-Pemudi · Acara");
        assertThat(rp.identitas()).isEqualTo("PTABCDEF");

        var lhk = new CheckinMuktamar13Service.Pendaftar(CheckinMuktamar13Service.Kelompok.TASYKIL_LHK, baris("id", 3L, "kategori", "ALUMNI",
                "nama_lhk", "HIPPI", "amanah", "Bendahara", "nama_lengkap", "DEWI CONTOH", "kode_tiket", "LHABCDEF"));
        assertThat(CheckinMuktamar13Service.ringkas(lhk, null).keterangan()).isEqualTo("Alumni Pemudi · HIPPI · Bendahara");

        var gembira = new CheckinMuktamar13Service.Pendaftar(CheckinMuktamar13Service.Kelompok.PENGGEMBIRA, baris("id", 4L, "kategori", "ANGGOTA",
                "nama_pc", "Banjaran", "nama_pw", "Jawa Barat", "nama_lengkap", "ANI CONTOH", "kode_tiket", "PGABCDEF",
                "checked_in_at", Timestamp.from(Instant.parse("2026-12-20T01:00:00Z"))));
        var rg = CheckinMuktamar13Service.ringkas(gembira, null);
        assertThat(rg.keterangan()).isEqualTo("Anggota · Banjaran · Jawa Barat");
        assertThat(rg.waktu()).isEqualTo("2026-12-20T01:00:00Z");
    }

    @Test
    void hanyaPetugasCheckin() {
        assertThatThrownBy(() -> service.checkin(ANGGOTA, new AcaraMuktamar13Dto.Checkin("PSABCDEF", null))).hasMessageContaining("tidak memiliki akses");
        assertThatThrownBy(() -> service.checkin(PETUGAS, new AcaraMuktamar13Dto.Checkin(" ", null))).hasMessageContaining("Masukkan kode tiket atau NPA.");
    }

    @Test
    void kodeTidakDikenalTidakDitemukan() {
        when(jdbc.queryForList(anyString(), eq("99.9999"))).thenReturn(List.of());
        var h = service.checkin(PETUGAS, new AcaraMuktamar13Dto.Checkin("99.9999", null));
        assertThat(h.status()).isEqualTo("tidak_ditemukan");
        assertThat(h.kode()).isEqualTo("99.9999");
    }

    @Test
    void acaraNonaktifDitolak() {
        when(jdbc.query(contains("where aktif = 1"), org.mockito.ArgumentMatchers.<RowMapper<Object>>any())).thenReturn(List.of());
        assertThatThrownBy(() -> service.checkin(PETUGAS, new AcaraMuktamar13Dto.Checkin("PSABCDEF", 9L)))
                .hasMessageContaining("Acara tidak ditemukan atau sudah dinonaktifkan.");
    }

    @Test
    void penggembiraBukanPesertaAcaraDanPesertaBedaKomisi() {
        acaraAktif(2, "Sidang Komisi B", "B");
        when(jdbc.queryForList(contains("from t_muktamar13_penggembira where kode_tiket = ?"), eq("PGABCDEF")))
                .thenReturn(List.of(baris("id", 5L, "kategori", "SIMPATISAN", "nama_lengkap", "TAMU CONTOH", "kode_tiket", "PGABCDEF")));
        var h = service.checkin(PETUGAS, new AcaraMuktamar13Dto.Checkin("pgabcdef", 2L));
        assertThat(h.status()).isEqualTo("bukan_peserta");
        assertThat(h.acara()).isEqualTo("Sidang Komisi B");

        when(jdbc.queryForList(contains("from t_muktamar13_peserta where kode_tiket = ?"), eq("PSABCDEF")))
                .thenReturn(List.of(baris("id", 6L, "status", "peserta", "komisi", "A", "npa", "21.0001", "nama_lengkap", "SITI CONTOH")));
        var b = service.checkin(PETUGAS, new AcaraMuktamar13Dto.Checkin("PSABCDEF", 2L));
        assertThat(b.status()).isEqualTo("beda_komisi");
        assertThat(b.komisiAcara()).isEqualTo("B");
        verify(jdbc, never()).update(startsWith("insert into t_muktamar13_kehadiran"), any(Object[].class));
    }

    @Test
    void checkinUmumPertamaBerhasilLaluSudah() {
        Map<String, Object> belum = baris("id", 7L, "kategori", "OTONOM", "delegasi", "PERSISTRI", "nama_lengkap", "TAMU", "kode_tiket", "UDABCDEF");
        Map<String, Object> sudah = new HashMap<>(belum);
        sudah.put("checked_in_at", Timestamp.from(Instant.parse("2026-12-20T02:00:00Z")));
        when(jdbc.queryForList(contains("from t_muktamar13_undangan where kode_tiket = ?"), eq("UDABCDEF"))).thenReturn(List.of(belum), List.of(sudah));
        when(jdbc.queryForList(contains("from t_muktamar13_undangan where id = ?"), eq(7L))).thenReturn(List.of(sudah));
        var h = service.checkin(PETUGAS, new AcaraMuktamar13Dto.Checkin("UDABCDEF", null));
        assertThat(h.status()).isEqualTo("berhasil");
        assertThat(h.keterangan()).isEqualTo("Otonom · PERSISTRI");
        verify(jdbc).update(startsWith("update t_muktamar13_undangan set checked_in_at = now()"), eq("21.0100"), eq(7L));
        assertThat(service.checkin(PETUGAS, new AcaraMuktamar13Dto.Checkin("UDABCDEF", null)).status()).isEqualTo("sudah");
    }

    @Test
    @SuppressWarnings("unchecked")
    void acaraBerkehadiranTidakBisaDihapus() {
        when(jdbc.query(contains("where id = ?"), any(RowMapper.class), eq(1L)))
                .thenReturn(List.of(new CheckinMuktamar13Service.AcaraData(1, "Pleno 1", null, null, null, true, null)));
        when(jdbc.queryForObject(contains("from t_muktamar13_kehadiran where acara_id = ?"), eq(Integer.class), eq(1L))).thenReturn(3);
        assertThatThrownBy(() -> service.hapusAcara(PETUGAS, 1)).hasMessageContaining("sudah punya data kehadiran");
        assertThatThrownBy(() -> service.simpanAcara(PETUGAS, null, new AcaraMuktamar13Dto.SimpanAcara(" ", null, null, null, null)))
                .hasMessageContaining("Nama acara wajib diisi.");
        assertThatThrownBy(() -> service.simpanAcara(PETUGAS, null, new AcaraMuktamar13Dto.SimpanAcara("Sidang", null, null, "D", null)))
                .hasMessageContaining("Komisi tidak valid.");
    }
}
