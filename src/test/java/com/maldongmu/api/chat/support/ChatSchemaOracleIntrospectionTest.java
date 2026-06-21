package com.maldongmu.api.chat.support;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

/**
 * One-off schema introspection for TB_ROOM_CHAT / TB_ROOM_CHAT_REACTION.
 * Run: set RUN_ORACLE_INTEGRATION_TESTS=true && gradlew test --tests ChatSchemaOracleIntrospectionTest
 */
@SpringBootTest
@ActiveProfiles("local")
@EnabledIfEnvironmentVariable(named = "RUN_ORACLE_INTEGRATION_TESTS", matches = "true")
class ChatSchemaOracleIntrospectionTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void printChatSchema() throws IOException {
        StringJoiner out = new StringJoiner(System.lineSeparator());
        appendSection(out, "TB_ROOM_CHAT columns");
        appendRows(out, jdbcTemplate.queryForList("""
                SELECT column_name, data_type, data_length, data_precision, data_scale, nullable, data_default
                  FROM user_tab_columns
                 WHERE table_name = 'TB_ROOM_CHAT'
                 ORDER BY column_id
                """));

        appendSection(out, "TB_ROOM_CHAT_REACTION columns");
        appendRows(out, jdbcTemplate.queryForList("""
                SELECT column_name, data_type, data_length, data_precision, data_scale, nullable, data_default
                  FROM user_tab_columns
                 WHERE table_name = 'TB_ROOM_CHAT_REACTION'
                 ORDER BY column_id
                """));

        appendSection(out, "Constraints");
        appendRows(out, jdbcTemplate.queryForList("""
                SELECT c.table_name, c.constraint_name, c.constraint_type, c.search_condition, cc.column_name, cc.position
                  FROM user_constraints c
                  LEFT JOIN user_cons_columns cc
                    ON c.constraint_name = cc.constraint_name
                 WHERE c.table_name IN ('TB_ROOM_CHAT', 'TB_ROOM_CHAT_REACTION')
                 ORDER BY c.table_name, c.constraint_type, c.constraint_name, cc.position
                """));

        appendSection(out, "Indexes");
        appendRows(out, jdbcTemplate.queryForList("""
                SELECT index_name, table_name, uniqueness
                  FROM user_indexes
                 WHERE table_name IN ('TB_ROOM_CHAT', 'TB_ROOM_CHAT_REACTION')
                 ORDER BY table_name, index_name
                """));

        appendSection(out, "Sequences");
        appendRows(out, jdbcTemplate.queryForList("""
                SELECT sequence_name, min_value, max_value, increment_by, last_number
                  FROM user_sequences
                 WHERE sequence_name LIKE '%CHAT%'
                 ORDER BY sequence_name
                """));

        appendSection(out, "TB_ROOM_CHAT row count");
        appendRows(out, jdbcTemplate.queryForList("SELECT COUNT(*) AS cnt FROM TB_ROOM_CHAT"));

        appendSection(out, "TB_ROOM_CHAT_REACTION row count");
        appendRows(out, jdbcTemplate.queryForList("SELECT COUNT(*) AS cnt FROM TB_ROOM_CHAT_REACTION"));

        Path output = Path.of("build", "chat-schema-introspection.txt");
        Files.writeString(output, out.toString());
        System.out.println("Wrote schema report to " + output.toAbsolutePath());
    }

    private static void appendSection(StringJoiner out, String title) {
        out.add("").add("=== " + title + " ===");
    }

    private static void appendRows(StringJoiner out, List<Map<String, Object>> rows) {
        for (Map<String, Object> row : rows) {
            out.add(String.valueOf(row));
        }
    }
}
