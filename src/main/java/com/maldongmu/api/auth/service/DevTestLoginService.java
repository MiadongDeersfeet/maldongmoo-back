package com.maldongmu.api.auth.service;

import com.maldongmu.api.auth.dto.MeResponse;
import com.maldongmu.api.auth.oauth.CustomOAuth2User;
import com.maldongmu.api.global.config.DevTestLoginProperties;
import com.maldongmu.api.global.exception.BusinessException;
import com.maldongmu.api.global.exception.ErrorCode;
import com.maldongmu.api.global.session.SessionConstants;
import com.maldongmu.api.member.domain.Member;
import com.maldongmu.api.member.mapper.MemberMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Service
@Profile("local")
@RequiredArgsConstructor
public class DevTestLoginService {

    private static final String ACCOUNT_A = "a";
    private static final String ACCOUNT_B = "b";

    private final MemberMapper memberMapper;
    private final DevTestLoginProperties devTestLoginProperties;

    public MeResponse login(HttpServletRequest request, String accountKey) {
        if (!devTestLoginProperties.isEnabled()) {
            throw new BusinessException(ErrorCode.AUTH_FORBIDDEN);
        }

        String kakaoId = resolveKakaoId(accountKey);
        Member member = memberMapper.findByKakaoId(kakaoId);
        if (member == null || member.getMemberId() == null) {
            throw new BusinessException(ErrorCode.MEMBER_NOT_FOUND);
        }
        if (!"Y".equals(member.getStatus())) {
            throw new BusinessException(ErrorCode.MEMBER_INACTIVE);
        }

        CustomOAuth2User user = CustomOAuth2User.from(member);
        Authentication authentication =
                new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities());

        SecurityContext securityContext = SecurityContextHolder.createEmptyContext();
        securityContext.setAuthentication(authentication);
        SecurityContextHolder.setContext(securityContext);

        HttpSession session = request.getSession(true);
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, securityContext);
        session.setAttribute(SessionConstants.LOGIN_MEMBER_ID, member.getMemberId());

        return new MeResponse(
                true,
                member.getMemberId(),
                member.getMemberName(),
                member.getProfileImageUrl(),
                member.getRole()
        );
    }

    private String resolveKakaoId(String accountKey) {
        if (accountKey == null || accountKey.isBlank()) {
            throw new BusinessException(ErrorCode.COMMON_INVALID_REQUEST);
        }

        return switch (accountKey.trim().toLowerCase()) {
            case ACCOUNT_A -> devTestLoginProperties.getAccountAKakaoId();
            case ACCOUNT_B -> devTestLoginProperties.getAccountBKakaoId();
            default -> throw new BusinessException(ErrorCode.COMMON_INVALID_REQUEST);
        };
    }
}
