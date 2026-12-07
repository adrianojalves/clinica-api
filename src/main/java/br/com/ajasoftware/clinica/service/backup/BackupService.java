package br.com.ajasoftware.clinica.service.backup;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Service for managing database backups.
 * Generates a complete MySQL/MariaDB-compatible SQL dump (using mariadb-dump/mysqldump
 * when available, with a JDBC fallback) and packages it into a ZIP archive.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class BackupService {

    private static final Pattern JDBC_MYSQL_PATTERN = Pattern.compile(
            "^jdbc:(?:mariadb|mysql)://([^:/?#]+)(?::(\\d+))?/([^?;]+).*$"
    );

    private final DataSource dataSource;

    @Value("${spring.datasource.username:}")
    private String datasourceUsername;

    @Value("${spring.datasource.password:}")
    private String datasourcePassword;

    /**
     * Generates a ZIP archive containing the full SQL dump file.
     *
     * @param sqlEntryName Name of the .sql file inside the ZIP archive.
     * @return Byte array of the compressed ZIP file.
     */
    public byte[] generateBackupZip(String sqlEntryName) {
        String sql = generateBackupSql();
        byte[] sqlBytes = sql.getBytes(StandardCharsets.UTF_8);

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream();
             ZipOutputStream zos = new ZipOutputStream(baos, StandardCharsets.UTF_8)) {

            ZipEntry entry = new ZipEntry(sqlEntryName);
            zos.putNextEntry(entry);
            zos.write(sqlBytes);
            zos.closeEntry();
            zos.finish();

            return baos.toByteArray();
        } catch (IOException e) {
            log.error("Error compressing database backup into ZIP", e);
            throw new RuntimeException("Falha ao compactar o backup do banco de dados: " + e.getMessage(), e);
        }
    }

    /**
     * Generates a complete SQL script for restoring the database using standard MySQL tools.
     * Prefers native mysqldump/mariadb-dump for full fidelity (routines, triggers, views,
     * single-transaction, hex-blob), falling back to JDBC extraction if unavailable.
     */
    public String generateBackupSql() {
        Optional<String> nativeDump = tryGenerateWithDumpTool();
        if (nativeDump.isPresent()) {
            return nativeDump.get();
        }
        return generateBackupSqlViaJdbc();
    }

    private Optional<String> tryGenerateWithDumpTool() {
        String jdbcUrl;
        try (Connection conn = dataSource.getConnection()) {
            jdbcUrl = conn.getMetaData().getURL();
        } catch (Exception e) {
            log.warn("Could not inspect DataSource URL for native dump tool: {}", e.getMessage());
            return Optional.empty();
        }

        if (jdbcUrl == null) {
            return Optional.empty();
        }

        Matcher matcher = JDBC_MYSQL_PATTERN.matcher(jdbcUrl);
        if (!matcher.matches()) {
            return Optional.empty();
        }

        String host = matcher.group(1);
        String port = matcher.group(2) != null ? matcher.group(2) : "3306";
        String database = matcher.group(3);

        for (String executable : List.of("mariadb-dump", "mysqldump")) {
            Optional<String> result = executeDumpCommand(executable, host, port, database);
            if (result.isPresent()) {
                return result;
            }
        }
        return Optional.empty();
    }

    private Optional<String> executeDumpCommand(String executable, String host, String port, String database) {
        List<String> command = new ArrayList<>(List.of(
                executable,
                "--host=" + host,
                "--port=" + port,
                "--single-transaction",
                "--routines",
                "--triggers",
                "--events",
                "--hex-blob",
                "--default-character-set=utf8mb4"
        ));

        if (datasourceUsername != null && !datasourceUsername.isBlank()) {
            command.add("--user=" + datasourceUsername);
        }
        command.add(database);

        ProcessBuilder pb = new ProcessBuilder(command);
        if (datasourcePassword != null && !datasourcePassword.isEmpty()) {
            pb.environment().put("MYSQL_PWD", datasourcePassword);
        }

        try {
            Process process = pb.start();
            byte[] stdout = process.getInputStream().readAllBytes();
            byte[] stderr = process.getErrorStream().readAllBytes();
            int exitCode = process.waitFor();

            if (exitCode == 0 && stdout.length > 0) {
                log.info("Database backup generated successfully using {}", executable);
                return Optional.of(new String(stdout, StandardCharsets.UTF_8));
            }

            String errorText = new String(stderr, StandardCharsets.UTF_8).trim();
            log.warn("{} exited with code {}: {}", executable, exitCode, errorText);
            return Optional.empty();
        } catch (IOException e) {
            log.debug("{} not available: {}", executable, e.getMessage());
            return Optional.empty();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("Interrupted while running {}", executable);
            return Optional.empty();
        }
    }

    /**
     * Fallback JDBC-based SQL generator containing DROP TABLE, CREATE TABLE, and INSERT INTO
     * statements for all tables in the current schema/catalog.
     */
    private String generateBackupSqlViaJdbc() {
        StringBuilder sql = new StringBuilder();

        sql.append("-- ======================================================\n");
        sql.append("-- SysClinica Database Backup\n");
        sql.append("-- Generated on: ").append(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))).append("\n");
        sql.append("-- ======================================================\n\n");

        sql.append("SET NAMES utf8mb4;\n");
        sql.append("SET FOREIGN_KEY_CHECKS = 0;\n\n");

        try (Connection conn = dataSource.getConnection()) {
            String catalog = conn.getCatalog();
            DatabaseMetaData metaData = conn.getMetaData();

            List<String> tableNames = new ArrayList<>();
            try (ResultSet rs = metaData.getTables(catalog, null, "%", new String[]{"TABLE"})) {
                while (rs.next()) {
                    tableNames.add(rs.getString("TABLE_NAME"));
                }
            }

            for (String tableName : tableNames) {
                sql.append("-- ------------------------------------------------------\n");
                sql.append("-- Table structure and data for table `").append(tableName).append("`\n");
                sql.append("-- ------------------------------------------------------\n\n");

                sql.append("DROP TABLE IF EXISTS `").append(tableName).append("`;\n");

                try (Statement stmt = conn.createStatement();
                     ResultSet createTableRs = stmt.executeQuery("SHOW CREATE TABLE `" + tableName + "`")) {
                    if (createTableRs.next()) {
                        sql.append(createTableRs.getString(2)).append(";\n\n");
                    }
                }

                List<String> writableColumns = getWritableColumns(conn, catalog, tableName);
                if (writableColumns.isEmpty()) {
                    try (Statement stmt = conn.createStatement();
                         ResultSet tempRs = stmt.executeQuery("SELECT * FROM `" + tableName + "` LIMIT 0")) {
                        ResultSetMetaData tempMeta = tempRs.getMetaData();
                        for (int i = 1; i <= tempMeta.getColumnCount(); i++) {
                            writableColumns.add(tempMeta.getColumnName(i));
                        }
                    }
                }

                StringBuilder cols = new StringBuilder();
                for (int i = 0; i < writableColumns.size(); i++) {
                    if (i > 0) {
                        cols.append(", ");
                    }
                    cols.append("`").append(writableColumns.get(i)).append("`");
                }

                String selectQuery = "SELECT " + cols + " FROM `" + tableName + "`";

                try (Statement stmt = conn.createStatement();
                     ResultSet dataRs = stmt.executeQuery(selectQuery)) {

                    int columnCount = dataRs.getMetaData().getColumnCount();
                    boolean hasData = false;

                    while (dataRs.next()) {
                        if (!hasData) {
                            sql.append("-- Dumping data for table `").append(tableName).append("`\n");
                            hasData = true;
                        }

                        StringBuilder values = new StringBuilder();
                        for (int i = 1; i <= columnCount; i++) {
                            if (i > 1) {
                                values.append(", ");
                            }
                            values.append(formatSqlValue(dataRs.getObject(i)));
                        }

                        sql.append("INSERT INTO `").append(tableName).append("` (")
                                .append(cols).append(") VALUES (")
                                .append(values).append(");\n");
                    }

                    if (hasData) {
                        sql.append("\n");
                    }
                }
            }
        } catch (Exception e) {
            log.error("Error generating database backup", e);
            throw new RuntimeException("Falha ao gerar o backup do banco de dados: " + e.getMessage(), e);
        }

        sql.append("SET FOREIGN_KEY_CHECKS = 1;\n");
        return sql.toString();
    }

    private String formatSqlValue(Object value) {
        if (value == null) {
            return "NULL";
        }
        if (value instanceof Boolean boolVal) {
            return boolVal ? "1" : "0";
        }
        if (value instanceof Number) {
            return value.toString();
        }
        if (value instanceof byte[] bytes) {
            if (bytes.length == 0) {
                return "''";
            }
            return "0x" + HexFormat.of().formatHex(bytes);
        }

        String escaped = value.toString()
                .replace("\\", "\\\\")
                .replace("\0", "\\0")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("'", "\\'");
        return "'" + escaped + "'";
    }

    /**
     * Queries database metadata from information_schema to retrieve all non-generated columns for a table.
     */
    private List<String> getWritableColumns(Connection conn, String catalog, String tableName) {
        List<String> columns = new ArrayList<>();
        String query = "SELECT COLUMN_NAME FROM information_schema.COLUMNS " +
                       "WHERE TABLE_SCHEMA = ? " +
                       "  AND TABLE_NAME = ? " +
                       "  AND EXTRA NOT LIKE '%GENERATED%' " +
                       "ORDER BY ORDINAL_POSITION";
        try (PreparedStatement ps = conn.prepareStatement(query)) {
            ps.setString(1, catalog);
            ps.setString(2, tableName);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    columns.add(rs.getString("COLUMN_NAME"));
                }
            }
        } catch (Exception e) {
            log.error("Error fetching writable columns for table: " + tableName, e);
        }
        return columns;
    }
}
