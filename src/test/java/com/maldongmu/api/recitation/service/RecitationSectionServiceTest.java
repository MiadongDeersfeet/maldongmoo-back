package com.maldongmu.api.recitation.service;

import com.maldongmu.api.global.exception.BusinessException;
import com.maldongmu.api.global.exception.ErrorCode;
import com.maldongmu.api.recitation.domain.RecitationSection;
import com.maldongmu.api.recitation.dto.CreateRecitationSectionRequest;
import com.maldongmu.api.recitation.dto.RecitationSectionResponse;
import com.maldongmu.api.recitation.dto.UpdateRecitationSectionRequest;
import com.maldongmu.api.recitation.mapper.RecitationSectionMapper;
import com.maldongmu.api.room.domain.RoomMember;
import com.maldongmu.api.room.mapper.RoomMemberMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RecitationSectionServiceTest {

    private static final Long ROOM_ID = 100L;
    private static final Long SECTION_ID = 501L;
    private static final Long LEADER_ID = 1L;
    private static final Long SUB_LEADER_ID = 2L;
    private static final Long MEMBER_ID = 3L;

    @Mock
    private RecitationSectionMapper recitationSectionMapper;

    @Mock
    private RoomMemberMapper roomMemberMapper;

    @InjectMocks
    private RecitationSectionService recitationSectionService;

    @Test
    void getSectionsRejectsNonActiveMember() {
        when(roomMemberMapper.findActiveByRoomIdAndMemberId(ROOM_ID, MEMBER_ID)).thenReturn(null);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> recitationSectionService.getSections(ROOM_ID, MEMBER_ID)
        );

        assertEquals(ErrorCode.ROOM_ACCESS_DENIED, exception.getErrorCode());
    }

    @Test
    void getSectionsReturnsListForActiveMember() {
        RoomMember member = activeMember(MEMBER_ID, "MEMBER");
        RecitationSectionResponse response = sectionResponse(SECTION_ID, "Y");
        when(roomMemberMapper.findActiveByRoomIdAndMemberId(ROOM_ID, MEMBER_ID)).thenReturn(member);
        when(recitationSectionMapper.findActiveSectionsByRoomId(ROOM_ID)).thenReturn(List.of(response));

        List<RecitationSectionResponse> sections = recitationSectionService.getSections(ROOM_ID, MEMBER_ID);

        assertEquals(1, sections.size());
        assertEquals(SECTION_ID, sections.get(0).sectionId());
    }

    @Test
    void createSectionRejectsMemberRole() {
        RoomMember member = activeMember(MEMBER_ID, "MEMBER");
        when(roomMemberMapper.findActiveByRoomIdAndMemberId(ROOM_ID, MEMBER_ID)).thenReturn(member);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> recitationSectionService.createSection(
                        ROOM_ID,
                        MEMBER_ID,
                        createRequest("요한복음 1장", "1:1-18", "본문", null)
                )
        );

        assertEquals(ErrorCode.ROOM_PERMISSION_DENIED, exception.getErrorCode());
    }

    @Test
    void createSectionDeactivatesExistingAndInsertsForLeader() {
        RoomMember leader = activeMember(LEADER_ID, "LEADER");
        RecitationSection savedSection = activeSection(SECTION_ID, "Y");
        savedSection.setCreatedAt(LocalDateTime.of(2026, 6, 13, 10, 0, 0));
        savedSection.setUpdatedAt(savedSection.getCreatedAt());

        when(roomMemberMapper.findActiveByRoomIdAndMemberId(ROOM_ID, LEADER_ID)).thenReturn(leader);
        when(recitationSectionMapper.findMaxDisplayOrderByRoomId(ROOM_ID)).thenReturn(2);
        when(recitationSectionMapper.insert(any(RecitationSection.class))).thenAnswer(invocation -> {
            RecitationSection section = invocation.getArgument(0);
            section.setSectionId(SECTION_ID);
            return 1;
        });
        when(recitationSectionMapper.findById(SECTION_ID)).thenReturn(savedSection);

        RecitationSectionResponse response = recitationSectionService.createSection(
                ROOM_ID,
                LEADER_ID,
                createRequest("요한복음 2장", "2:1-25", "새 본문", null)
        );

        verify(recitationSectionMapper).deactivateActiveSectionsByRoomId(ROOM_ID, LEADER_ID);

        ArgumentCaptor<RecitationSection> captor = ArgumentCaptor.forClass(RecitationSection.class);
        verify(recitationSectionMapper).insert(captor.capture());
        RecitationSection inserted = captor.getValue();
        assertEquals("Y", inserted.getIsActive());
        assertEquals(3, inserted.getDisplayOrder());
        assertEquals(SECTION_ID, response.sectionId());
    }

    @Test
    void updateSectionRejectsWhenSectionNotFound() {
        RoomMember leader = activeMember(LEADER_ID, "LEADER");
        when(roomMemberMapper.findActiveByRoomIdAndMemberId(ROOM_ID, LEADER_ID)).thenReturn(leader);
        when(recitationSectionMapper.findById(SECTION_ID)).thenReturn(null);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> recitationSectionService.updateSection(
                        ROOM_ID,
                        SECTION_ID,
                        LEADER_ID,
                        updateRequest("제목", "1:1", "본문", null, null)
                )
        );

        assertEquals(ErrorCode.SECTION_NOT_FOUND, exception.getErrorCode());
    }

    @Test
    void updateSectionAllowsSubLeader() {
        RoomMember subLeader = activeMember(SUB_LEADER_ID, "SUB_LEADER");
        RecitationSection section = activeSection(SECTION_ID, "N");
        section.setUpdatedBy(SUB_LEADER_ID);
        section.setCreatedAt(LocalDateTime.of(2026, 6, 13, 9, 0, 0));
        section.setUpdatedAt(LocalDateTime.of(2026, 6, 13, 10, 0, 0));

        when(roomMemberMapper.findActiveByRoomIdAndMemberId(ROOM_ID, SUB_LEADER_ID)).thenReturn(subLeader);
        when(recitationSectionMapper.findById(SECTION_ID)).thenReturn(section);
        when(recitationSectionMapper.update(any(RecitationSection.class))).thenReturn(1);

        RecitationSectionResponse response = recitationSectionService.updateSection(
                ROOM_ID,
                SECTION_ID,
                SUB_LEADER_ID,
                updateRequest("요한복음 3장", "3:1-21", "수정 본문", null, 2)
        );

        assertEquals("요한복음 3장", response.sectionTitle());
        assertEquals(2, response.displayOrder());
    }

    @Test
    void updateSectionFailsWhenNoRowUpdated() {
        RoomMember leader = activeMember(LEADER_ID, "LEADER");
        RecitationSection section = activeSection(SECTION_ID, "Y");

        when(roomMemberMapper.findActiveByRoomIdAndMemberId(ROOM_ID, LEADER_ID)).thenReturn(leader);
        when(recitationSectionMapper.findById(SECTION_ID)).thenReturn(section);
        when(recitationSectionMapper.update(any(RecitationSection.class))).thenReturn(0);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> recitationSectionService.updateSection(
                        ROOM_ID,
                        SECTION_ID,
                        LEADER_ID,
                        updateRequest("제목", "1:1", "본문", null, null)
                )
        );

        assertEquals(ErrorCode.SECTION_UPDATE_FAILED, exception.getErrorCode());
    }

    private RoomMember activeMember(Long memberId, String role) {
        RoomMember member = new RoomMember();
        member.setRoomId(ROOM_ID);
        member.setMemberId(memberId);
        member.setRoomRole(role);
        member.setStatus("Y");
        return member;
    }

    private RecitationSection activeSection(Long sectionId, String isActive) {
        RecitationSection section = new RecitationSection();
        section.setSectionId(sectionId);
        section.setRoomId(ROOM_ID);
        section.setSectionTitle("요한복음 1장");
        section.setSectionRange("1:1-18");
        section.setSectionContent("본문");
        section.setDisplayOrder(1);
        section.setIsActive(isActive);
        section.setStatus("Y");
        section.setCreatedBy(LEADER_ID);
        return section;
    }

    private RecitationSectionResponse sectionResponse(Long sectionId, String isActive) {
        LocalDateTime createdAt = LocalDateTime.of(2026, 6, 13, 10, 0, 0);
        return new RecitationSectionResponse(
                sectionId,
                ROOM_ID,
                "요한복음 1장",
                "1:1-18",
                "본문",
                1,
                isActive,
                LEADER_ID,
                null,
                createdAt,
                createdAt
        );
    }

    private CreateRecitationSectionRequest createRequest(
            String title,
            String range,
            String content,
            Integer displayOrder
    ) {
        return new CreateRecitationSectionRequest(title, range, content, displayOrder);
    }

    private UpdateRecitationSectionRequest updateRequest(
            String title,
            String range,
            String content,
            String isActive,
            Integer displayOrder
    ) {
        return new UpdateRecitationSectionRequest(title, range, content, isActive, displayOrder);
    }
}
