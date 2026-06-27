package com.maldongmu.api.auth.service;

import com.maldongmu.api.global.config.DevTestLoginProperties;
import com.maldongmu.api.global.exception.BusinessException;
import com.maldongmu.api.global.exception.ErrorCode;
import com.maldongmu.api.global.session.SessionConstants;
import com.maldongmu.api.member.domain.Member;
import com.maldongmu.api.member.mapper.MemberMapper;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.lenient;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DevTestLoginServiceTest {

    @Mock
    private MemberMapper memberMapper;

    @Mock
    private DevTestLoginProperties devTestLoginProperties;

    @InjectMocks
    private DevTestLoginService devTestLoginService;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
        lenient().when(devTestLoginProperties.isEnabled()).thenReturn(true);
        lenient().when(devTestLoginProperties.getAccountAKakaoId()).thenReturn("local-test-a");
        lenient().when(devTestLoginProperties.getAccountBKakaoId()).thenReturn("local-test-b");
    }

    @Test
    void loginCreatesSessionForAccountA() {
        Member member = activeMember(1L, "local-test-a", "테스트 A");
        when(memberMapper.findByKakaoId("local-test-a")).thenReturn(member);

        MockHttpServletRequest request = new MockHttpServletRequest();
        var response = devTestLoginService.login(request, "a");

        assertEquals(1L, response.memberId());
        assertEquals("테스트 A", response.memberName());

        HttpSession session = request.getSession(false);
        assertNotNull(session);
        assertEquals(1L, session.getAttribute(SessionConstants.LOGIN_MEMBER_ID));
        assertNotNull(session.getAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY));
        assertNotNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void loginRejectsUnknownAccountKey() {
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> devTestLoginService.login(new MockHttpServletRequest(), "z")
        );

        assertEquals(ErrorCode.COMMON_INVALID_REQUEST, exception.getErrorCode());
    }

    @Test
    void loginRejectsWhenDisabled() {
        when(devTestLoginProperties.isEnabled()).thenReturn(false);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> devTestLoginService.login(new MockHttpServletRequest(), "a")
        );

        assertEquals(ErrorCode.AUTH_FORBIDDEN, exception.getErrorCode());
    }

    private static Member activeMember(Long memberId, String kakaoId, String memberName) {
        Member member = new Member();
        member.setMemberId(memberId);
        member.setKakaoId(kakaoId);
        member.setMemberName(memberName);
        member.setRole("MEMBER");
        member.setStatus("Y");
        return member;
    }
}
