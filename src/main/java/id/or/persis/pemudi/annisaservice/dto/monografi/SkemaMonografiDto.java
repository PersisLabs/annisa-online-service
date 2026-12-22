package id.or.persis.pemudi.annisaservice.dto.monografi;

import id.or.persis.pemudi.annisaservice.service.monografi.SkemaMonografi.Bagian;
import id.or.persis.pemudi.annisaservice.service.monografi.SkemaMonografi.Kolom;

import java.util.List;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 23/12/26
 * Time: 04.41
 */
public record SkemaMonografiDto(String tingkat, List<Bagian> bagian, List<Kolom> kolom) {
}
