package id.or.persis.pemudi.annisaservice.service.master;

import id.or.persis.pemudi.annisaservice.dto.master.OtonomDto;
import id.or.persis.pemudi.annisaservice.dto.master.OtonomRequest;
import id.or.persis.pemudi.annisaservice.entity.jamiyyah.Otonom;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.repository.jamiyyah.OtonomRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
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
 * Time: 06.10
 */
class OtonomServiceTest {

    private OtonomRepository repo;
    private OtonomService service;

    private static Otonom otonom(int id, String nama) {
        Otonom o = new Otonom();
        o.setIdOtonom(id);
        o.setNamaOtonom(nama);
        return o;
    }

    @BeforeEach
    void setUp() {
        repo = mock(OtonomRepository.class);
        service = new OtonomService(repo);
        when(repo.save(any(Otonom.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void daftarHanyaYangBelumDihapus() {
        when(repo.findAllByDeletedFalseOrderByIdOtonomAsc()).thenReturn(List.of(otonom(4, "Pemudi Persis")));
        assertThat(service.list()).containsExactly(new OtonomDto(4, "Pemudi Persis"));
    }

    @Test
    void tambahNamaKembar409() {
        when(repo.existsByNamaOtonomIgnoreCaseAndDeletedFalse("persis")).thenReturn(true);
        assertThatThrownBy(() -> service.create(new OtonomRequest(" persis ")))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).getHttpStatus()).isEqualTo(HttpStatus.CONFLICT));
        verify(repo, never()).save(any());
    }

    @Test
    void ubahDenganNamaSamaTetapBoleh() {
        Otonom o = otonom(1, "Persis");
        when(repo.findByIdOtonomAndDeletedFalse(1)).thenReturn(Optional.of(o));
        when(repo.existsByNamaOtonomIgnoreCaseAndDeletedFalse("PERSIS")).thenReturn(true);
        assertThat(service.update(1, new OtonomRequest("PERSIS")).nama()).isEqualTo("PERSIS");
    }

    @Test
    void hapusMenandaiDeleted() {
        Otonom o = otonom(9, "Brigade Persis");
        when(repo.findByIdOtonomAndDeletedFalse(9)).thenReturn(Optional.of(o));
        service.delete(9, "21.0002");
        assertThat(o.isDeleted()).isTrue();
        assertThat(o.getDeletedBy()).isEqualTo("21.0002");
        assertThat(o.getDeletedAt()).isNotNull();
    }

    @Test
    void tidakAda404() {
        when(repo.findByIdOtonomAndDeletedFalse(99)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.delete(99, "x"))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).getHttpStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }
}
