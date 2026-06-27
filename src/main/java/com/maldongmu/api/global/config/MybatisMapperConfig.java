package com.maldongmu.api.global.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
@Profile("!test")
@MapperScan({
        "com.maldongmu.api.member.mapper",
        "com.maldongmu.api.room.mapper",
        "com.maldongmu.api.recitation.mapper",
        "com.maldongmu.api.chat.mapper",
        "com.maldongmu.api.push.mapper"
})
public class MybatisMapperConfig {
}
