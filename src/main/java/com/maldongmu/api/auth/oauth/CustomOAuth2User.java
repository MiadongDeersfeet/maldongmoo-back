package com.maldongmu.api.auth.oauth;

import com.maldongmu.api.member.domain.Member;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.OAuth2User;

import java.io.Serial;
import java.io.Serializable;
import java.security.Principal;
import java.util.Collection;
import java.util.List;
import java.util.Map;

@Getter
public class CustomOAuth2User implements OAuth2User, Principal, Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final Long memberId;
    private final String kakaoId;
    private final String memberName;
    private final String profileImageUrl;
    private final String role;
    private final Map<String, Object> attributes;
    private final Collection<? extends GrantedAuthority> authorities;

    private CustomOAuth2User(
            Long memberId,
            String kakaoId,
            String memberName,
            String profileImageUrl,
            String role,
            Map<String, Object> attributes,
            Collection<? extends GrantedAuthority> authorities
    ) {
        this.memberId = memberId;
        this.kakaoId = kakaoId;
        this.memberName = memberName;
        this.profileImageUrl = profileImageUrl;
        this.role = role;
        this.attributes = attributes;
        this.authorities = authorities;
    }

    public static CustomOAuth2User from(Member member) {
        if (member == null || member.getMemberId() == null) {
            throw new OAuth2AuthenticationException("Member identity is unavailable after login.");
        }
        if (member.getKakaoId() == null || member.getKakaoId().isBlank()) {
            throw new OAuth2AuthenticationException("Member Kakao id is unavailable after login.");
        }

        String role = member.getRole();
        if (!"MEMBER".equals(role) && !"ADMIN".equals(role)) {
            throw new OAuth2AuthenticationException("Member role is not allowed for login.");
        }

        Map<String, Object> attributes = Map.of(
                "id", member.getKakaoId(),
                "memberId", member.getMemberId()
        );

        return new CustomOAuth2User(
                member.getMemberId(),
                member.getKakaoId(),
                member.getMemberName(),
                member.getProfileImageUrl(),
                role,
                attributes,
                List.of(new SimpleGrantedAuthority("ROLE_" + role))
        );
    }

    @Override
    public Map<String, Object> getAttributes() {
        return attributes;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getName() {
        return kakaoId;
    }
}
