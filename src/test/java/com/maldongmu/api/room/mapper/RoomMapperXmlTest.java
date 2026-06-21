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

class RoomMapperXmlTest {

    private static final String NAMESPACE = "com.maldongmu.api.room.mapper.RoomMapper";

    private Configuration configuration;

    @BeforeEach
    void setUp() throws Exception {
        configuration = new Configuration();

        try (InputStream inputStream = getClass().getClassLoader()
                .getResourceAsStream("mapper/room/RoomMapper.xml")) {
            assertNotNull(inputStream, "RoomMapper.xml must exist on classpath");
            new XMLMapperBuilder(inputStream, configuration, null, null).parse();
        }
    }

    @Test
    void roomMapperXmlLoadsWithExpectedNamespace() {
        assertTrue(configuration.hasStatement(NAMESPACE + ".findById"));
        assertTrue(configuration.hasStatement(NAMESPACE + ".insert"));
        assertTrue(configuration.hasStatement(NAMESPACE + ".findMyActiveRooms"));
        assertTrue(configuration.hasStatement(NAMESPACE + ".findActiveRoomDetailForMember"));
        assertTrue(configuration.hasStatement(NAMESPACE + ".deactivateRoom"));
    }

    @Test
    void findByIdStatementIsRegistered() {
        MappedStatement mappedStatement = configuration.getMappedStatement(NAMESPACE + ".findById");

        assertNotNull(mappedStatement);
        assertEquals(SqlCommandType.SELECT, mappedStatement.getSqlCommandType());
    }

    @Test
    void findMyActiveRoomsStatementIsRegistered() {
        MappedStatement mappedStatement = configuration.getMappedStatement(NAMESPACE + ".findMyActiveRooms");

        assertNotNull(mappedStatement);
        assertEquals(SqlCommandType.SELECT, mappedStatement.getSqlCommandType());
    }

    @Test
    void findActiveRoomDetailForMemberStatementIsRegistered() {
        MappedStatement mappedStatement = configuration.getMappedStatement(NAMESPACE + ".findActiveRoomDetailForMember");

        assertNotNull(mappedStatement);
        assertEquals(SqlCommandType.SELECT, mappedStatement.getSqlCommandType());
    }

    @Test
    void deactivateRoomStatementIsRegistered() {
        MappedStatement mappedStatement = configuration.getMappedStatement(NAMESPACE + ".deactivateRoom");

        assertNotNull(mappedStatement);
        assertEquals(SqlCommandType.UPDATE, mappedStatement.getSqlCommandType());
    }

    @Test
    void insertStatementIsRegisteredWithGeneratedKey() {
        MappedStatement mappedStatement = configuration.getMappedStatement(NAMESPACE + ".insert");

        assertNotNull(mappedStatement);
        assertEquals(SqlCommandType.INSERT, mappedStatement.getSqlCommandType());
        assertNotNull(mappedStatement.getKeyGenerator());
        assertEquals("roomId", mappedStatement.getKeyProperties()[0]);
    }
}
