package id.or.persis.pemudi.annisaservice.exception;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.BadSqlGrammarException;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.nio.file.AccessDeniedException;
import java.sql.SQLException;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 26/12/26
 * Time: 16.45
 */
class GlobalExceptionTest {

    private final GlobalException handler = new GlobalException();

    private static String pesan(ResponseEntity<Object> r) {
        return String.join(" ", ((ApiError) r.getBody()).getErrors());
    }

    @Test
    void galatSqlTidakMenampilkanQuery() {
        ResponseEntity<Object> r = handler.handleDataAccess(new BadSqlGrammarException("audit",
                "select au.* from t_infaq_audit au", new SQLException("You have an error in your SQL syntax")));
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(pesan(r)).doesNotContain("select", "t_infaq", "SQL").contains("kode");
    }

    @Test
    void galatTakTerdugaTidakMenampilkanPesanInternal() {
        ResponseEntity<Object> r = handler.handleAll(new IllegalStateException("Brevo API menolak (HTTP 401): token=rahasia"));
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(pesan(r)).doesNotContain("Brevo", "rahasia");
    }

    @Test
    void bentrokDataMenjadi409Umum() {
        ResponseEntity<Object> r = handler.handleDataIntegrity(new DuplicateKeyException("Duplicate entry 'x' for key 'uk_npa'"));
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(pesan(r)).doesNotContain("Duplicate", "uk_npa");
    }

    @Test
    void galatS3TanpaPesanMentahAws() {
        ResponseEntity<Object> hilang = handler.handleAmazonException(NoSuchKeyException.builder().message("bucket annisa key x").build());
        assertThat(hilang.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        ResponseEntity<Object> s3 = handler.handleAmazonException(S3Exception.builder().statusCode(403).message("Access Denied bucket annisa").build());
        assertThat(s3.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(pesan(s3)).doesNotContain("bucket");
    }

    @Test
    void aksesBerkasDitolakTanpaPath() {
        ResponseEntity<Object> r = handler.handleAccessDeniedException(new AccessDeniedException("/opt/app/rahasia.txt"));
        assertThat(pesan(r)).doesNotContain("/opt");
    }
}
