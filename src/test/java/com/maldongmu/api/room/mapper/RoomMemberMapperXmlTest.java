package com.maldongmu.api.room.mapper;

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

class RoomMemberMapperXmlTest {

    private static final String NAMESPACE = "com.maldongmu.api.room.mapper.RoomMemberMapper";

    private Configuration configuration;

    @BeforeEach
    void setUp() throws Exception {
        configuration = new Configuration();

        try (InputStream inputStream = getClass().getClassLoader()
                .getResourceAsStream("mapper/room/RoomMemberMapper.xml")) {
            assertNotNull(inputStream, "RoomMemberMapper.xml must exist on classpath");
            new XMLMapperBuilder(inputStream, configuration, null, null).parse();
        }
    }

    @Test
    void roomMemberMapperXmlLoadsWithExpectedNamespace() {
        assertTrue(configuration.hasStatement(NAMESPACE + ".findById"));
        assertTrue(configuration.hasStatement(NAMESPACE + ".findActiveByRoomIdAndMemberId"));
        assertTrue(configuration.hasStatement(NAMESPACE + ".insert"));
        assertTrue(configuration.hasStatement(NAMESPACE + ".countActiveMembersByRoomId"));
        assertTrue(configuration.hasStatement(NAMESPACE + ".findActiveMembersByRoomId"));
        assertTrue(configuration.hasStatement(NAMESPACE + ".leaveRoomMember"));
    }

    @Test
    void findByIdStatementIsRegistered() {
        MappedStatement mappedStatement = configuration.getMappedStatement(NAMESPACE + ".findById");

        assertNotNull(mappedStatement);
        assertEquals(SqlCommandType.SELECT, mappedStatement.getSqlCommandType());
    }

    @Test
    void findActiveByRoomIdAndMemberIdStatementIsRegistered() {
        MappedStatement mappedStatement = configuration.getMappedStatement(NAMESPACE + ".findActiveByRoomIdAndMemberId");

        assertNotNull(mappedStatement);
        assertEquals(SqlCommandType.SELECT, mappedStatement.getSqlCommandType());
    }

    @Test
    void countActiveMembersByRoomIdStatementIsRegistered() {
        MappedStatement mappedStatement = configuration.getMappedStatement(NAMESPACE + ".countActiveMembersByRoomId");

        assertNotNull(mappedStatement);
        assertEquals(SqlCommandType.SELECT, mappedStatement.getSqlCommandType());
    }

    @Test
    void findActiveMembersByRoomIdStatementIsRegistered() {
        MappedStatement mappedStatement = configuration.getMappedStatement(NAMESPACE + ".findActiveMembersByRoomId");

        assertNotNull(mappedStatement);
        assertEquals(SqlCommandType.SELECT, mappedStatement.getSqlCommandType());
    }

    @Test
    void leaveRoomMemberStatementIsRegistered() {
        MappedStatement mappedStatement = configuration.getMappedStatement(NAMESPACE + ".leaveRoomMember");

        assertNotNull(mappedStatement);
        assertEquals(SqlCommandType.UPDATE, mappedStatement.getSqlCommandType());
    }

    @Test
    void insertStatementIsRegisteredWithGeneratedKey() {
        MappedStatement mappedStatement = configuration.getMappedStatement(NAMESPACE + ".insert");

        assertNotNull(mappedStatement);
        assertEquals(SqlCommandType.INSERT, mappedStatement.getSqlCommandType());
        assertNotNull(mappedStatement.getKeyGenerator());
        assertEquals("roomMemberId", mappedStatement.getKeyProperties()[0]);
    }
}
