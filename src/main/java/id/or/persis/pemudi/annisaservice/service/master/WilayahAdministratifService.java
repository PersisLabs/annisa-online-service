package id.or.persis.pemudi.annisaservice.service.master;

import id.or.persis.pemudi.annisaservice.dto.master.OpsiDto;
import id.or.persis.pemudi.annisaservice.repository.jamiyyah.DesaRepository;
import id.or.persis.pemudi.annisaservice.repository.jamiyyah.KabupatenRepository;
import id.or.persis.pemudi.annisaservice.repository.jamiyyah.KecamatanRepository;
import id.or.persis.pemudi.annisaservice.repository.jamiyyah.ProvinsiRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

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
/** Dropdown wilayah administratif bertingkat (pengganti /provinces, /regencies, /districts, /village). */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WilayahAdministratifService {

    private final ProvinsiRepository provinsiRepository;
    private final KabupatenRepository kabupatenRepository;
    private final KecamatanRepository kecamatanRepository;
    private final DesaRepository desaRepository;

    public List<OpsiDto> provinsi() {
        return provinsiRepository.opsi();
    }

    public List<OpsiDto> kabupaten(String provinsiId) {
        return StringUtils.hasText(provinsiId) ? kabupatenRepository.opsiByProvinsi(provinsiId.trim()) : List.of();
    }

    public List<OpsiDto> kecamatan(String kabupatenId) {
        return StringUtils.hasText(kabupatenId) ? kecamatanRepository.opsiByKabupaten(kabupatenId.trim()) : List.of();
    }

    public List<OpsiDto> desa(String kecamatanId) {
        return StringUtils.hasText(kecamatanId) ? desaRepository.opsiByKecamatan(kecamatanId.trim()) : List.of();
    }
}
