package id.or.persis.pemudi.annisaservice.service.master;

import id.or.persis.pemudi.annisaservice.dto.master.OtonomDto;
import id.or.persis.pemudi.annisaservice.dto.master.OtonomRequest;
import id.or.persis.pemudi.annisaservice.entity.jamiyyah.Otonom;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.repository.jamiyyah.OtonomRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 22/12/26
 * Time: 05.50
 */
/** Master organisasi otonom; hapus = soft delete (kolom deleted). */
@Service
@RequiredArgsConstructor
@Transactional
public class OtonomService {

    private final OtonomRepository otonomRepository;

    @Transactional(readOnly = true)
    public List<OtonomDto> list() {
        return otonomRepository.findAllByDeletedFalseOrderByIdOtonomAsc().stream().map(OtonomService::toDto).toList();
    }

    public OtonomDto create(OtonomRequest req) {
        String nama = req.nama().trim();
        cekNamaUnik(nama, null);
        Otonom o = new Otonom();
        o.setNamaOtonom(nama);
        return toDto(otonomRepository.save(o));
    }

    public OtonomDto update(int id, OtonomRequest req) {
        Otonom o = ambil(id);
        String nama = req.nama().trim();
        cekNamaUnik(nama, o);
        o.setNamaOtonom(nama);
        return toDto(otonomRepository.save(o));
    }

    public void delete(int id, String oleh) {
        Otonom o = ambil(id);
        o.setDeleted(true);
        o.setDeletedAt(LocalDateTime.now());
        o.setDeletedBy(oleh);
        otonomRepository.save(o);
    }

    private Otonom ambil(int id) {
        return otonomRepository.findByIdOtonomAndDeletedFalse(id)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Otonom tidak ditemukan."));
    }

    private void cekNamaUnik(String nama, Otonom sekarang) {
        boolean sama = sekarang != null && sekarang.getNamaOtonom() != null && sekarang.getNamaOtonom().equalsIgnoreCase(nama);
        if (!sama && otonomRepository.existsByNamaOtonomIgnoreCaseAndDeletedFalse(nama)) {
            throw new BusinessException(HttpStatus.CONFLICT, "DUPLICATE", "Otonom " + nama + " sudah ada.");
        }
    }

    private static OtonomDto toDto(Otonom o) {
        return new OtonomDto(o.getIdOtonom(), o.getNamaOtonom());
    }
}
