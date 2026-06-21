package com.maldongmu.api.recitation.mapper;

import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.mapping.SqlCommandType;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RecitationCheckInDetailMapperXmlTest {

    private static final String NAMESPACE = "com.maldongmu.api.recitation.mapper.RecitationCheckInDetailMapper";

    private Configuration configuration;

    @BeforeEach
    void setUp() throws Exception {
        configuration = new Configuration();

        try (InputStream inputStream = getClass().getClassLoader()
                .getResourceAsStream("mapper/recitation/RecitationCheckInDetailMapper.xml")) {
            assertNotNull(inputStream, "RecitationCheckInDetailMapper.xml must exist on classpath");
            new XMLMapperBuilder(inputStream, configuration, null, null).parse();
        }
    }

    @Test
    void recitationCheckInDetailMapperXmlLoadsWithExpectedNamespace() {
        assertTrue(configuration.hasStatement(NAMESPACE + ".findActiveDetailsByCheckInId"));
        assertTrue(configuration.hasStatement(NAMESPACE + ".insertCounterDetail"));
        assertTrue(configuration.hasStatement(NAMESPACE + ".insertVoiceDetail"));
    }

    @Test
    void findActiveDetailsByCheckInIdStatementIsRegistered() {
        MappedStatement mappedStatement = configuration.getMappedStatement(NAMESPACE + ".findActiveDetailsByCheckInId");

        assertNotNull(mappedStatement);
        assertEquals(SqlCommandType.SELECT, mappedStatement.getSqlCommandType());
    }

    @Test
    void insertCounterDetailStatementIsRegisteredWithGeneratedKey() {
        MappedStatement mappedStatement = configuration.getMappedStatement(NAMESPACE + ".insertCounterDetail");

        assertNotNull(mappedStatement);
        assertEquals(SqlCommandType.INSERT, mappedStatement.getSqlCommandType());
        assertNotNull(mappedStatement.getKeyGenerator());
        assertEquals("checkInDetailId", mappedStatement.getKeyProperties()[0]);
    }

    @Test
    void insertVoiceDetailStatementIsRegisteredWithGeneratedKey() {
        MappedStatement mappedStatement = configuration.getMappedStatement(NAMESPACE + ".insertVoiceDetail");

        assertNotNull(mappedStatement);
        assertEquals(SqlCommandType.INSERT, mappedStatement.getSqlCommandType());
        assertNotNull(mappedStatement.getKeyGenerator());
        assertEquals("checkInDetailId", mappedStatement.getKeyProperties()[0]);
    }
}
