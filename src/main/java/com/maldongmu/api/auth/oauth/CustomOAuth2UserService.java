package com.maldongmu.api.auth.oauth;

import com.maldongmu.api.member.domain.Member;
import com.maldongmu.api.member.mapper.MemberMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("!test")
@RequiredArgsConstructor
public class CustomOAuth2UserService extends DefaultOAuth2UserService {

    private static final OAuth2Error INVALID_PROFILE = new OAuth2Error("invalid_profile");
    private static final OAuth2Error LOGIN_FAILED = new OAuth2Error("login_failed");

    private final MemberMapper memberMapper;

    @Override
    @Transactional
    public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException {
        OAuth2User oauth2User = super.loadUser(userRequest);

        KakaoOAuth2Attributes attributes;
        try {
            attributes = KakaoOAuth2Attributes.from(oauth2User.getAttributes());
        } catch (KakaoProfileValidationException exception) {
            throw new OAuth2AuthenticationException(INVALID_PROFILE, exception);
        }

        Member member = memberMapper.findByKakaoId(attributes.getKakaoId());
        if (member != null) {
            validateActiveMember(member);
            return CustomOAuth2User.from(member);
        }

        Member createdMember = insertNewMember(attributes);
        return CustomOAuth2User.from(createdMember);
    }

    private Member insertNewMember(KakaoOAuth2Attributes attributes) {
        Member member = new Member();
        member.setKakaoId(attributes.getKakaoId());
        member.setMemberName(attributes.getMemberName());
        member.setProfileImageUrl(attributes.getProfileImageUrl());

        try {
            int affectedRows = memberMapper.insert(member);
            if (affectedRows != 1 || member.getMemberId() == null) {
                throw new OAuth2AuthenticationException(LOGIN_FAILED, "Member insert did not return generated key.");
            }
        } catch (DuplicateKeyException exception) {
            Member existingMember = memberMapper.findByKakaoId(attributes.getKakaoId());
            if (existingMember == null) {
                throw new OAuth2AuthenticationException(LOGIN_FAILED, exception);
            }
            validateActiveMember(existingMember);
            return existingMember;
        }

        Member reloadedMember = memberMapper.findByKakaoId(attributes.getKakaoId());
        if (reloadedMember == null || reloadedMember.getMemberId() == null) {
            throw new OAuth2AuthenticationException(LOGIN_FAILED, "Member reload failed after insert.");
        }
        validateActiveMember(reloadedMember);
        return reloadedMember;
    }

    private void validateActiveMember(Member member) {
        if (!"Y".equals(member.getStatus())) {
            throw new MemberInactiveAuthenticationException();
        }
    }
}
