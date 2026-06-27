package com.maldongmu.api.global.exception;

import org.springframework.http.HttpStatus;

public enum ErrorCode {

    COMMON_INVALID_REQUEST(HttpStatus.BAD_REQUEST, "COMMON_INVALID_REQUEST", "잘못된 요청입니다."),
    COMMON_INVALID_INPUT(HttpStatus.BAD_REQUEST, "COMMON_INVALID_INPUT", "입력값을 확인해주세요."),
    COMMON_METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "COMMON_METHOD_NOT_ALLOWED", "허용되지 않은 HTTP 메서드입니다."),
    COMMON_INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "COMMON_INTERNAL_ERROR", "서버 내부 오류가 발생했습니다."),

    AUTH_UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "AUTH_UNAUTHORIZED", "로그인이 필요합니다."),
    AUTH_FORBIDDEN(HttpStatus.FORBIDDEN, "AUTH_FORBIDDEN", "접근 권한이 없습니다."),
    AUTH_SESSION_EXPIRED(HttpStatus.UNAUTHORIZED, "AUTH_SESSION_EXPIRED", "세션이 만료되었습니다."),
    AUTH_CSRF_INVALID(HttpStatus.FORBIDDEN, "AUTH_CSRF_INVALID", "보안 토큰이 유효하지 않습니다."),
    AUTH_OAUTH_LOGIN_FAILED(HttpStatus.UNAUTHORIZED, "AUTH_OAUTH_LOGIN_FAILED", "카카오 로그인 처리에 실패했습니다."),

    MEMBER_NOT_FOUND(HttpStatus.NOT_FOUND, "MEMBER_NOT_FOUND", "회원 정보를 찾을 수 없습니다."),
    MEMBER_INACTIVE(HttpStatus.FORBIDDEN, "MEMBER_INACTIVE", "비활성화된 회원입니다."),

    ROOM_CREATE_INVALID_REQUEST(HttpStatus.BAD_REQUEST, "ROOM_CREATE_INVALID_REQUEST", "방 생성 요청 정보가 올바르지 않습니다."),
    ROOM_CREATE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "ROOM_CREATE_FAILED", "방 생성에 실패했습니다."),
    ROOM_LIST_INVALID_REQUEST(HttpStatus.BAD_REQUEST, "ROOM_LIST_INVALID_REQUEST", "방 목록 조회 요청 정보가 올바르지 않습니다."),
    ROOM_DETAIL_INVALID_REQUEST(HttpStatus.BAD_REQUEST, "ROOM_DETAIL_INVALID_REQUEST", "방 상세 조회 요청 정보가 올바르지 않습니다."),
    ROOM_MEMBER_LIST_INVALID_REQUEST(HttpStatus.BAD_REQUEST, "ROOM_MEMBER_LIST_INVALID_REQUEST", "방 멤버 목록 조회 요청 정보가 올바르지 않습니다."),
    ROOM_ACCESS_DENIED(HttpStatus.FORBIDDEN, "ROOM_ACCESS_DENIED", "해당 암송방에 접근할 수 없습니다."),
    ROOM_NOT_FOUND(HttpStatus.NOT_FOUND, "ROOM_NOT_FOUND", "암송방을 찾을 수 없습니다."),
    ROOM_JOIN_INVALID_REQUEST(HttpStatus.BAD_REQUEST, "ROOM_JOIN_INVALID_REQUEST", "방 입장 요청 정보가 올바르지 않습니다."),
    ROOM_INVITE_CODE_NOT_FOUND(HttpStatus.NOT_FOUND, "ROOM_INVITE_CODE_NOT_FOUND", "유효하지 않은 초대코드입니다."),
    ROOM_ALREADY_JOINED(HttpStatus.CONFLICT, "ROOM_ALREADY_JOINED", "이미 참여 중인 암송방입니다."),
    ROOM_MEMBER_LIMIT_EXCEEDED(HttpStatus.CONFLICT, "ROOM_MEMBER_LIMIT_EXCEEDED", "암송방 정원이 가득 찼습니다."),
    ROOM_JOIN_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "ROOM_JOIN_FAILED", "암송방 입장에 실패했습니다."),
    ROOM_LEAVE_INVALID_REQUEST(HttpStatus.BAD_REQUEST, "ROOM_LEAVE_INVALID_REQUEST", "방 나가기 요청 정보가 올바르지 않습니다."),
    ROOM_LEADER_CANNOT_LEAVE(HttpStatus.CONFLICT, "ROOM_LEADER_CANNOT_LEAVE", "방장은 다른 멤버가 있을 때 방을 나갈 수 없습니다."),
    ROOM_LEAVE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "ROOM_LEAVE_FAILED", "암송방 나가기에 실패했습니다."),
    ROOM_KICK_INVALID_REQUEST(HttpStatus.BAD_REQUEST, "ROOM_KICK_INVALID_REQUEST", "멤버 내보내기 요청 정보가 올바르지 않습니다."),
    ROOM_KICK_PERMISSION_DENIED(HttpStatus.FORBIDDEN, "ROOM_KICK_PERMISSION_DENIED", "멤버를 내보낼 권한이 없습니다."),
    ROOM_KICK_TARGET_NOT_FOUND(HttpStatus.NOT_FOUND, "ROOM_KICK_TARGET_NOT_FOUND", "내보낼 멤버를 찾을 수 없습니다."),
    ROOM_KICK_CANNOT_TARGET_SELF(HttpStatus.BAD_REQUEST, "ROOM_KICK_CANNOT_TARGET_SELF", "본인은 내보낼 수 없습니다."),
    ROOM_KICK_CANNOT_TARGET_LEADER(HttpStatus.CONFLICT, "ROOM_KICK_CANNOT_TARGET_LEADER", "방장은 내보낼 수 없습니다."),
    ROOM_KICK_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "ROOM_KICK_FAILED", "멤버 내보내기에 실패했습니다."),
    ROOM_ENCOURAGE_INVALID_REQUEST(HttpStatus.BAD_REQUEST, "ROOM_ENCOURAGE_INVALID_REQUEST", "격려하기 요청 정보가 올바르지 않습니다."),
    ROOM_ENCOURAGE_CANNOT_TARGET_SELF(HttpStatus.BAD_REQUEST, "ROOM_ENCOURAGE_CANNOT_TARGET_SELF", "본인에게는 격려하기를 보낼 수 없습니다."),
    ROOM_ENCOURAGE_TARGET_NOT_FOUND(HttpStatus.NOT_FOUND, "ROOM_ENCOURAGE_TARGET_NOT_FOUND", "격려할 멤버를 찾을 수 없습니다."),
    INVITE_CODE_GENERATION_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "INVITE_CODE_GENERATION_FAILED", "초대코드 생성에 실패했습니다."),

    SECTION_INVALID_REQUEST(HttpStatus.BAD_REQUEST, "SECTION_INVALID_REQUEST", "암송 본문 요청 정보가 올바르지 않습니다."),
    SECTION_NOT_FOUND(HttpStatus.NOT_FOUND, "SECTION_NOT_FOUND", "암송 본문을 찾을 수 없습니다."),
    ROOM_PERMISSION_DENIED(HttpStatus.FORBIDDEN, "ROOM_PERMISSION_DENIED", "암송 본문을 관리할 권한이 없습니다."),
    SECTION_CREATE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "SECTION_CREATE_FAILED", "암송 본문 등록에 실패했습니다."),
    SECTION_UPDATE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "SECTION_UPDATE_FAILED", "암송 본문 수정에 실패했습니다."),

    CHECK_IN_INVALID_REQUEST(HttpStatus.BAD_REQUEST, "CHECK_IN_INVALID_REQUEST", "인증 상태 조회 요청 정보가 올바르지 않습니다."),
    CHECK_IN_CREATE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "CHECK_IN_CREATE_FAILED", "인증 기록 생성에 실패했습니다."),
    CHECK_IN_DETAIL_CREATE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "CHECK_IN_DETAIL_CREATE_FAILED", "인증 상세 기록 생성에 실패했습니다."),
    CHECK_IN_UPDATE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "CHECK_IN_UPDATE_FAILED", "인증 기록 갱신에 실패했습니다."),
    CHECK_IN_FILE_SAVE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "CHECK_IN_FILE_SAVE_FAILED", "음성 파일 저장에 실패했습니다."),
    CHECK_IN_NOT_FOUND(HttpStatus.NOT_FOUND, "CHECK_IN_NOT_FOUND", "인증 기록을 찾을 수 없습니다."),
    AMEN_INVALID_REQUEST(HttpStatus.BAD_REQUEST, "AMEN_INVALID_REQUEST", "아멘 요청 정보가 올바르지 않습니다."),

    CHAT_INVALID_REQUEST(HttpStatus.BAD_REQUEST, "CHAT_INVALID_REQUEST", "채팅 요청 정보가 올바르지 않습니다."),
    CHAT_CREATE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "CHAT_CREATE_FAILED", "채팅 메시지 저장에 실패했습니다."),
    CHAT_READ_UPDATE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "CHAT_READ_UPDATE_FAILED", "채팅 읽음 상태 저장에 실패했습니다."),
    CHECK_IN_READ_UPDATE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "CHECK_IN_READ_UPDATE_FAILED", "인증 읽음 상태 저장에 실패했습니다.");

    private final HttpStatus httpStatus;
    private final String code;
    private final String message;

    ErrorCode(HttpStatus httpStatus, String code, String message) {
        this.httpStatus = httpStatus;
        this.code = code;
        this.message = message;
    }

    public HttpStatus getHttpStatus() {
        return httpStatus;
    }

    public String getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }
}
