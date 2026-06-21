package com.maldongmu.api.auth.oauth;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class KakaoOAuth2AttributesTest {

    @Test
    void extractsIdNicknameAndProfileImage() {
        Map<String, Object> attributes = baseAttributes();
        attributes.put("properties", Map.of(
                "nickname", "말동무",
                "profile_image", "https://example.com/profile.jpg"
        ));

        KakaoOAuth2Attributes parsed = KakaoOAuth2Attributes.from(attributes);

        assertEquals("1234567890", parsed.getKakaoId());
        assertEquals("말동무", parsed.getMemberName());
        assertEquals("https://example.com/profile.jpg", parsed.getProfileImageUrl());
    }

    @Test
    void usesKakaoAccountProfileNicknameAsFallback() {
        Map<String, Object> attributes = baseAttributes();
        attributes.put("properties", Map.of());
        attributes.put("kakao_account", Map.of(
                "profile", Map.of("nickname", "카카오계정닉네임")
        ));

        KakaoOAuth2Attributes parsed = KakaoOAuth2Attributes.from(attributes);

        assertEquals("카카오계정닉네임", parsed.getMemberName());
    }

    @Test
    void allowsMissingProfileImage() {
        Map<String, Object> attributes = baseAttributes();
        attributes.put("properties", Map.of("nickname", "닉네임만"));

        KakaoOAuth2Attributes parsed = KakaoOAuth2Attributes.from(attributes);

        assertNull(parsed.getProfileImageUrl());
    }

    @Test
    void rejectsMissingNickname() {
        Map<String, Object> attributes = baseAttributes();
        attributes.put("properties", Map.of("profile_image", "https://example.com/profile.jpg"));

        assertThrows(KakaoProfileValidationException.class, () -> KakaoOAuth2Attributes.from(attributes));
    }

    @Test
    void rejectsBlankNickname() {
        Map<String, Object> attributes = baseAttributes();
        attributes.put("properties", Map.of("nickname", "   "));

        assertThrows(KakaoProfileValidationException.class, () -> KakaoOAuth2Attributes.from(attributes));
    }

    @Test
    void rejectsNicknameLongerThanFiftyCharacters() {
        Map<String, Object> attributes = baseAttributes();
        attributes.put("properties", Map.of("nickname", "a".repeat(51)));

        assertThrows(KakaoProfileValidationException.class, () -> KakaoOAuth2Attributes.from(attributes));
    }

    @Test
    void nullifiesProfileImageUrlLongerThanFiveHundredCharacters() {
        Map<String, Object> attributes = baseAttributes();
        attributes.put("properties", Map.of(
                "nickname", "닉네임",
                "profile_image", "https://example.com/" + "a".repeat(500)
        ));

        KakaoOAuth2Attributes parsed = KakaoOAuth2Attributes.from(attributes);

        assertNull(parsed.getProfileImageUrl());
    }

    private Map<String, Object> baseAttributes() {
        Map<String, Object> attributes = new HashMap<>();
        attributes.put("id", 1234567890L);
        return attributes;
    }
}
