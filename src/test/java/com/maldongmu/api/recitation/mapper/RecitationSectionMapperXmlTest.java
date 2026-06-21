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

class RecitationSectionMapperXmlTest {

    private static final String NAMESPACE = "com.maldongmu.api.recitation.mapper.RecitationSectionMapper";

    private Configuration configuration;

    @BeforeEach
    void setUp() throws Exception {
        configuration = new Configuration();

        try (InputStream inputStream = getClass().getClassLoader()
                .getResourceAsStream("mapper/recitation/RecitationSectionMapper.xml")) {
            assertNotNull(inputStream, "RecitationSectionMapper.xml must exist on classpath");
            new XMLMapperBuilder(inputStream, configuration, null, null).parse();
        }
    }

    @Test
    void recitationSectionMapperXmlLoadsWithExpectedNamespace() {
        assertTrue(configuration.hasStatement(NAMESPACE + ".findActiveSectionsByRoomId"));
        assertTrue(configuration.hasStatement(NAMESPACE + ".findById"));
        assertTrue(configuration.hasStatement(NAMESPACE + ".deactivateActiveSectionsByRoomId"));
        assertTrue(configuration.hasStatement(NAMESPACE + ".findMaxDisplayOrderByRoomId"));
        assertTrue(configuration.hasStatement(NAMESPACE + ".insert"));
        assertTrue(configuration.hasStatement(NAMESPACE + ".update"));
    }

    @Test
    void findActiveSectionsByRoomIdStatementIsRegistered() {
        MappedStatement mappedStatement = configuration.getMappedStatement(NAMESPACE + ".findActiveSectionsByRoomId");

        assertNotNull(mappedStatement);
        assertEquals(SqlCommandType.SELECT, mappedStatement.getSqlCommandType());
    }

    @Test
    void deactivateActiveSectionsByRoomIdStatementIsRegistered() {
        MappedStatement mappedStatement = configuration.getMappedStatement(NAMESPACE + ".deactivateActiveSectionsByRoomId");

        assertNotNull(mappedStatement);
        assertEquals(SqlCommandType.UPDATE, mappedStatement.getSqlCommandType());
    }

    @Test
    void insertStatementIsRegisteredWithGeneratedKey() {
        MappedStatement mappedStatement = configuration.getMappedStatement(NAMESPACE + ".insert");

        assertNotNull(mappedStatement);
        assertEquals(SqlCommandType.INSERT, mappedStatement.getSqlCommandType());
        assertNotNull(mappedStatement.getKeyGenerator());
        assertEquals("sectionId", mappedStatement.getKeyProperties()[0]);
    }
}
