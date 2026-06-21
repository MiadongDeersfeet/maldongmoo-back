package com.maldongmu.api;

import com.maldongmu.api.config.TestMapperMockConfig;
import com.maldongmu.api.room.service.RoomService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestMapperMockConfig.class)
class MaldongmuApiApplicationTests {

    @Autowired
    private RoomService roomService;

    @Test
    void contextLoads() {
        assertNotNull(roomService);
    }
}
