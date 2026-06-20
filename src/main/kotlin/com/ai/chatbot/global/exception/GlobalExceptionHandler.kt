package com.ai.chatbot.global.exception

import com.ai.chatbot.global.common.response.ApiResponse
import org.slf4j.LoggerFactory
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.core.AuthenticationException
import org.springframework.web.HttpRequestMethodNotSupportedException
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.MissingServletRequestParameterException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.context.request.async.AsyncRequestNotUsableException
import org.springframework.web.context.request.async.AsyncRequestTimeoutException
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException
import org.springframework.web.servlet.resource.NoResourceFoundException

@RestControllerAdvice
class GlobalExceptionHandler {

    private val log = LoggerFactory.getLogger(GlobalExceptionHandler::class.java)

    // 비즈니스 예외
    @ExceptionHandler(ServiceException::class)
    fun handleServiceException(ex: ServiceException): ResponseEntity<ApiResponse<Void>> {
        val rc = ex.returnCode
        log.warn("ServiceException: code={}, status={}, msg={}", rc.code, rc.status, ex.message)
        return ResponseEntity.status(rc.status)
            .contentType(MediaType.APPLICATION_JSON)
            .body(ApiResponse.failure(rc))
    }

    // 인증 예외
    @ExceptionHandler(AuthenticationException::class)
    fun handleAuthentication(ex: AuthenticationException): ResponseEntity<ApiResponse<Void>> {
        log.warn("AuthenticationException: {}", ex.message)
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
            .contentType(MediaType.APPLICATION_JSON)
            .body(ApiResponse.failure(ReturnCode.UNAUTHORIZED))
    }

    // 인가 예외
    @ExceptionHandler(AccessDeniedException::class)
    fun handleAccessDenied(ex: AccessDeniedException): ResponseEntity<ApiResponse<Void>> {
        log.warn("AccessDeniedException: {}", ex.message)
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
            .contentType(MediaType.APPLICATION_JSON)
            .body(ApiResponse.failure(ReturnCode.FORBIDDEN))
    }

    // @Valid 검증 실패
    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleValidation(ex: MethodArgumentNotValidException): ResponseEntity<ApiResponse<Map<String, String>>> {
        val errors = ex.bindingResult.fieldErrors.associate { it.field to (it.defaultMessage ?: "") }
        log.warn("Validation failed: {}", errors)
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
            .contentType(MediaType.APPLICATION_JSON)
            .body(ApiResponse.failure(ReturnCode.BAD_REQUEST, errors))
    }

    // 잘못된 요청 본문/타입/파라미터 누락
    @ExceptionHandler(
        HttpMessageNotReadableException::class,
        MethodArgumentTypeMismatchException::class,
        MissingServletRequestParameterException::class,
    )
    fun handleBadRequest(ex: Exception): ResponseEntity<ApiResponse<Map<String, String>>> {
        log.warn("Bad request: {}", ex.message)
        val detail = mapOf("reason" to "요청 형식이 올바르지 않습니다.")
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
            .contentType(MediaType.APPLICATION_JSON)
            .body(ApiResponse.failure(ReturnCode.BAD_REQUEST, detail))
    }

    // 지원하지 않는 HTTP 메서드
    @ExceptionHandler(HttpRequestMethodNotSupportedException::class)
    fun handleMethodNotAllowed(ex: HttpRequestMethodNotSupportedException): ResponseEntity<ApiResponse<Map<String, String>>> {
        log.warn("Method not allowed: {}", ex.message)
        val detail = mapOf("reason" to "지원하지 않는 HTTP 메서드입니다.")
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED)
            .contentType(MediaType.APPLICATION_JSON)
            .body(ApiResponse.failure(ReturnCode.BAD_REQUEST, detail))
    }

    // 존재하지 않는 리소스 요청
    @ExceptionHandler(NoResourceFoundException::class)
    fun handleNoResourceFound(ex: NoResourceFoundException): ResponseEntity<ApiResponse<Void>> {
        log.warn("No resource found: {}", ex.resourcePath)
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
            .contentType(MediaType.APPLICATION_JSON)
            .body(ApiResponse.failure(ReturnCode.NOT_FOUND))
    }

    // 데이터 무결성 제약 조건 위반
    @ExceptionHandler(DataIntegrityViolationException::class)
    fun handleDataIntegrity(ex: DataIntegrityViolationException): ResponseEntity<ApiResponse<Map<String, String>>> {
        log.warn("Data integrity violation", ex)
        val detail = mapOf("reason" to "데이터 무결성 제약 조건 위반")
        return ResponseEntity.status(HttpStatus.CONFLICT)
            .contentType(MediaType.APPLICATION_JSON)
            .body(ApiResponse.failure(ReturnCode.CONFLICT, detail))
    }

    // SSE 비동기 요청 타임아웃
    @ExceptionHandler(AsyncRequestTimeoutException::class)
    fun handleAsyncRequestTimeout(ex: AsyncRequestTimeoutException): ResponseEntity<Void> {
        log.warn("Async request timeout: {}", ex.message)
        return ResponseEntity.noContent().build()
    }

    // SSE 비동기 요청 중 클라이언트 연결 끊김
    @ExceptionHandler(AsyncRequestNotUsableException::class)
    fun handleAsyncRequestNotUsable(ex: AsyncRequestNotUsableException): ResponseEntity<Void> {
        log.debug("Client disconnected: {}", ex.message)
        return ResponseEntity.noContent().build()
    }

    // 최종 catch-all
    @ExceptionHandler(Exception::class)
    fun handleGeneralException(ex: Exception): ResponseEntity<ApiResponse<Void>> {
        log.error("Unexpected error", ex)
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
            .contentType(MediaType.APPLICATION_JSON)
            .body(ApiResponse.failure(ReturnCode.INTERNAL_SERVER_ERROR))
    }
}
