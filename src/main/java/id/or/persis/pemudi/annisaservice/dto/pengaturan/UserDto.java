package id.or.persis.pemudi.annisaservice.dto.pengaturan;

import java.util.List;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 23/12/26
 * Time: 03.23
 */
/** Akun login (t_login) beserta data anggota pemiliknya. */
public record UserDto(String id, String npa, String nama, String email, String telepon, String desa, String alamat,
                      String pw, String namaPw, String pd, String namaPd, String pc, String namaPc,
                      String pj, String namaPj, boolean aktivasi, boolean aktif, List<String> roles,
                      /** Nama berkas foto anggota (images/anggota/), null / default.png = foto bawaan. */
                      String foto) {
}
