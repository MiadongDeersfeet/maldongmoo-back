package com.maldongmu.api.config;

import com.maldongmu.api.chat.mapper.ChatMapper;
import com.maldongmu.api.chat.mapper.RoomChatReadMapper;
import com.maldongmu.api.recitation.mapper.RecitationAmenMapper;
import com.maldongmu.api.recitation.mapper.RecitationCheckInDetailMapper;
import com.maldongmu.api.recitation.mapper.RecitationCheckInMapper;
import com.maldongmu.api.recitation.mapper.RecitationSectionMapper;
import com.maldongmu.api.recitation.mapper.RoomCheckInReadMapper;
import com.maldongmu.api.room.mapper.RoomInviteMapper;
import com.maldongmu.api.room.mapper.RoomMapper;
import com.maldongmu.api.room.mapper.RoomMemberMapper;
import org.mockito.Mockito;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Profile;

/**
 * Provides mapper stand-ins for {@code test} profile integration tests.
 * Oracle-backed mapper beans are unavailable because DataSource/MyBatis autoconfiguration is excluded.
 */
@TestConfiguration
@Profile("test")
public class TestMapperMockConfig {

    @Bean
    RoomMapper roomMapper() {
        return Mockito.mock(RoomMapper.class);
    }

    @Bean
    RoomMemberMapper roomMemberMapper() {
        return Mockito.mock(RoomMemberMapper.class);
    }

    @Bean
    RoomInviteMapper roomInviteMapper() {
        return Mockito.mock(RoomInviteMapper.class);
    }

    @Bean
    RecitationSectionMapper recitationSectionMapper() {
        return Mockito.mock(RecitationSectionMapper.class);
    }

    @Bean
    RecitationCheckInMapper recitationCheckInMapper() {
        return Mockito.mock(RecitationCheckInMapper.class);
    }

    @Bean
    RecitationCheckInDetailMapper recitationCheckInDetailMapper() {
        return Mockito.mock(RecitationCheckInDetailMapper.class);
    }

    @Bean
    RecitationAmenMapper recitationAmenMapper() {
        return Mockito.mock(RecitationAmenMapper.class);
    }

    @Bean
    ChatMapper chatMapper() {
        return Mockito.mock(ChatMapper.class);
    }

    @Bean
    RoomChatReadMapper roomChatReadMapper() {
        return Mockito.mock(RoomChatReadMapper.class);
    }

    @Bean
    RoomCheckInReadMapper roomCheckInReadMapper() {
        return Mockito.mock(RoomCheckInReadMapper.class);
    }
}
