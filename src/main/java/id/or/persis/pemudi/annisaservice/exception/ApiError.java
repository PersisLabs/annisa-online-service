package id.or.persis.pemudi.annisaservice.exception;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Created by IntelliJ IDEA.
 * Project : Annisa Service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Date: 13/04/21
 * Time: 04.23
 */
@Data
@AllArgsConstructor
public class ApiError {

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd-MM-yyyy hh:mm:ss")
    private LocalDateTime timestamp;

    private HttpStatus status;
    private int statusCode;
    private String message;
    private String data;
    private List<String> errors;

    // Constructor for backward compatibility
    public ApiError(LocalDateTime timestamp, HttpStatus status, String message, String data, List<String> errors) {
        this.timestamp = timestamp;
        this.status = status;
        this.statusCode = status.value();
        this.message = message;
        this.data = data;
        this.errors = errors;
    }
}