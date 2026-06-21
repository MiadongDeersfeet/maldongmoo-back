package com.maldongmu.api.chat.mapper;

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

class ChatMapperXmlTest {

    private static final String NAMESPACE = "com.maldongmu.api.chat.mapper.ChatMapper";

    private Configuration configuration;

    @BeforeEach
    void setUp() throws Exception {
        configuration = new Configuration();

        try (InputStream inputStream = getClass().getClassLoader()
                .getResourceAsStream("mapper/chat/ChatMapper.xml")) {
            assertNotNull(inputStream, "ChatMapper.xml must exist on classpath");
            new XMLMapperBuilder(inputStream, configuration, null, null).parse();
        }
    }

    @Test
    void chatMapperXmlLoadsWithExpectedNamespace() {
        assertTrue(configuration.hasStatement(NAMESPACE + ".findMessagesByRoomId"));
        assertTrue(configuration.hasStatement(NAMESPACE + ".findMessageById"));
        assertTrue(configuration.hasStatement(NAMESPACE + ".insertMessage"));
    }

    @Test
    void findMessagesByRoomIdStatementIsRegistered() {
        MappedStatement mappedStatement = configuration.getMappedStatement(NAMESPACE + ".findMessagesByRoomId");

        assertNotNull(mappedStatement);
        assertEquals(SqlCommandType.SELECT, mappedStatement.getSqlCommandType());
    }

    @Test
    void insertMessageStatementIsRegisteredWithGeneratedKey() {
        MappedStatement mappedStatement = configuration.getMappedStatement(NAMESPACE + ".insertMessage");

        assertNotNull(mappedStatement);
        assertEquals(SqlCommandType.INSERT, mappedStatement.getSqlCommandType());
        assertNotNull(mappedStatement.getKeyGenerator());
        assertEquals("chatId", mappedStatement.getKeyProperties()[0]);
    }
}
