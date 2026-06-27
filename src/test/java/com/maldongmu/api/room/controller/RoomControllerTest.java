package com.maldongmu.api.room.controller;

import com.maldongmu.api.auth.oauth.CustomOAuth2User;
import com.maldongmu.api.global.config.CorsConfig;
import com.maldongmu.api.global.config.CorsProperties;
import com.maldongmu.api.global.config.SecurityConfig;
import com.maldongmu.api.global.exception.BusinessException;
import com.maldongmu.api.global.exception.ErrorCode;
import com.maldongmu.api.global.exception.GlobalExceptionHandler;
import com.maldongmu.api.global.security.CustomAccessDeniedHandler;
import com.maldongmu.api.global.security.CustomAuthenticationEntryPoint;
import com.maldongmu.api.global.session.SessionConstants;
import com.maldongmu.api.member.domain.Member;
import com.maldongmu.api.room.dto.CreateRoomCommand;
import com.maldongmu.api.room.dto.CreateRoomResult;
import com.maldongmu.api.room.dto.JoinRoomResponse;
import com.maldongmu.api.room.dto.LeaveRoomResponse;
import com.maldongmu.api.room.dto.MyRoomResponse;
import com.maldongmu.api.room.dto.RoomDetailResponse;
import com.maldongmu.api.room.dto.RoomMemberResponse;
import com.maldongmu.api.room.service.RoomService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RoomController.class)
@Import({
        SecurityConfig.class,
        CorsConfig.class,
        GlobalExceptionHandler.class,
        CustomAuthenticationEntryPoint.class,
        CustomAccessDeniedHandler.class
})
@EnableConfigurationProperties(CorsProperties.class)
@ActiveProfiles("test")
class RoomControllerTest {

    private static final Long ROOM_ID = 33L;
    private static final Long MEMBER_ID = 1L;
    private static final String ROOM_NAME = "요한복음 암송방";
    private static final int MEMBER_LIMIT = 10;
    private static final String INVITE_CODE = "A7K9Q2MX";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RoomService roomService;

    private CustomOAuth2User authenticatedUser;

    @BeforeEach
    void setUp() {
        Member member = new Member();
        member.setMemberId(MEMBER_ID);
        member.setKakaoId("kakao-test-user");
        member.setMemberName("테스트 사용자");
        member.setRole("MEMBER");
        authenticatedUser = CustomOAuth2User.from(member);
    }

    @Test
    void createRoomRequiresAuthentication() throws Exception {
        mockMvc.perform(post("/api/rooms")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"roomName":"%s","memberLimit":%d}
                                """.formatted(ROOM_NAME, MEMBER_LIMIT)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("AUTH_UNAUTHORIZED"));
    }

    @Test
    @WithMockUser
    void createRoomWithoutCsrfReturnsForbidden() throws Exception {
        mockMvc.perform(post("/api/rooms")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"roomName":"%s","memberLimit":%d}
                                """.formatted(ROOM_NAME, MEMBER_LIMIT)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("AUTH_CSRF_INVALID"));
    }

    @Test
    void createRoomReturnsSuccess() throws Exception {
        when(roomService.createRoom(any(CreateRoomCommand.class))).thenReturn(
                new CreateRoomResult(1L, ROOM_NAME, MEMBER_ID, MEMBER_LIMIT, INVITE_CODE)
        );

        mockMvc.perform(post("/api/rooms")
                        .with(authentication(new UsernamePasswordAuthenticationToken(
                                authenticatedUser,
                                null,
                                authenticatedUser.getAuthorities()
                        )))
                        .with(csrf())
                        .sessionAttr(SessionConstants.LOGIN_MEMBER_ID, MEMBER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"roomName":"%s","memberLimit":%d}
                                """.formatted(ROOM_NAME, MEMBER_LIMIT)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.code").value("SUCCESS"))
                .andExpect(jsonPath("$.message").value("암송방이 생성되었습니다."))
                .andExpect(jsonPath("$.data.roomId").value(1))
                .andExpect(jsonPath("$.data.roomName").value(ROOM_NAME))
                .andExpect(jsonPath("$.data.leaderId").value(MEMBER_ID))
                .andExpect(jsonPath("$.data.memberLimit").value(MEMBER_LIMIT))
                .andExpect(jsonPath("$.data.inviteCode").value(INVITE_CODE));

        ArgumentCaptor<CreateRoomCommand> commandCaptor = ArgumentCaptor.forClass(CreateRoomCommand.class);
        verify(roomService).createRoom(commandCaptor.capture());
        CreateRoomCommand command = commandCaptor.getValue();
        assertEquals(MEMBER_ID, command.leaderId());
        assertEquals(ROOM_NAME, command.roomName());
        assertEquals(MEMBER_LIMIT, command.memberLimit());
    }

    @Test
    void createRoomWithoutMemberLimitPassesNullToService() throws Exception {
        when(roomService.createRoom(any(CreateRoomCommand.class))).thenReturn(
                new CreateRoomResult(2L, ROOM_NAME, MEMBER_ID, 10, INVITE_CODE)
        );

        mockMvc.perform(post("/api/rooms")
                        .with(authentication(new UsernamePasswordAuthenticationToken(
                                authenticatedUser,
                                null,
                                authenticatedUser.getAuthorities()
                        )))
                        .with(csrf())
                        .sessionAttr(SessionConstants.LOGIN_MEMBER_ID, MEMBER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"roomName":"%s"}
                                """.formatted(ROOM_NAME)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.memberLimit").value(10));

        ArgumentCaptor<CreateRoomCommand> commandCaptor = ArgumentCaptor.forClass(CreateRoomCommand.class);
        verify(roomService).createRoom(commandCaptor.capture());
        assertNull(commandCaptor.getValue().memberLimit());
    }

    @Test
    void getMyRoomsRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/rooms"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("AUTH_UNAUTHORIZED"));
    }

    @Test
    void getMyRoomsReturnsEmptyList() throws Exception {
        when(roomService.getMyRooms(MEMBER_ID)).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/api/rooms")
                        .with(authentication(new UsernamePasswordAuthenticationToken(
                                authenticatedUser,
                                null,
                                authenticatedUser.getAuthorities()
                        )))
                        .sessionAttr(SessionConstants.LOGIN_MEMBER_ID, MEMBER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.code").value("SUCCESS"))
                .andExpect(jsonPath("$.message").value("참여 중인 암송방 목록을 조회했습니다."))
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data.length()").value(0));

        verify(roomService).getMyRooms(MEMBER_ID);
    }

    @Test
    void getMyRoomsReturnsLeaderRoomWithInviteCode() throws Exception {
        LocalDateTime joinedAt = LocalDateTime.of(2026, 6, 21, 1, 0, 0);
        MyRoomResponse leaderRoom = new MyRoomResponse(
                33L, ROOM_NAME, MEMBER_ID, MEMBER_LIMIT, 1, "LEADER", joinedAt, INVITE_CODE, 0, 0, false
        );
        when(roomService.getMyRooms(MEMBER_ID)).thenReturn(List.of(leaderRoom));

        mockMvc.perform(get("/api/rooms")
                        .with(authentication(new UsernamePasswordAuthenticationToken(
                                authenticatedUser,
                                null,
                                authenticatedUser.getAuthorities()
                        )))
                        .sessionAttr(SessionConstants.LOGIN_MEMBER_ID, MEMBER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].roomId").value(33))
                .andExpect(jsonPath("$.data[0].roomName").value(ROOM_NAME))
                .andExpect(jsonPath("$.data[0].myRole").value("LEADER"))
                .andExpect(jsonPath("$.data[0].inviteCode").value(INVITE_CODE));

        verify(roomService).getMyRooms(eq(MEMBER_ID));
    }

    @Test
    void getMyRoomsReturnsMemberRoomWithoutInviteCode() throws Exception {
        LocalDateTime joinedAt = LocalDateTime.of(2026, 6, 21, 2, 0, 0);
        MyRoomResponse memberRoom = new MyRoomResponse(
                34L, "로마서 암송방", 2L, MEMBER_LIMIT, 2, "MEMBER", joinedAt, null, 0, 0, false
        );
        when(roomService.getMyRooms(MEMBER_ID)).thenReturn(List.of(memberRoom));

        mockMvc.perform(get("/api/rooms")
                        .with(authentication(new UsernamePasswordAuthenticationToken(
                                authenticatedUser,
                                null,
                                authenticatedUser.getAuthorities()
                        )))
                        .sessionAttr(SessionConstants.LOGIN_MEMBER_ID, MEMBER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].myRole").value("MEMBER"))
                .andExpect(jsonPath("$.data[0].inviteCode").isEmpty());
    }

    @Test
    void getRoomDetailRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/rooms/{roomId}", ROOM_ID))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("AUTH_UNAUTHORIZED"));
    }

    @Test
    void getRoomDetailReturnsLeaderRoomWithInviteCode() throws Exception {
        LocalDateTime createdAt = LocalDateTime.of(2026, 6, 21, 1, 0, 0);
        RoomDetailResponse roomDetail = new RoomDetailResponse(
                ROOM_ID, ROOM_NAME, MEMBER_ID, MEMBER_LIMIT, 1, "LEADER", INVITE_CODE, createdAt
        );
        when(roomService.getRoomDetail(ROOM_ID, MEMBER_ID)).thenReturn(roomDetail);

        mockMvc.perform(get("/api/rooms/{roomId}", ROOM_ID)
                        .with(authentication(new UsernamePasswordAuthenticationToken(
                                authenticatedUser,
                                null,
                                authenticatedUser.getAuthorities()
                        )))
                        .sessionAttr(SessionConstants.LOGIN_MEMBER_ID, MEMBER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("암송방 상세 정보를 조회했습니다."))
                .andExpect(jsonPath("$.data.roomId").value(ROOM_ID))
                .andExpect(jsonPath("$.data.roomName").value(ROOM_NAME))
                .andExpect(jsonPath("$.data.myRole").value("LEADER"))
                .andExpect(jsonPath("$.data.inviteCode").value(INVITE_CODE))
                .andExpect(jsonPath("$.data.createdAt").value("2026-06-21T01:00:00"));

        verify(roomService).getRoomDetail(ROOM_ID, MEMBER_ID);
    }

    @Test
    void getRoomDetailReturnsMemberRoomWithoutInviteCode() throws Exception {
        LocalDateTime createdAt = LocalDateTime.of(2026, 6, 21, 1, 0, 0);
        RoomDetailResponse roomDetail = new RoomDetailResponse(
                ROOM_ID, ROOM_NAME, 2L, MEMBER_LIMIT, 2, "MEMBER", null, createdAt
        );
        when(roomService.getRoomDetail(ROOM_ID, MEMBER_ID)).thenReturn(roomDetail);

        mockMvc.perform(get("/api/rooms/{roomId}", ROOM_ID)
                        .with(authentication(new UsernamePasswordAuthenticationToken(
                                authenticatedUser,
                                null,
                                authenticatedUser.getAuthorities()
                        )))
                        .sessionAttr(SessionConstants.LOGIN_MEMBER_ID, MEMBER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.myRole").value("MEMBER"))
                .andExpect(jsonPath("$.data.inviteCode").isEmpty());
    }

    @Test
    void getRoomDetailReturnsForbiddenWhenAccessDenied() throws Exception {
        when(roomService.getRoomDetail(ROOM_ID, MEMBER_ID))
                .thenThrow(new BusinessException(ErrorCode.ROOM_ACCESS_DENIED));

        mockMvc.perform(get("/api/rooms/{roomId}", ROOM_ID)
                        .with(authentication(new UsernamePasswordAuthenticationToken(
                                authenticatedUser,
                                null,
                                authenticatedUser.getAuthorities()
                        )))
                        .sessionAttr(SessionConstants.LOGIN_MEMBER_ID, MEMBER_ID))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("ROOM_ACCESS_DENIED"));
    }

    @Test
    void joinRoomRequiresAuthentication() throws Exception {
        mockMvc.perform(post("/api/rooms/join")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"inviteCode":"%s"}
                                """.formatted(INVITE_CODE)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("AUTH_UNAUTHORIZED"));
    }

    @Test
    @WithMockUser
    void joinRoomWithoutCsrfReturnsForbidden() throws Exception {
        mockMvc.perform(post("/api/rooms/join")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"inviteCode":"%s"}
                                """.formatted(INVITE_CODE)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("AUTH_CSRF_INVALID"));
    }

    @Test
    void joinRoomReturnsSuccess() throws Exception {
        JoinRoomResponse joinResponse = new JoinRoomResponse(ROOM_ID, ROOM_NAME, "MEMBER", 2);
        when(roomService.joinRoom(MEMBER_ID, INVITE_CODE)).thenReturn(joinResponse);

        mockMvc.perform(post("/api/rooms/join")
                        .with(authentication(new UsernamePasswordAuthenticationToken(
                                authenticatedUser,
                                null,
                                authenticatedUser.getAuthorities()
                        )))
                        .with(csrf())
                        .sessionAttr(SessionConstants.LOGIN_MEMBER_ID, MEMBER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"inviteCode":"%s"}
                                """.formatted(INVITE_CODE)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("암송방에 입장했습니다."))
                .andExpect(jsonPath("$.data.roomId").value(ROOM_ID))
                .andExpect(jsonPath("$.data.roomName").value(ROOM_NAME))
                .andExpect(jsonPath("$.data.myRole").value("MEMBER"))
                .andExpect(jsonPath("$.data.memberCount").value(2));

        verify(roomService).joinRoom(MEMBER_ID, INVITE_CODE);
    }

    @Test
    void joinRoomReturnsConflictWhenAlreadyJoined() throws Exception {
        when(roomService.joinRoom(MEMBER_ID, INVITE_CODE))
                .thenThrow(new BusinessException(ErrorCode.ROOM_ALREADY_JOINED));

        mockMvc.perform(post("/api/rooms/join")
                        .with(authentication(new UsernamePasswordAuthenticationToken(
                                authenticatedUser,
                                null,
                                authenticatedUser.getAuthorities()
                        )))
                        .with(csrf())
                        .sessionAttr(SessionConstants.LOGIN_MEMBER_ID, MEMBER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"inviteCode":"%s"}
                                """.formatted(INVITE_CODE)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("ROOM_ALREADY_JOINED"));
    }

    @Test
    void getRoomMembersRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/rooms/{roomId}/members", ROOM_ID))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("AUTH_UNAUTHORIZED"));
    }

    @Test
    void getRoomMembersReturnsSuccess() throws Exception {
        LocalDateTime joinedAt = LocalDateTime.of(2026, 6, 21, 1, 21, 0);
        RoomMemberResponse memberResponse = new RoomMemberResponse(
                MEMBER_ID, "카카오 닉네임", null, "LEADER", joinedAt
        );
        when(roomService.getRoomMembers(ROOM_ID, MEMBER_ID)).thenReturn(List.of(memberResponse));

        mockMvc.perform(get("/api/rooms/{roomId}/members", ROOM_ID)
                        .with(authentication(new UsernamePasswordAuthenticationToken(
                                authenticatedUser,
                                null,
                                authenticatedUser.getAuthorities()
                        )))
                        .sessionAttr(SessionConstants.LOGIN_MEMBER_ID, MEMBER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("암송방 멤버 목록을 조회했습니다."))
                .andExpect(jsonPath("$.data[0].memberId").value(MEMBER_ID))
                .andExpect(jsonPath("$.data[0].memberName").value("카카오 닉네임"))
                .andExpect(jsonPath("$.data[0].roomRole").value("LEADER"))
                .andExpect(jsonPath("$.data[0].joinedAt").value("2026-06-21T01:21:00"));

        verify(roomService).getRoomMembers(ROOM_ID, MEMBER_ID);
    }

    @Test
    void getRoomMembersReturnsForbiddenWhenAccessDenied() throws Exception {
        when(roomService.getRoomMembers(ROOM_ID, MEMBER_ID))
                .thenThrow(new BusinessException(ErrorCode.ROOM_ACCESS_DENIED));

        mockMvc.perform(get("/api/rooms/{roomId}/members", ROOM_ID)
                        .with(authentication(new UsernamePasswordAuthenticationToken(
                                authenticatedUser,
                                null,
                                authenticatedUser.getAuthorities()
                        )))
                        .sessionAttr(SessionConstants.LOGIN_MEMBER_ID, MEMBER_ID))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("ROOM_ACCESS_DENIED"));
    }

    @Test
    void leaveRoomRequiresAuthentication() throws Exception {
        mockMvc.perform(post("/api/rooms/{roomId}/leave", ROOM_ID).with(csrf()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("AUTH_UNAUTHORIZED"));
    }

    @Test
    @WithMockUser
    void leaveRoomWithoutCsrfReturnsForbidden() throws Exception {
        mockMvc.perform(post("/api/rooms/{roomId}/leave", ROOM_ID))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("AUTH_CSRF_INVALID"));
    }

    @Test
    void leaveRoomReturnsSuccess() throws Exception {
        LeaveRoomResponse leaveResponse = new LeaveRoomResponse(ROOM_ID, MEMBER_ID, true);
        when(roomService.leaveRoom(ROOM_ID, MEMBER_ID)).thenReturn(leaveResponse);

        mockMvc.perform(post("/api/rooms/{roomId}/leave", ROOM_ID)
                        .with(authentication(new UsernamePasswordAuthenticationToken(
                                authenticatedUser,
                                null,
                                authenticatedUser.getAuthorities()
                        )))
                        .with(csrf())
                        .sessionAttr(SessionConstants.LOGIN_MEMBER_ID, MEMBER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("암송방에서 나갔습니다."))
                .andExpect(jsonPath("$.data.roomId").value(ROOM_ID))
                .andExpect(jsonPath("$.data.memberId").value(MEMBER_ID))
                .andExpect(jsonPath("$.data.left").value(true));

        verify(roomService).leaveRoom(ROOM_ID, MEMBER_ID);
    }

    @Test
    void leaveRoomReturnsConflictWhenLeaderCannotLeave() throws Exception {
        when(roomService.leaveRoom(ROOM_ID, MEMBER_ID))
                .thenThrow(new BusinessException(ErrorCode.ROOM_LEADER_CANNOT_LEAVE));

        mockMvc.perform(post("/api/rooms/{roomId}/leave", ROOM_ID)
                        .with(authentication(new UsernamePasswordAuthenticationToken(
                                authenticatedUser,
                                null,
                                authenticatedUser.getAuthorities()
                        )))
                        .with(csrf())
                        .sessionAttr(SessionConstants.LOGIN_MEMBER_ID, MEMBER_ID))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("ROOM_LEADER_CANNOT_LEAVE"));
    }

    @Test
    void leaveRoomReturnsForbiddenWhenAccessDenied() throws Exception {
        when(roomService.leaveRoom(ROOM_ID, MEMBER_ID))
                .thenThrow(new BusinessException(ErrorCode.ROOM_ACCESS_DENIED));

        mockMvc.perform(post("/api/rooms/{roomId}/leave", ROOM_ID)
                        .with(authentication(new UsernamePasswordAuthenticationToken(
                                authenticatedUser,
                                null,
                                authenticatedUser.getAuthorities()
                        )))
                        .with(csrf())
                        .sessionAttr(SessionConstants.LOGIN_MEMBER_ID, MEMBER_ID))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("ROOM_ACCESS_DENIED"));
    }
}
