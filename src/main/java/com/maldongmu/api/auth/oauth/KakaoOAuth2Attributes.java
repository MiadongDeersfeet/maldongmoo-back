package com.maldongmu.api.auth.oauth;

import lombok.Getter;

import java.util.Map;

/**
 * Maps Kakao user-info response attributes to member fields used at login.
 */
@Getter
public final class KakaoOAuth2Attributes {

    private static final int MAX_MEMBER_NAME_LENGTH = 50;
    private static final int MAX_PROFILE_IMAGE_URL_LENGTH = 500;

    private final String kakaoId;
    private final String memberName;
    private final String profileImageUrl;

    private KakaoOAuth2Attributes(String kakaoId, String memberName, String profileImageUrl) {
        this.kakaoId = kakaoId;
        this.memberName = memberName;
        this.profileImageUrl = profileImageUrl;
    }

    public static KakaoOAuth2Attributes from(Map<String, Object> attributes) {
        if (attributes == null || attributes.isEmpty()) {
            throw new KakaoProfileValidationException("Kakao user attributes are missing.");
        }

        String kakaoId = extractKakaoId(attributes);
        String memberName = extractMemberName(attributes);
        String profileImageUrl = extractProfileImageUrl(attributes);

        return new KakaoOAuth2Attributes(kakaoId, memberName, profileImageUrl);
    }

    private static String extractKakaoId(Map<String, Object> attributes) {
        Object id = attributes.get("id");
        if (id == null) {
            throw new KakaoProfileValidationException("Kakao user id is missing.");
        }
        String kakaoId = String.valueOf(id).trim();
        if (kakaoId.isEmpty()) {
            throw new KakaoProfileValidationException("Kakao user id is missing.");
        }
        return kakaoId;
    }

    private static String extractMemberName(Map<String, Object> attributes) {
        @SuppressWarnings("unchecked")
        Map<String, Object> properties = (Map<String, Object>) attributes.get("properties");

        String memberName = readNonBlankString(properties, "nickname");
        if (memberName == null) {
            memberName = readKakaoAccountProfileNickname(attributes);
        }
        if (memberName == null) {
            throw new KakaoProfileValidationException("Kakao profile nickname is missing.");
        }
        if (memberName.length() > MAX_MEMBER_NAME_LENGTH) {
            throw new KakaoProfileValidationException("Kakao profile nickname exceeds allowed length.");
        }
        return memberName;
    }

    private static String readKakaoAccountProfileNickname(Map<String, Object> attributes) {
        @SuppressWarnings("unchecked")
        Map<String, Object> kakaoAccount = (Map<String, Object>) attributes.get("kakao_account");
        if (kakaoAccount == null) {
            return null;
        }
        @SuppressWarnings("unchecked")
        Map<String, Object> profile = (Map<String, Object>) kakaoAccount.get("profile");
        if (profile == null) {
            return null;
        }
        return readNonBlankString(profile, "nickname");
    }

    private static String extractProfileImageUrl(Map<String, Object> attributes) {
        @SuppressWarnings("unchecked")
        Map<String, Object> properties = (Map<String, Object>) attributes.get("properties");
        if (properties == null) {
            return null;
        }

        String profileImageUrl = readString(properties.get("profile_image"));
        if (profileImageUrl == null) {
            return null;
        }
        if (profileImageUrl.length() > MAX_PROFILE_IMAGE_URL_LENGTH) {
            return null;
        }
        return profileImageUrl;
    }

    private static String readNonBlankString(Map<String, Object> map, String key) {
        if (map == null) {
            return null;
        }
        String value = readString(map.get(key));
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private static String readString(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof String stringValue) {
            return stringValue;
        }
        return String.valueOf(value);
    }
}
