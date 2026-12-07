package br.com.ajasoftware.clinica.service.backup;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import javax.sql.DataSource;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

class BackupServiceTest {

    @Test
    @DisplayName("Should package generated SQL into a valid ZIP archive")
    void shouldPackageSqlIntoZipArchive() throws Exception {
        DataSource dataSource = Mockito.mock(DataSource.class);
        Connection conn = Mockito.mock(Connection.class);
        DatabaseMetaData metaData = Mockito.mock(DatabaseMetaData.class);
        ResultSet tablesRs = Mockito.mock(ResultSet.class);
        Statement stmt = Mockito.mock(Statement.class);

        when(dataSource.getConnection()).thenReturn(conn);
        when(conn.getCatalog()).thenReturn("clinica_db");
        when(conn.getMetaData()).thenReturn(metaData);
        when(metaData.getURL()).thenReturn("jdbc:h2:mem:test");
        when(metaData.getTables("clinica_db", null, "%", new String[]{"TABLE"})).thenReturn(tablesRs);
        when(tablesRs.next()).thenReturn(false);
        when(conn.createStatement()).thenReturn(stmt);

        BackupService service = new BackupService(dataSource);
        byte[] zipBytes = service.generateBackupZip("backup_clinica_test.sql");

        assertTrue(zipBytes.length > 0);
        try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(zipBytes), StandardCharsets.UTF_8)) {
            ZipEntry entry = zis.getNextEntry();
            assertNotNull(entry);
            assertEquals("backup_clinica_test.sql", entry.getName());

            String extractedSql = new String(zis.readAllBytes(), StandardCharsets.UTF_8);
            assertTrue(extractedSql.contains("SET NAMES utf8mb4;"));
            assertTrue(extractedSql.contains("SET FOREIGN_KEY_CHECKS = 0;"));
            assertTrue(extractedSql.contains("SET FOREIGN_KEY_CHECKS = 1;"));
        }
    }
}
