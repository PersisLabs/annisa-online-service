package id.or.persis.pemudi.annisaservice.service.pengaturan;

import id.or.persis.pemudi.annisaservice.dto.pengaturan.ModulPermission;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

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
/** Daftar modul & aksi dari config/permissions.php aplikasi lama, ditambah modul yang hanya dipakai di route. */
public final class KatalogPermission {

    private static final List<String> CRUD = List.of("create", "read", "update", "delete");
    private static final List<String> SETUJUI = List.of("read", "update", "delete", "approve");

    public static final List<ModulPermission> MODUL = List.of(
            new ModulPermission("dashboard", List.of("read")),
            new ModulPermission("caang", List.of("read", "update", "delete", "export")),
            new ModulPermission("pkp1", SETUJUI),
            new ModulPermission("pkp2", SETUJUI),
            new ModulPermission("tot", SETUJUI),
            new ModulPermission("muhadloroh", SETUJUI),
            new ModulPermission("rekapmuhadloroh", SETUJUI),
            new ModulPermission("herregistrasi", List.of("read", "approve", "setstatus")),
            new ModulPermission("rekapcaang", List.of("read", "approve", "setstatus")),
            new ModulPermission("anggota", List.of("create", "read_pj", "read_pc", "read_pd", "read_pw", "read_all",
                    "update_pj", "update_pc", "update_pd", "update_pw", "update_all", "delete")),
            new ModulPermission("mutasi", CRUD),
            new ModulPermission("otonom", CRUD),
            new ModulPermission("jamiyyah", CRUD),
            new ModulPermission("role", List.of("read", "create", "update", "delete", "assignment")),
            new ModulPermission("permission", List.of("read", "update", "delete")),
            new ModulPermission("users", CRUD),
            new ModulPermission("masterpj", CRUD),
            new ModulPermission("masterpc", CRUD),
            new ModulPermission("masterpd", CRUD),
            new ModulPermission("masterpw", CRUD),
            new ModulPermission("monografipw", CRUD),
            new ModulPermission("monografipd", CRUD),
            new ModulPermission("monografipc", CRUD),
            new ModulPermission("monografipj", CRUD),
            new ModulPermission("indexperformapw", CRUD),
            new ModulPermission("indexperformapd", CRUD),
            new ModulPermission("indexperformapc", CRUD),
            new ModulPermission("indexperformapj", CRUD),
            new ModulPermission("muktamar13", List.of("create", "read", "delete", "checkin", "suara")),
            new ModulPermission("seminar", CRUD),
            new ModulPermission("talkshow", CRUD),
            new ModulPermission("funwalk", CRUD),
            new ModulPermission("infaq", List.of("read", "create", "verify", "cancel", "report", "tarif")));

    public static final Set<String> SEMUA = MODUL.stream()
            .flatMap(m -> m.aksi().stream().map(a -> m.modul() + "." + a))
            .collect(Collectors.toUnmodifiableSet());

    private KatalogPermission() {
    }
}
