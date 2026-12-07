package br.com.ajasoftware.clinica.controller.backup;

import br.com.ajasoftware.clinica.service.backup.BackupService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Controller exposing backup endpoint for administrator use.
 */
@RestController
@RequestMapping("/api/admin/backup")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class BackupController {

    private final BackupService backupService;

    /**
     * Endpoint to download a full SQL backup of the system database compressed as a ZIP file.
     * Accessible only by users with ROLE_ADMIN.
     */
    @GetMapping
    public ResponseEntity<byte[]> downloadBackup() {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        String baseName = "backup_clinica_" + timestamp;
        String sqlFilename = baseName + ".sql";
        String zipFilename = baseName + ".zip";

        byte[] zipBytes = backupService.generateBackupZip(sqlFilename);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + zipFilename)
                .contentType(MediaType.parseMediaType("application/zip"))
                .contentLength(zipBytes.length)
                .body(zipBytes);
    }
}
