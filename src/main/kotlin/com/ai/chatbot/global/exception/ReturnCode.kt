package com.ai.chatbot.global.exception

enum class ReturnCode(
    val status: Int,
    val code: String,
    val message: String,
) {
    // 공통
    SUCCESS(200, "SUCCESS_001", "요청에 성공하였습니다."),
    INTERNAL_SERVER_ERROR(500, "INTERNAL_SERVER_ERROR", "서버 내부 오류가 발생했습니다."),
    BAD_REQUEST(400, "COMMON_400", "적절하지 않은 요청입니다."),
    UNAUTHORIZED(401, "COMMON_401", "인증이 필요합니다."),
    FORBIDDEN(403, "COMMON_403", "권한이 없습니다."),
    NOT_FOUND(404, "COMMON_404", "대상을 찾을 수 없습니다."),
    CONFLICT(409, "COMMON_409", "요청이 현재 리소스 상태와 충돌합니다."),

    // Page
    PAGE_REQUEST_FAIL(400, "PAGE_001", "적절하지 않은 페이지 요청입니다."),

    // Auth
    INVALID_CREDENTIALS(401, "AUTH_001", "이메일 또는 패스워드가 올바르지 않습니다."),

    // Member
    EMAIL_ALREADY_EXISTS(409, "MEMBER_001", "이미 존재하는 이메일입니다."),
    MEMBER_NOT_FOUND(404, "MEMBER_002", "사용자를 찾을 수 없습니다."),

    // Thread
    THREAD_NOT_FOUND(404, "THREAD_001", "스레드를 찾을 수 없습니다."),
    THREAD_NOT_MEMBER(403, "THREAD_002", "해당 스레드의 멤버가 아닙니다."),

    // Feedback
    FEEDBACK_NOT_FOUND(404, "FEEDBACK_001", "피드백을 찾을 수 없습니다."),
    FEEDBACK_ALREADY_EXISTS(409, "FEEDBACK_002", "이미 해당 대화에 피드백이 존재합니다."),
}
