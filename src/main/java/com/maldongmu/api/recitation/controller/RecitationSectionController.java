package com.maldongmu.api.recitation.controller;

import com.maldongmu.api.auth.oauth.CustomOAuth2User;
import com.maldongmu.api.global.exception.BusinessException;
import com.maldongmu.api.global.exception.ErrorCode;
import com.maldongmu.api.global.response.ApiResponse;
import com.maldongmu.api.global.session.SessionConstants;
import com.maldongmu.api.recitation.dto.CreateRecitationSectionRequest;
import com.maldongmu.api.recitation.dto.RecitationSectionResponse;
import com.maldongmu.api.recitation.dto.UpdateRecitationSectionRequest;
import com.maldongmu.api.recitation.service.RecitationSectionService;
import com.maldongmu.api.room.websocket.RoomEventPublisher;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/rooms/{roomId}/sections")
@RequiredArgsConstructor
public class RecitationSectionController {

    private final RecitationSectionService recitationSectionService;
    private final RoomEventPublisher roomEventPublisher;

    @GetMapping
    public ApiResponse<List<RecitationSectionResponse>> getSections(
            @PathVariable Long roomId,
            Authentication authentication,
            HttpSession session
    ) {
        Long memberId = resolveLoggedInMemberId(authentication, session);
        List<RecitationSectionResponse> sections = recitationSectionService.getSections(roomId, memberId);
        return ApiResponse.success("암송 본문 목록을 조회했습니다.", sections);
    }

    @PostMapping
    public ApiResponse<RecitationSectionResponse> createSection(
            @PathVariable Long roomId,
            Authentication authentication,
            HttpSession session,
            @RequestBody CreateRecitationSectionRequest request
    ) {
        Long memberId = resolveLoggedInMemberId(authentication, session);
        RecitationSectionResponse section = recitationSectionService.createSection(roomId, memberId, request);
        roomEventPublisher.publishSectionUpdated(roomId, section.sectionId(), memberId);
        return ApiResponse.success("암송 본문을 등록했습니다.", section);
    }

    @PutMapping("/{sectionId}")
    public ApiResponse<RecitationSectionResponse> updateSection(
            @PathVariable Long roomId,
            @PathVariable Long sectionId,
            Authentication authentication,
            HttpSession session,
            @RequestBody UpdateRecitationSectionRequest request
    ) {
        Long memberId = resolveLoggedInMemberId(authentication, session);
        RecitationSectionResponse section = recitationSectionService.updateSection(
                roomId,
                sectionId,
                memberId,
                request
        );
        roomEventPublisher.publishSectionUpdated(roomId, section.sectionId(), memberId);
        return ApiResponse.success("암송 본문을 수정했습니다.", section);
    }

    private Long resolveLoggedInMemberId(Authentication authentication, HttpSession session) {
        if (!(authentication != null && authentication.getPrincipal() instanceof CustomOAuth2User user)) {
            throw new BusinessException(ErrorCode.AUTH_UNAUTHORIZED);
        }

        Object sessionMemberId = session.getAttribute(SessionConstants.LOGIN_MEMBER_ID);
        if (!(sessionMemberId instanceof Long memberId) || !memberId.equals(user.getMemberId())) {
            throw new BusinessException(ErrorCode.AUTH_UNAUTHORIZED);
        }

        return memberId;
    }
}
