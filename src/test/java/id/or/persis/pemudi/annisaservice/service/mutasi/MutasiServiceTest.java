package id.or.persis.pemudi.annisaservice.service.mutasi;

import id.or.persis.pemudi.annisaservice.dto.auth.CakupanWilayah;
import id.or.persis.pemudi.annisaservice.dto.mutasi.MutasiRequest;
import id.or.persis.pemudi.annisaservice.entity.anggota.Anggota;
import id.or.persis.pemudi.annisaservice.entity.jamiyyah.Cabang;
import id.or.persis.pemudi.annisaservice.entity.jamiyyah.Daerah;
import id.or.persis.pemudi.annisaservice.entity.jamiyyah.Wilayah;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.repository.anggota.AnggotaRepository;
import id.or.persis.pemudi.annisaservice.service.anggota.CakupanAnggota;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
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
 * Date: 22/12/26
 * Time: 06.52
 */
@ExtendWith(MockitoExtension.class)
class MutasiServiceTest {

    @Mock
    JdbcTemplate jdbc;
    @Mock
    AnggotaRepository repo;
    @Mock
    CakupanAnggota cakupan;
    @Mock
    id.or.persis.pemudi.annisaservice.service.anggota.StorageService storage;
    @Mock
    id.or.persis.pemudi.annisaservice.service.mail.MailService mailService;
    @Mock
    id.or.persis.pemudi.annisaservice.service.whatsapp.WhatsAppService whatsAppService;
    @InjectMocks
    MutasiService service;

    private static final CakupanWilayah PC002 = CakupanWilayah.builder().tingkat("PC").pw("PW001").pd("PD001").pc("PC002").build();

    private static Jwt jwt(List<String> permissions) {
        return Jwt.withTokenValue("t").header("alg", "HS256").subject("21.0002")
                .claim("roles", List.of("admin_pc")).claim("permissions", permissions).build();
    }

    private static Anggota anggota(String pc) {
        Anggota a = new Anggota();
        a.setId("ID-1");
        a.setNpa("21.0101");
        a.setPw(Wilayah.builder().kdPw("PW001").build());
        a.setPd(Daerah.builder().kdPd("PD001").kdPw("PW001").build());
        a.setPc(Cabang.builder().kdPc(pc).kdPd("PD001").build());
        return a;
    }

    @Test
    void tanpaPermissionDitolak() {
        assertThatThrownBy(() -> service.tambah(jwt(List.of("anggota.read_pc")), new MutasiRequest("21.0101", "PC003", "2026-12-01")))
                .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getHttpStatus()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    void anggotaDiLuarCakupanDitolak() {
        when(repo.findByNpaAndDeletedAtIsNull("21.0101")).thenReturn(Optional.of(anggota("PC009")));
        when(cakupan.dari(any())).thenReturn(PC002);
        assertThatThrownBy(() -> service.tambah(jwt(List.of("mutasi.create")), new MutasiRequest("21.0101", "PC003", "2026-12-01")))
                .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getHttpStatus()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    void tujuanSamaDenganAsalDitolak() {
        when(repo.findByNpaAndDeletedAtIsNull("21.0101")).thenReturn(Optional.of(anggota("PC002")));
        when(cakupan.dari(any())).thenReturn(PC002);
        assertThatThrownBy(() -> service.tambah(jwt(List.of("mutasi.create")), new MutasiRequest("21.0101", "PC002", "2026-12-01")))
                .hasMessageContaining("PC tujuan sama dengan PC asal");
    }

    @Test
    void tujuanTidakAdaDitolak() {
        when(repo.findByNpaAndDeletedAtIsNull("21.0101")).thenReturn(Optional.of(anggota("PC002")));
        when(cakupan.dari(any())).thenReturn(PC002);
        when(jdbc.queryForObject(eq("select count(*) from t_pc where kd_pc = ?"), eq(Integer.class), any(Object[].class))).thenReturn(0);
        assertThatThrownBy(() -> service.tambah(jwt(List.of("mutasi.create")), new MutasiRequest("21.0101", "ZZ999", "2026-12-01")))
                .hasMessageContaining("PC tujuan tidak ditemukan");
        verify(jdbc, never()).update(anyString(), any(Object[].class));
    }

    @Test
    void hapusDiLuarCakupanDitolak() {
        when(jdbc.query(anyString(), any(org.springframework.jdbc.core.RowMapper.class), eq(7L)))
                .thenReturn(List.<Object>of((Object) new String[]{"ID-1", "PC008", "PC009", "PC009"}));
        when(cakupan.dari(any())).thenReturn(PC002);
        assertThatThrownBy(() -> service.hapus(jwt(List.of("mutasi.delete")), 7L))
                .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getHttpStatus()).isEqualTo(HttpStatus.FORBIDDEN));
        verify(jdbc, never()).update(anyString(), any(Object[].class));
    }

    @Test
    void cakupanPcMemfilterAsalAtauTujuan() {
        StringBuilder w = new StringBuilder();
        List<Object> isi = new ArrayList<>();
        MutasiService.cakupanSql(PC002, jwt(List.of()), w, isi);
        assertThat(w.toString()).isEqualTo(" and (m.asal = ? or m.tujuan = ?)");
        assertThat(isi).containsExactly("PC002", "PC002");

        w.setLength(0);
        isi.clear();
        MutasiService.cakupanSql(CakupanWilayah.builder().tingkat("PW").pw("").build(), jwt(List.of()), w, isi);
        assertThat(isi).doesNotContain("");
    }

    @Test
    void formatTanggal() {
        assertThat(MutasiService.tanggal("2026-12-01")).isEqualTo(LocalDateTime.of(2026, 12, 1, 0, 0));
        assertThat(MutasiService.tanggal("2026-12-01T08:30")).isEqualTo(LocalDateTime.of(2026, 12, 1, 8, 30));
        assertThatThrownBy(() -> MutasiService.tanggal("01-12-2026")).hasMessageContaining("Tanggal mutasi harus");
    }

    private static final CakupanWilayah PP = CakupanWilayah.builder().tingkat("PP").build();

    private void baris(long id, String... kolom) {
        when(jdbc.query(org.mockito.ArgumentMatchers.contains("m.path_s3, a.npa"), any(org.springframework.jdbc.core.RowMapper.class), eq(id)))
                .thenReturn(List.<Object>of((Object) kolom));
    }

    @Test
    void ubahMutasiTerakhirMemindahkanAnggotaKeTujuanBaru() {
        baris(7L, "ID-1", "PC001", "PC002", "PC002", "Fulanah", null, "21.0101");
        when(cakupan.dari(any())).thenReturn(PP);
        when(jdbc.queryForObject(eq("select count(*) from t_pc where kd_pc = ?"), eq(Integer.class), any(Object[].class))).thenReturn(1);
        when(jdbc.queryForObject(org.mockito.ArgumentMatchers.contains("order by tanggal_mutasi desc"), eq(Long.class), eq("ID-1"))).thenReturn(7L);
        when(jdbc.query(org.mockito.ArgumentMatchers.contains("and m.id_mutasi = ?"), any(org.springframework.jdbc.core.RowMapper.class), eq(7L)))
                .thenReturn(List.of());

        assertThatThrownBy(() -> service.ubah(jwt(List.of("mutasi.update")), 7L,
                new id.or.persis.pemudi.annisaservice.dto.mutasi.UbahMutasiRequest("PC003", "2026-12-20")))
                .hasMessageContaining("tidak ditemukan"); // satu() memakai mock kosong; yang diuji efek sampingnya
        verify(jdbc).update(org.mockito.ArgumentMatchers.contains("update t_anggota_mutasi set tujuan = ?"), eq("PC003"), any(), eq(7L));
        verify(jdbc).update(org.mockito.ArgumentMatchers.contains("update t_anggota a join t_pc c"), eq("PC003"), eq("21.0002"), any(), eq("ID-1"));
    }

    @Test
    void unggahDokumenBukanPdfDocDitolakDanPdfMenggantiYangLama() {
        baris(8L, "ID-1", "PC001", "PC002", "PC002", "Fulanah Uji", "LAMA.pdf", "21.0101");
        when(cakupan.dari(any())).thenReturn(PP);
        var palsu = new org.springframework.mock.web.MockMultipartFile("file", "surat.pdf", "application/pdf", "bukan pdf".getBytes());
        assertThatThrownBy(() -> service.unggahDokumen(jwt(List.of("mutasi.update")), 8L, palsu)).hasMessageContaining("PDF, DOC, atau DOCX");

        when(jdbc.query(org.mockito.ArgumentMatchers.contains("and m.id_mutasi = ?"), any(org.springframework.jdbc.core.RowMapper.class), eq(8L)))
                .thenReturn(List.of());
        var pdf = new org.springframework.mock.web.MockMultipartFile("file", "Surat.PDF", "application/pdf", "%PDF-1.4 isi".getBytes());
        assertThatThrownBy(() -> service.unggahDokumen(jwt(List.of("mutasi.update")), 8L, pdf)).hasMessageContaining("tidak ditemukan");
        verify(storage).simpan(org.mockito.ArgumentMatchers.startsWith("mutasi/FULANAH_UJI_"), any(), eq("application/pdf"));
        verify(storage).deleteFile("mutasi/LAMA.pdf");
    }

    @Test
    void namaDokumenDanTeksNotifikasiSepertiLaravel() {
        assertThat(MutasiService.namaDokumen("Fulanah Uji", LocalDateTime.of(2026, 12, 25, 6, 16, 0), "pdf"))
                .isEqualTo("FULANAH_UJI_25DEC2026_061600.pdf");
        assertThat(MutasiService.tampilTanggal("2026-12-01T09:30")).isEqualTo("01-12-2026 09:30");
        assertThat(MutasiService.pesanWa("Fulanah", "21.0101", "PC001 - Asal", "PC002 - Tujuan", "01-12-2026 09:30"))
                .contains("*Pemberitahuan Mutasi Keanggotaan*", "PC Asal:* PC001 - Asal", "PC Tujuan:* PC002 - Tujuan");
    }

    @Test
    void notifikasiDikirimKeEmailDanWhatsAppGagalEmailTidakMenghentikanWa() {
        var m = new id.or.persis.pemudi.annisaservice.dto.mutasi.MutasiDto(1L, "21.0101", "Fulanah", "PC001", "Asal", "PC002",
                "Tujuan", "2026-12-01T09:30", false, null, null);
        org.mockito.Mockito.doThrow(new RuntimeException("smtp")).when(mailService).sendHtmlEmail(any(), any(), any());

        service.kirimNotifikasi("f@contoh.test", "081200000000", m);

        verify(mailService).sendHtmlEmail(eq("f@contoh.test"), eq("Pemberitahuan Mutasi Keanggotaan — Pemudi Persis"),
                org.mockito.ArgumentMatchers.contains("PC002 - Tujuan"));
        verify(whatsAppService).sendWelcomeNotification(eq("081200000000"), org.mockito.ArgumentMatchers.contains("01-12-2026 09:30"));
    }
}
