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

class RecitationAmenMapperXmlTest {

    private static final String NAMESPACE = "com.maldongmu.api.recitation.mapper.RecitationAmenMapper";

    private Configuration configuration;

    @BeforeEach
    void setUp() throws Exception {
        configuration = new Configuration();

        try (InputStream inputStream = getClass().getClassLoader()
                .getResourceAsStream("mapper/recitation/RecitationAmenMapper.xml")) {
            assertNotNull(inputStream, "RecitationAmenMapper.xml must exist on classpath");
            new XMLMapperBuilder(inputStream, configuration, null, null).parse();
        }
    }

    @Test
    void recitationAmenMapperXmlLoadsWithExpectedNamespace() {
        assertTrue(configuration.hasStatement(NAMESPACE + ".findByCheckInIdAndMemberId"));
        assertTrue(configuration.hasStatement(NAMESPACE + ".countActiveByCheckInId"));
        assertTrue(configuration.hasStatement(NAMESPACE + ".existsActiveByCheckInIdAndMemberId"));
        assertTrue(configuration.hasStatement(NAMESPACE + ".insert"));
        assertTrue(configuration.hasStatement(NAMESPACE + ".activate"));
        assertTrue(configuration.hasStatement(NAMESPACE + ".deactivate"));
    }

    @Test
    void insertStatementIsRegistered() {
        MappedStatement mappedStatement = configuration.getMappedStatement(NAMESPACE + ".insert");

        assertNotNull(mappedStatement);
        assertEquals(SqlCommandType.INSERT, mappedStatement.getSqlCommandType());
    }

    @Test
    void deactivateStatementIsRegistered() {
        MappedStatement mappedStatement = configuration.getMappedStatement(NAMESPACE + ".deactivate");

        assertNotNull(mappedStatement);
        assertEquals(SqlCommandType.UPDATE, mappedStatement.getSqlCommandType());
    }
}
