package id.or.persis.pemudi.annisaservice.controller;

import id.or.persis.pemudi.annisaservice.dto.anggota.AnggotaDto;
import id.or.persis.pemudi.annisaservice.dto.anggota.AnggotaRequestDto;
import id.or.persis.pemudi.annisaservice.dto.anggota.BaseImageDto;
import id.or.persis.pemudi.annisaservice.dto.anggota.CheckAnggotaDto;
import id.or.persis.pemudi.annisaservice.entity.anggota.enumerations.GolDarah;
import id.or.persis.pemudi.annisaservice.entity.anggota.enumerations.StatusAktif;
import id.or.persis.pemudi.annisaservice.exception.BaseResponse;
import id.or.persis.pemudi.annisaservice.request.CheckAnggotaRequest;
import id.or.persis.pemudi.annisaservice.request.SendEmailAnggotaRequest;
import id.or.persis.pemudi.annisaservice.service.anggota.AnggotaService;
import id.or.persis.pemudi.annisaservice.service.anggota.CsvExportService;
import id.or.persis.pemudi.annisaservice.service.anggota.ExcelExportService;
import id.or.persis.pemudi.annisaservice.service.anggota.StatusMerital;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.security.Principal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * REST API Controller for Anggota (Member) Management
 * <p>
 * Created by IntelliJ IDEA.
 * Project : Annisa Service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Date: 09/10/25
 * Time: 15.15
 */
@Log4j2
@RestController
@RequestMapping("/api/v1/anggota")
@RequiredArgsConstructor
@Tag(name = "Anggota", description = "Anggota Management API - Create, Read, Update member information")
@SecurityRequirement(name = "Bearer Authentication")
public class AnggotaController {

    private final AnggotaService anggotaService;
    private final ExcelExportService excelExportService;
    private final CsvExportService csvExportService;

    /**
     * Create a new Anggota (Member)
     *
     * @param principal      authenticated user
     * @param anggotaRequest anggota data
     * @return created anggota
     */
    @PostMapping
    @Operation(
            summary = "Create New Anggota",
            description = "Create a new member (anggota) with all required information including personal data, " +
                    "organization structure (PW, PD, PC, PJ), and education details"
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Anggota created successfully",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = AnggotaDto.class))
            ),
            @ApiResponse(responseCode = "400", description = "Invalid input data"),
            @ApiResponse(responseCode = "302", description = "NPA already exists"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Invalid or missing token"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient permissions")
    })
    public ResponseEntity<BaseResponse<AnggotaDto>> createAnggota(
            Principal principal,
            @Valid @RequestBody AnggotaRequestDto anggotaRequest
    ) {
        log.info("Creating new anggota with NPA: {} by user: {}", anggotaRequest.getNpa(), principal.getName());
        BaseResponse<AnggotaDto> response = anggotaService.create(principal, anggotaRequest);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Get all Anggota with pagination and filtering
     *
     * @param npa           Nomor Pokok Anggota (exact match)
     * @param nama          Member name (partial match, case-insensitive)
     * @param statusMerital Marital status
     * @param golDarah      Blood type
     * @param email         Email (partial match, case-insensitive)
     * @param noTelpon      Phone number (partial match)
     * @param statusAktif   Active status
     * @param levelPkp      PKP Level
     * @param pageable      pagination parameters
     * @return page of anggota
     */
    @GetMapping
    @Operation(
            summary = "Get All Anggota with Pagination and Filtering",
            description = """
                    Retrieve all members with pagination and filtering support. Returns only non-deleted members.
                    
                    **Pagination Parameters:**
                    - `page`: Page number (0-indexed, default: 0)
                    - `size`: Number of items per page (default: 20, max: 100)
                    - `sort`: Sort criteria in format `field,direction` (e.g., nama,asc or nama,desc)
                    
                    **Available Sort Fields:**
                    - nama (default)
                    - npa
                    - email
                    - statusAktif
                    - tanggalLahir
                    - levelPkp
                    
                    **Multiple Sorting:**
                    You can sort by multiple fields: `?sort=statusAktif,asc&sort=nama,asc`
                    
                    **Filtering Options:**
                    All filters are optional and can be combined for complex queries.
                    
                    **Examples:**
                    - Basic pagination: `/api/v1/anggota?page=0&size=10`
                    - Sort by name descending: `/api/v1/anggota?sort=nama,desc`
                    - Filter by name: `/api/v1/anggota?nama=john&page=0&size=20`
                    - Multiple filters: `/api/v1/anggota?statusAktif=ACTIVE&golDarah=A&size=50`
                    - Complex query: `/api/v1/anggota?statusAktif=ACTIVE&sort=levelPkp,desc&sort=nama,asc&page=2&size=25`
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Successfully retrieved paginated list of anggota",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = BaseResponse.class),
                            examples = @ExampleObject(
                                    name = "Successful Paginated Response",
                                    summary = "Example of successful paginated response with 2 members",
                                    value = """
                                            {
                                              "timestamp": "27-10-2025 10:30:45",
                                              "status": "OK",
                                              "executionTime": 125,
                                              "message": "success",
                                              "data": {
                                                "content": [
                                                  {
                                                    "npa": "12.345",
                                                    "nama": "John Doe",
                                                    "tempat": "Jakarta",
                                                    "tanggalLahir": "15-05-1990",
                                                    "statusMerital": "MENIKAH",
                                                    "pekerjaan": "Engineer",
                                                    "golDarah": "A",
                                                    "email": "john@example.com",
                                                    "noTelpon": "081234567890",
                                                    "alamat": "Jl. Example No. 123",
                                                    "jenisKeanggotaan": "BIASA",
                                                    "statusAktif": "ACTIVE",
                                                    "levelPkp": 3
                                                  },
                                                  {
                                                    "npa": "12.346",
                                                    "nama": "Jane Smith",
                                                    "tempat": "Bandung",
                                                    "tanggalLahir": "20-08-1992",
                                                    "statusMerital": "SINGLE",
                                                    "pekerjaan": "Teacher",
                                                    "golDarah": "B",
                                                    "email": "jane@example.com",
                                                    "noTelpon": "081298765432",
                                                    "alamat": "Jl. Sample No. 456",
                                                    "jenisKeanggotaan": "BIASA",
                                                    "statusAktif": "ACTIVE",
                                                    "levelPkp": 2
                                                  }
                                                ],
                                                "pageable": {
                                                  "pageNumber": 0,
                                                  "pageSize": 20,
                                                  "sort": {
                                                    "sorted": true,
                                                    "unsorted": false,
                                                    "empty": false
                                                  },
                                                  "offset": 0,
                                                  "paged": true,
                                                  "unpaged": false
                                                },
                                                "totalPages": 5,
                                                "totalElements": 95,
                                                "last": false,
                                                "size": 20,
                                                "number": 0,
                                                "sort": {
                                                  "sorted": true,
                                                  "unsorted": false,
                                                  "empty": false
                                                },
                                                "numberOfElements": 20,
                                                "first": true,
                                                "empty": false
                                              }
                                            }
                                            """
                            )
                    )
            ),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Invalid or missing authentication token"),
            @ApiResponse(responseCode = "400", description = "Bad Request - Invalid pagination or filter parameters")
    })
    public ResponseEntity<BaseResponse<Page<AnggotaDto>>> getAllAnggota(
            @Parameter(
                    description = "Filter by NPA (Nomor Pokok Anggota) - exact match",
                    example = "12.345",
                    schema = @Schema(type = "string")
            )
            @RequestParam(required = false) String npa,

            @Parameter(
                    description = "Filter by member name - partial match, case-insensitive. Searches within the nama field.",
                    example = "john",
                    schema = @Schema(type = "string")
            )
            @RequestParam(required = false) String nama,

            @Parameter(
                    description = "Filter by marital status",
                    schema = @Schema(
                            type = "string",
                            allowableValues = {"SINGLE", "MENIKAH", "JANDA"}
                    ),
                    example = "MENIKAH"
            )
            @RequestParam(required = false) StatusMerital statusMerital,

            @Parameter(
                    description = "Filter by blood type",
                    schema = @Schema(
                            type = "string",
                            allowableValues = {"A", "B", "AB", "O"}
                    ),
                    example = "A"
            )
            @RequestParam(required = false) GolDarah golDarah,

            @Parameter(
                    description = "Filter by email - partial match, case-insensitive. Searches within the email field.",
                    example = "john@example.com",
                    schema = @Schema(type = "string", format = "email")
            )
            @RequestParam(required = false) String email,

            @Parameter(
                    description = "Filter by phone number - partial match. Searches within the noTelpon field.",
                    example = "081234567890",
                    schema = @Schema(type = "string")
            )
            @RequestParam(required = false) String noTelpon,

            @Parameter(
                    description = "Filter by active status",
                    schema = @Schema(
                            type = "string",
                            allowableValues = {
                                    "ACTIVE",
                                    "NON-ACTIVE",
                                    "TIDAK HEREGISTRASI",
                                    "MUTASI KE PERSISTRI",
                                    "MENINGGAL",
                                    "MENGUNDURKAN DIRI"
                            }
                    ),
                    example = "ACTIVE"
            )
            @RequestParam(required = false) StatusAktif statusAktif,

            @Parameter(
                    description = "Filter by PKP (Pendidikan Kader Pemudi) level (1-5)",
                    schema = @Schema(type = "integer", minimum = "1", maximum = "5"),
                    example = "3"
            )
            @RequestParam(required = false) Short levelPkp,

            @ParameterObject
            @PageableDefault(size = 20, sort = "nama") Pageable pageable
    ) {
        log.info("Fetching all anggota - page: {}, size: {}, filters: npa={}, nama={}, statusMerital={}, golDarah={}, email={}, noTelpon={}, statusAktif={}, levelPkp={}",
                pageable.getPageNumber(), pageable.getPageSize(), npa, nama, statusMerital, golDarah, email, noTelpon, statusAktif, levelPkp);
        BaseResponse<Page<AnggotaDto>> response = anggotaService.getAllAnggota(
                npa, nama, statusMerital, golDarah, email, noTelpon, statusAktif, levelPkp, pageable
        );
        return ResponseEntity.ok(response);
    }

    /**
     * Get Anggota by NPA (Nomor Pokok Anggota)
     *
     * @param npa NPA of the member
     * @return anggota data
     */
    @GetMapping("/npa/{npa}")
    @Operation(
            summary = "Get Anggota by NPA",
            description = "Retrieve member details by their NPA (Nomor Pokok Anggota)"
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Anggota found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = AnggotaDto.class))
            ),
            @ApiResponse(responseCode = "404", description = "Anggota not found"),
            @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    public ResponseEntity<BaseResponse<AnggotaDto>> getAnggotaByNpa(
            @Parameter(description = "NPA of the member", required = true)
            @PathVariable String npa
    ) {
        log.info("Fetching anggota with NPA: {}", npa);
        BaseResponse<AnggotaDto> response = anggotaService.getByNpa(npa);
        return ResponseEntity.ok(response);
    }


    /**
     * Update Anggota by ID
     *
     * @param principal      authenticated user
     * @param idAnggota      ID of the anggota
     * @param anggotaRequest updated anggota data
     * @return updated anggota
     */
    @PutMapping("/{idAnggota}")
    @Operation(
            summary = "Update Anggota",
            description = "Update existing member information by their ID"
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Anggota updated successfully",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = AnggotaDto.class))
            ),
            @ApiResponse(responseCode = "404", description = "Anggota not found"),
            @ApiResponse(responseCode = "400", description = "Invalid input data"),
            @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    public ResponseEntity<BaseResponse<AnggotaDto>> updateAnggota(
            Principal principal,
            @Parameter(description = "ID of the anggota", required = true)
            @PathVariable String idAnggota,
            @Valid @RequestBody AnggotaRequestDto anggotaRequest
    ) {
        log.info("Updating anggota with ID: {} by user: {}", idAnggota, principal.getName());
        BaseResponse<AnggotaDto> response = anggotaService.update(principal, idAnggota, anggotaRequest);
        return ResponseEntity.ok(response);
    }

    /**
     * Update current user's Anggota profile
     *
     * @param principal      authenticated user
     * @param npa            NPA of the current user
     * @param anggotaRequest updated anggota data
     * @return updated anggota
     */
    @PutMapping("/current/{npa}")
    @Operation(
            summary = "Update Current User Profile",
            description = "Update the current authenticated user's member profile"
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Profile updated successfully",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = AnggotaDto.class))
            ),
            @ApiResponse(responseCode = "403", description = "Access denied - Cannot update another user's profile"),
            @ApiResponse(responseCode = "404", description = "Anggota not found"),
            @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    public ResponseEntity<BaseResponse<AnggotaDto>> updateCurrentAnggota(
            Principal principal,
            @Parameter(description = "NPA of the current user", required = true)
            @PathVariable String npa,
            @Valid @RequestBody AnggotaRequestDto anggotaRequest
    ) {
        log.info("Current user {} updating their profile", principal.getName());
        BaseResponse<AnggotaDto> response = anggotaService.updateCurrentAnggota(principal, npa, anggotaRequest);
        return ResponseEntity.ok(response);
    }

    /**
     * Check if Anggota exists by NPA
     *
     * @param request check request with NPA
     * @return anggota existence status
     */
    @PostMapping("/check")
    @Operation(
            summary = "Check Anggota Existence",
            description = "Check if a member exists by their NPA"
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Anggota found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = CheckAnggotaDto.class))
            ),
            @ApiResponse(responseCode = "404", description = "Anggota not found")
    })
    public ResponseEntity<BaseResponse<CheckAnggotaDto>> checkAnggota(
            @Valid @RequestBody CheckAnggotaRequest request
    ) {
        log.info("Checking anggota existence for NPA: {}", request.getNpa());
        BaseResponse<CheckAnggotaDto> response = anggotaService.check(request);
        return ResponseEntity.ok(response);
    }

    /**
     * Send email to Anggota
     *
     * @param request email request
     * @return success status
     */
    @PostMapping("/send-email")
    @Operation(
            summary = "Send Email to Anggota",
            description = "Send welcome or notification email to a member"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Email sent successfully"),
            @ApiResponse(responseCode = "404", description = "Anggota not found"),
            @ApiResponse(responseCode = "500", description = "Email sending failed")
    })
    public ResponseEntity<String> sendEmailAnggota(
            @Valid @RequestBody SendEmailAnggotaRequest request
    ) {
        log.info("Sending email to anggota with NPA: {}", request.getNpa());
        anggotaService.sendEmail(request);
        return ResponseEntity.ok("Email sent successfully");
    }

    /**
     * Upload photo for Anggota by NPA
     *
     * @param principal authenticated user
     * @param npa       NPA of the member
     * @param file      photo file
     * @return success message
     */
    @PostMapping("/photo/{npa}")
    @Operation(
            summary = "Upload Anggota Photo",
            description = "Upload or update photo for a member by their NPA"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Photo uploaded successfully"),
            @ApiResponse(responseCode = "404", description = "Anggota not found"),
            @ApiResponse(responseCode = "400", description = "Invalid file"),
            @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    public ResponseEntity<BaseResponse<String>> uploadFotoAnggota(
            Principal principal,
            @Parameter(description = "NPA of the member", required = true)
            @PathVariable String npa,
            @RequestParam("file") MultipartFile file
    ) {
        log.info("Uploading photo for anggota with NPA: {} by user: {}", npa, principal.getName());
        BaseResponse<String> response = anggotaService.uploadFotoAngotaByNpa(principal, npa, file);
        return ResponseEntity.ok(response);
    }

    /**
     * Get photo details for Anggota by NPA
     *
     * @param principal authenticated user
     * @param npa       NPA of the member
     * @return photo details with URL
     */
    @GetMapping("/photo/{npa}")
    @Operation(
            summary = "Get Anggota Photo Details",
            description = "Get photo URL and details for a member by their NPA"
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Photo details retrieved",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = BaseImageDto.class))
            ),
            @ApiResponse(responseCode = "404", description = "Anggota or photo not found"),
            @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    public ResponseEntity<BaseResponse<BaseImageDto>> getDetailFotoAnggota(
            Principal principal,
            @Parameter(description = "NPA of the member", required = true)
            @PathVariable String npa
    ) {
        log.info("Fetching photo details for anggota with NPA: {}", npa);
        BaseResponse<BaseImageDto> response = anggotaService.detailFotoAnggotaByNpa(principal, npa);
        return ResponseEntity.ok(response);
    }

    /**
     * Download photo for Anggota by NPA
     *
     * @param principal authenticated user
     * @param npa       NPA of the member
     * @return photo file
     */
    @GetMapping("/photo/{npa}/download")
    @Operation(
            summary = "Download Anggota Photo",
            description = "Download photo file for a member by their NPA"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Photo downloaded successfully"),
            @ApiResponse(responseCode = "404", description = "Anggota or photo not found"),
            @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    public ResponseEntity<byte[]> downloadFotoAnggota(
            Principal principal,
            @Parameter(description = "NPA of the member", required = true)
            @PathVariable String npa
    ) {
        log.info("Downloading photo for anggota with NPA: {}", npa);
        Map<String, Object> result = anggotaService.downloadFotoAngotaByNpa(npa, principal);
        byte[] imageData = (byte[]) result.get(AnggotaService.DATA);
        String fileName = (String) result.get(AnggotaService.FILE_NAME);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"")
                .contentType(MediaType.IMAGE_JPEG)
                .body(imageData);
    }

    /**
     * Upload profile photo for current user
     *
     * @param principal authenticated user
     * @param file      photo file
     * @return success message
     */
    @PostMapping("/profile/photo")
    @Operation(
            summary = "Upload Profile Photo",
            description = "Upload or update profile photo for the current authenticated user"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Profile photo uploaded successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid file"),
            @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    public ResponseEntity<BaseResponse<String>> uploadProfilePhoto(
            Principal principal,
            @RequestParam("file") MultipartFile file
    ) {
        log.info("User {} uploading profile photo", principal.getName());
        BaseResponse<String> response = anggotaService.uploadFotoProfile(principal, file);
        return ResponseEntity.ok(response);
    }

    /**
     * Get profile photo details for current user
     *
     * @param principal authenticated user
     * @return photo details with URL
     */
    @GetMapping("/profile/photo")
    @Operation(
            summary = "Get Profile Photo Details",
            description = "Get profile photo URL and details for the current authenticated user"
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Profile photo details retrieved",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = BaseImageDto.class))
            ),
            @ApiResponse(responseCode = "404", description = "Photo not found"),
            @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    public ResponseEntity<BaseResponse<BaseImageDto>> getProfilePhotoDetails(Principal principal) {
        log.info("User {} fetching profile photo details", principal.getName());
        BaseResponse<BaseImageDto> response = anggotaService.detailFotoProfile(principal);
        return ResponseEntity.ok(response);
    }

    /**
     * Download profile photo for current user
     *
     * @param principal authenticated user
     * @return photo file
     */
    @GetMapping("/profile/photo/download")
    @Operation(
            summary = "Download Profile Photo",
            description = "Download profile photo for the current authenticated user"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Profile photo downloaded successfully"),
            @ApiResponse(responseCode = "404", description = "Photo not found"),
            @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    public ResponseEntity<byte[]> downloadProfilePhoto(Principal principal) {
        log.info("User {} downloading profile photo", principal.getName());
        Map<String, Object> result = anggotaService.downloadProfilePhoto(principal);
        byte[] imageData = (byte[]) result.get(AnggotaService.DATA);
        String fileName = (String) result.get(AnggotaService.FILE_NAME);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"")
                .contentType(MediaType.IMAGE_JPEG)
                .body(imageData);
    }

    /**
     * Get total count of Anggota
     *
     * @return total count
     */
    @GetMapping("/count")
    @Operation(
            summary = "Count Total Anggota",
            description = "Get total count of non-deleted members"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Count retrieved successfully"),
            @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    public ResponseEntity<Long> countAnggota() {
        log.info("Fetching total anggota count");
        Long count = anggotaService.countAnggota();
        return ResponseEntity.ok(count);
    }

    /**
     * Export Anggota to Excel
     *
     * @param npa           filter by NPA (optional)
     * @param nama          filter by name (optional)
     * @param statusMerital filter by marital status (optional)
     * @param golDarah      filter by blood type (optional)
     * @param email         filter by email (optional)
     * @param noTelpon      filter by phone number (optional)
     * @param statusAktif   filter by active status (optional)
     * @param levelPkp      filter by PKP level (optional)
     * @param pageable      pagination parameters
     * @return Excel file
     */
    @GetMapping("/export/excel")
    @Operation(
            summary = "Export Anggota to Excel",
            description = """
                    Export all members to Excel file (.xlsx) with filtering support.
                    Returns only non-deleted members. The exported file includes all member details.
                    
                    **Note**: Large exports may take some time. Consider using filters to limit the results.
                    
                    **Exported Columns**:
                    - No, NPA, Nama Lengkap, Tempat Lahir, Tanggal Lahir, Status Merital
                    - Pekerjaan, PW, PD, PC, PJ, Nama PJ
                    - Provinsi, Kabupaten, Kecamatan, Desa
                    - Golongan Darah, Email, No. Telpon, No. Telpon 2, Alamat
                    - Jenis Keanggotaan, Status Aktif, NIK, KK
                    - Jenjang Pendidikan, Level PKP
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Excel file generated successfully",
                    content = @Content(mediaType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
            ),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "500", description = "Error generating Excel file")
    })
    public ResponseEntity<byte[]> exportToExcel(
            @Parameter(description = "Filter by NPA - exact match", example = "12.3456")
            @RequestParam(required = false) String npa,

            @Parameter(description = "Filter by name - partial match", example = "john")
            @RequestParam(required = false) String nama,

            @Parameter(description = "Filter by marital status", example = "SINGLE")
            @RequestParam(required = false) StatusMerital statusMerital,

            @Parameter(description = "Filter by blood type", example = "A")
            @RequestParam(required = false) GolDarah golDarah,

            @Parameter(description = "Filter by email - partial match", example = "user@example.com")
            @RequestParam(required = false) String email,

            @Parameter(description = "Filter by phone number - partial match", example = "0812")
            @RequestParam(required = false) String noTelpon,

            @Parameter(description = "Filter by active status", example = "ACTIVE")
            @RequestParam(required = false) StatusAktif statusAktif,

            @Parameter(description = "Filter by PKP level", example = "3")
            @RequestParam(required = false) Short levelPkp,

            @ParameterObject
            @PageableDefault(size = Integer.MAX_VALUE, sort = "nama") Pageable pageable
    ) {
        log.info("Exporting anggota to Excel with filters - npa: {}, nama: {}, statusAktif: {}", npa, nama, statusAktif);

        // Get all anggota with eagerly loaded relationships for Excel export
        // This ensures PW, PD, PC, Provinsi, Kabupaten, Kecamatan, Desa are not null
        List<AnggotaDto> anggotaList = anggotaService.getAllAnggotaForExport();

        // Generate Excel file
        ByteArrayInputStream excelStream = excelExportService.exportToExcel(anggotaList);

        // Prepare response headers with Indonesian date format: DDMMYY_HHMMSS
        String filename = String.format("Data_Anggota_%s.xlsx",
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("ddMMyy_HHmmss")));

        HttpHeaders headers = new HttpHeaders();
        headers.add(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + filename);
        headers.add(HttpHeaders.CONTENT_TYPE, "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

        log.info("Excel export completed - {} records exported to {}", anggotaList.size(), filename);

        try {
            return ResponseEntity
                    .ok()
                    .headers(headers)
                    .body(excelStream.readAllBytes());
        } catch (Exception e) {
            log.error("Error reading Excel stream", e);
            throw new RuntimeException("Failed to read Excel file", e);
        }
    }

    @GetMapping("/export/csv")
    @Operation(
            summary = "Export Anggota to CSV",
            description = """
                    Export all members to CSV file (.csv) with all member details.
                    Returns only non-deleted members. The exported file includes all member information.
                    
                    **Exported Columns** (27 total):
                    - No, NPA, Nama Lengkap, Tempat Lahir, Tanggal Lahir, Status Merital
                    - Pekerjaan, PW, PD, PC, PJ, Nama PJ
                    - Provinsi, Kabupaten, Kecamatan, Desa
                    - Golongan Darah, Email, No. Telpon, No. Telpon 2, Alamat
                    - Jenis Keanggotaan, Status Aktif, NIK, KK
                    - Jenjang Pendidikan, Level PKP
                    
                    **File Format**: CSV with UTF-8 encoding
                    **Filename Format**: DATA_ANGGOTA_DDMMYYYY_HHMMSS.CSV
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "CSV file generated successfully",
                    content = @Content(mediaType = "text/csv")
            ),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "500", description = "Error generating CSV file")
    })
    public ResponseEntity<byte[]> exportToCsv() {
        log.info("Exporting anggota to CSV");

        // Get all anggota with eagerly loaded relationships for CSV export
        List<AnggotaDto> anggotaList = anggotaService.getAllAnggotaForExport();

        // Generate CSV file
        ByteArrayInputStream csvStream = csvExportService.exportToCsv(anggotaList);

        // Prepare response headers with filename format: DATA_ANGGOTA_DDMMYYYY_HHMMSS.CSV
        String filename = String.format("DATA_ANGGOTA_%s.CSV",
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("ddMMyyyy_HHmmss")));

        HttpHeaders headers = new HttpHeaders();
        headers.add(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + filename);
        headers.add(HttpHeaders.CONTENT_TYPE, "text/csv; charset=UTF-8");

        log.info("CSV export completed - {} records exported to {}", anggotaList.size(), filename);

        try {
            return ResponseEntity
                    .ok()
                    .headers(headers)
                    .body(csvStream.readAllBytes());
        } catch (Exception e) {
            log.error("Error reading CSV stream", e);
            throw new RuntimeException("Failed to read CSV file", e);
        }
    }

    /**
     * Soft delete Anggota by ID
     *
     * @param principal authenticated user
     * @param idAnggota ID of the anggota to soft delete
     * @return success message
     */
    @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "No request body required")
    @DeleteMapping("/{idAnggota}")
    @Operation(
            summary = "Soft Delete Anggota",
            description = "Soft delete a member by their ID using DELETE method. The member will be marked as deleted but data remains in the database."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Anggota soft deleted successfully"),
            @ApiResponse(responseCode = "404", description = "Anggota not found"),
            @ApiResponse(responseCode = "400", description = "Anggota already deleted"),
            @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    public ResponseEntity<BaseResponse<String>> softDeleteAnggota(
            Principal principal,
            @Parameter(description = "ID of the anggota to soft delete", required = true)
            @PathVariable String idAnggota
    ) {
        log.info("Soft deleting anggota with ID: {} by user: {}", idAnggota, principal.getName());
        BaseResponse<String> response = anggotaService.softDelete(principal, idAnggota);
        return ResponseEntity.ok(response);
    }

    /**
     * Soft delete Anggota by NPA
     *
     * @param principal authenticated user
     * @param npa       NPA of the anggota to soft delete
     * @return success message
     */
    @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "No request body required")
    @DeleteMapping("/npa/{npa}")
    @Operation(
            summary = "Soft Delete Anggota by NPA",
            description = "Soft delete a member by their NPA (Nomor Pokok Anggota). The member will be marked as deleted but data remains in the database."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Anggota soft deleted successfully"),
            @ApiResponse(responseCode = "404", description = "Anggota not found"),
            @ApiResponse(responseCode = "400", description = "Anggota already deleted"),
            @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    public ResponseEntity<BaseResponse<String>> softDeleteAnggotaByNpa(
            Principal principal,
            @Parameter(description = "NPA of the anggota to soft delete", required = true)
            @PathVariable String npa
    ) {
        log.info("Soft deleting anggota with NPA: {} by user: {}", npa, principal.getName());
        BaseResponse<String> response = anggotaService.softDeleteByNpa(principal, npa);
        return ResponseEntity.ok(response);
    }

    /**
     * Permanently delete Anggota by ID
     *
     * @param principal authenticated user
     * @param idAnggota ID of the anggota to permanently delete
     * @return success message
     */
    @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "No request body required")
    @DeleteMapping("/{idAnggota}/permanent")
    @Operation(
            summary = "Permanent Delete Anggota",
            description = "Permanently delete a member by their ID. This action CANNOT be undone. All data will be removed from the database."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Anggota permanently deleted successfully"),
            @ApiResponse(responseCode = "404", description = "Anggota not found"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient permissions")
    })
    public ResponseEntity<BaseResponse<String>> permanentDeleteAnggota(
            Principal principal,
            @Parameter(description = "ID of the anggota to permanently delete", required = true)
            @PathVariable String idAnggota
    ) {
        log.info("Permanently deleting anggota with ID: {} by user: {}", idAnggota, principal.getName());
        BaseResponse<String> response = anggotaService.permanentDelete(principal, idAnggota);
        return ResponseEntity.ok(response);
    }

    /**
     * Restore soft deleted Anggota by ID
     *
     * @param principal authenticated user
     * @param idAnggota ID of the anggota to restore
     * @return success message
     */
    @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "No request body required")
    @PostMapping("/{idAnggota}/restore")
    @Operation(
            summary = "Restore Soft Deleted Anggota",
            description = "Restore a previously soft deleted member by their ID."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Anggota restored successfully"),
            @ApiResponse(responseCode = "404", description = "Anggota not found"),
            @ApiResponse(responseCode = "400", description = "Anggota is not deleted"),
            @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    public ResponseEntity<BaseResponse<String>> restoreAnggota(
            Principal principal,
            @Parameter(description = "ID of the anggota to restore", required = true)
            @PathVariable String idAnggota
    ) {
        log.info("Restoring anggota with ID: {} by user: {}", idAnggota, principal.getName());
        BaseResponse<String> response = anggotaService.restore(principal, idAnggota);
        return ResponseEntity.ok(response);
    }
}
