package db.migration;

import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Non-destructive migration enabling multiple Google Drive configurations per academic session,
 * storage quota tracking, primary drive designation, and archive-to-drive-config linkage.
 * Compatible with both PostgreSQL and H2.
 */
public class V73__Multiple_google_drives_per_session extends BaseJavaMigration {

    @Override
    public void migrate(Context context) throws Exception {
        Connection conn = context.getConnection();
        dropSessionUniqueConstraints(conn);

        try (Statement st = conn.createStatement()) {
            // Update connection_status check constraint to allow FULL
            st.execute("ALTER TABLE academic_session_drive_configs DROP CONSTRAINT IF EXISTS ck_drive_conn_status");
            st.execute("ALTER TABLE academic_session_drive_configs ADD CONSTRAINT ck_drive_conn_status CHECK (connection_status IN ('CONNECTED', 'NOT_CONNECTED', 'CONNECTION_FAILED', 'FULL'))");

            // Add multi-drive & storage quota columns
            st.execute("ALTER TABLE academic_session_drive_configs ADD COLUMN IF NOT EXISTS drive_name VARCHAR(255)");
            st.execute("ALTER TABLE academic_session_drive_configs ADD COLUMN IF NOT EXISTS is_primary BOOLEAN NOT NULL DEFAULT FALSE");
            st.execute("ALTER TABLE academic_session_drive_configs ADD COLUMN IF NOT EXISTS storage_limit_bytes BIGINT");
            st.execute("ALTER TABLE academic_session_drive_configs ADD COLUMN IF NOT EXISTS storage_used_bytes BIGINT");
            st.execute("ALTER TABLE academic_session_drive_configs ADD COLUMN IF NOT EXISTS storage_available_bytes BIGINT");
            st.execute("ALTER TABLE academic_session_drive_configs ADD COLUMN IF NOT EXISTS quota_checked_at TIMESTAMP WITH TIME ZONE");
            st.execute("ALTER TABLE academic_session_drive_configs ADD COLUMN IF NOT EXISTS is_full BOOLEAN NOT NULL DEFAULT FALSE");
            st.execute("ALTER TABLE academic_session_drive_configs ADD COLUMN IF NOT EXISTS quota_unavailable BOOLEAN NOT NULL DEFAULT FALSE");

            // Backfill existing single-drive configs as primary with a default display name
            st.execute("UPDATE academic_session_drive_configs SET is_primary = TRUE WHERE is_primary = FALSE");
            st.execute("UPDATE academic_session_drive_configs SET drive_name = COALESCE(root_folder_name, 'Primary Google Drive') WHERE drive_name IS NULL");

            // Link archives and student folders to specific drive config IDs
            st.execute("ALTER TABLE attendance_evidence_archives ADD COLUMN IF NOT EXISTS drive_config_id BIGINT REFERENCES academic_session_drive_configs(id)");
            st.execute("CREATE INDEX IF NOT EXISTS idx_archive_drive_config ON attendance_evidence_archives(drive_config_id)");

            st.execute("""
                    UPDATE attendance_evidence_archives a
                    SET drive_config_id = (
                        SELECT c.id FROM academic_session_drive_configs c
                        WHERE c.academic_session_id = a.academic_session_id
                          AND (a.root_folder_id IS NULL OR c.root_folder_id = a.root_folder_id)
                        ORDER BY c.is_primary DESC, c.id ASC
                        LIMIT 1
                    )
                    WHERE a.drive_config_id IS NULL
                    """);

            st.execute("ALTER TABLE student_drive_folders ADD COLUMN IF NOT EXISTS drive_config_id BIGINT REFERENCES academic_session_drive_configs(id)");
        }
    }

    private void dropSessionUniqueConstraints(Connection conn) throws Exception {
        List<String> constraintNames = new ArrayList<>();
        String sql = """
                SELECT tc.constraint_name
                FROM information_schema.table_constraints tc
                JOIN information_schema.key_column_usage kcu
                  ON tc.constraint_name = kcu.constraint_name
                 AND tc.table_schema = kcu.table_schema
                WHERE LOWER(tc.table_name) = 'academic_session_drive_configs'
                  AND tc.constraint_type = 'UNIQUE'
                  AND LOWER(kcu.column_name) = 'academic_session_id'
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                constraintNames.add(rs.getString(1));
            }
        }
        try (Statement st = conn.createStatement()) {
            for (String name : constraintNames) {
                st.execute("ALTER TABLE academic_session_drive_configs DROP CONSTRAINT IF EXISTS \"" + name + "\"");
            }
        }
    }
}
