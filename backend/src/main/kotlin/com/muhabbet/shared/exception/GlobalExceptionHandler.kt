package com.muhabbet.shared.exception

import com.muhabbet.shared.dto.ApiError
import com.muhabbet.shared.dto.ApiResponse
import org.slf4j.LoggerFactory
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.HttpMediaTypeNotAcceptableException
import org.springframework.web.HttpMediaTypeNotSupportedException
import org.springframework.web.HttpRequestMethodNotSupportedException
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.MissingRequestHeaderException
import org.springframework.web.bind.MissingServletRequestParameterException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException
import org.springframework.web.multipart.MaxUploadSizeExceededException
import org.springframework.web.multipart.support.MissingServletRequestPartException
import org.springframework.web.servlet.NoHandlerFoundException
import org.springframework.web.servlet.resource.NoResourceFoundException
import java.time.Instant

@RestControllerAdvice
class GlobalExceptionHandler {

    private val log = LoggerFactory.getLogger(javaClass)

    @ExceptionHandler(BusinessException::class)
    fun handleBusiness(ex: BusinessException): ResponseEntity<ApiResponse<Nothing>> {
        log.warn("Business error: {} - {}", ex.errorCode, ex.message)
        return ResponseEntity
            .status(ex.errorCode.httpStatus)
            .body(
                ApiResponse(
                    error = ApiError(
                        code = ex.errorCode.name,
                        message = ex.message
                    ),
                    timestamp = Instant.now().toString()
                )
            )
    }

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleValidation(ex: MethodArgumentNotValidException): ResponseEntity<ApiResponse<Nothing>> {
        val message = ex.bindingResult.fieldErrors
            .joinToString("; ") { "${it.field}: ${it.defaultMessage}" }
        log.warn("Validation error: {}", message)
        return ResponseEntity
            .badRequest()
            .body(
                ApiResponse(
                    error = ApiError(
                        code = ErrorCode.VALIDATION_ERROR.name,
                        message = message
                    ),
                    timestamp = Instant.now().toString()
                )
            )
    }

    /**
     * Malformed inputs that Spring/JVM raise before they reach the service layer:
     * a bad UUID in a path variable (`MethodArgumentTypeMismatchException`) or in a request body
     * (`UUID.fromString` → `IllegalArgumentException`). These are client errors → 400, not 500.
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException::class, IllegalArgumentException::class)
    fun handleBadRequest(ex: Exception): ResponseEntity<ApiResponse<Nothing>> {
        log.warn("Bad request: {}", ex.message)
        return ResponseEntity
            .badRequest()
            .body(
                ApiResponse(
                    error = ApiError(
                        code = ErrorCode.VALIDATION_ERROR.name,
                        message = ErrorCode.VALIDATION_ERROR.defaultMessage
                    ),
                    timestamp = Instant.now().toString()
                )
            )
    }

    /**
     * A body the deserializer cannot read is the caller's mistake, not ours. Without this it fell
     * through to [handleUnexpected] and answered 500 `INTERNAL_ERROR` with an ERROR-level stack
     * trace — telling the caller the server had broken and inviting a retry that could never
     * succeed, while letting anyone fill the production log with ERROR noise by posting junk.
     *
     * The decoder's own message is passed through because it names the offending key, which is the
     * only thing that makes the 400 actionable ("unknown key 'code'" — the field is `otp`).
     */
    @ExceptionHandler(HttpMessageNotReadableException::class)
    fun handleUnreadableBody(ex: HttpMessageNotReadableException): ResponseEntity<ApiResponse<Nothing>> {
        log.warn("Unreadable request body: {}", ex.mostSpecificCause.message)
        return ResponseEntity
            .badRequest()
            .body(
                ApiResponse(
                    error = ApiError(
                        code = ErrorCode.VALIDATION_ERROR.name,
                        message = ex.mostSpecificCause.message ?: ErrorCode.VALIDATION_ERROR.defaultMessage
                    ),
                    timestamp = Instant.now().toString()
                )
            )
    }

    // ─── Spring MVC's client-error family ────────────────────
    //
    // These are raised by the DispatcherServlet and its argument resolvers before any controller
    // runs. This advice is consulted by ExceptionHandlerExceptionResolver, which comes before
    // Spring's own DefaultHandlerExceptionResolver, so the bare @ExceptionHandler(Exception::class)
    // at the bottom of this class used to swallow the whole family and answer 500 INTERNAL_ERROR at
    // ERROR level — reporting a caller's mistake as a server outage and filling the log with noise
    // anyone could trigger. Each arm below answers the status the protocol defines and logs it as
    // what it is: a client mistake.
    //
    // Deliberately NOT listed here:
    //  * MissingPathVariableException stays a 500. A path variable the mapping declares and the URI
    //    does not supply is our own routing bug, not the caller's.
    //  * MultipartException stays a 500. A torn body can also mean the server's temp directory is
    //    unwritable, and blaming the client for that would bury a real fault.
    // Both still reach handleUnexpected, which keeps their ERROR log and full stack trace.

    /**
     * A verb the endpoint does not answer (RFC 9110 §15.5.6). The [Allow] header is mandatory in a
     * 405 and is taken from the exception, which Spring populates with the mapping's methods.
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException::class)
    fun handleMethodNotSupported(ex: HttpRequestMethodNotSupportedException): ResponseEntity<ApiResponse<Nothing>> {
        log.warn("Method not allowed: {}", ex.message)
        return clientError(HttpStatus.METHOD_NOT_ALLOWED, ErrorCode.VALIDATION_ERROR, ex.message, ex.headers)
    }

    /** A `Content-Type` no converter can read (RFC 9110 §15.5.16). */
    @ExceptionHandler(HttpMediaTypeNotSupportedException::class)
    fun handleUnsupportedMediaType(ex: HttpMediaTypeNotSupportedException): ResponseEntity<ApiResponse<Nothing>> {
        log.warn("Unsupported content type: {}", ex.message)
        return clientError(HttpStatus.UNSUPPORTED_MEDIA_TYPE, ErrorCode.VALIDATION_ERROR, ex.message)
    }

    /**
     * An `Accept` header we cannot satisfy (RFC 9110 §15.5.7). The response is written as JSON
     * regardless, because the caller's `Accept` is precisely what cannot be honoured — letting the
     * normal content negotiation run here would fail to write the very error explaining why.
     */
    @ExceptionHandler(HttpMediaTypeNotAcceptableException::class)
    fun handleNotAcceptable(ex: HttpMediaTypeNotAcceptableException): ResponseEntity<ApiResponse<Nothing>> {
        log.warn("Not acceptable: {}", ex.message)
        return clientError(HttpStatus.NOT_ACCEPTABLE, ErrorCode.VALIDATION_ERROR, ex.message)
    }

    /**
     * An address that maps to no handler ([NoHandlerFoundException]) or to a static resource that
     * does not exist ([NoResourceFoundException]).
     *
     * Logged at DEBUG on purpose: scanners walk every URL they can think of, so at WARN — let alone
     * the ERROR this used to be — routine scanning looks like an outage and hides real ones.
     */
    @ExceptionHandler(NoHandlerFoundException::class, NoResourceFoundException::class)
    fun handleNotFound(ex: Exception): ResponseEntity<ApiResponse<Nothing>> {
        log.debug("No handler for request: {}", ex.message)
        return clientError(HttpStatus.NOT_FOUND, ErrorCode.VALIDATION_ERROR, ex.message)
    }

    /**
     * An upload over `spring.servlet.multipart.max-file-size` (RFC 9110 §15.5.14). Reuses
     * [ErrorCode.MEDIA_TOO_LARGE], whose status is already 413 and whose meaning is exactly this, so
     * the client sees the same code whether the limit was hit here or inside the media module.
     */
    @ExceptionHandler(MaxUploadSizeExceededException::class)
    fun handleUploadTooLarge(ex: MaxUploadSizeExceededException): ResponseEntity<ApiResponse<Nothing>> {
        log.warn("Upload too large: {}", ex.message)
        return clientError(HttpStatus.PAYLOAD_TOO_LARGE, ErrorCode.MEDIA_TOO_LARGE, ex.message)
    }

    /**
     * A required query parameter, header or multipart part the caller did not send (RFC 9110
     * §15.5.1). The resolver's message names the missing item, which is what makes the 400
     * actionable; it identifies the mistake without repeating the injectable "missing parameter"
     * text back.
     */
    @ExceptionHandler(
        MissingServletRequestParameterException::class,
        MissingRequestHeaderException::class,
        MissingServletRequestPartException::class
    )
    fun handleMissingRequestValue(ex: Exception): ResponseEntity<ApiResponse<Nothing>> {
        log.warn("Missing request value: {}", ex.message)
        return clientError(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_ERROR, ex.message)
    }

    @ExceptionHandler(Exception::class)
    fun handleUnexpected(ex: Exception): ResponseEntity<ApiResponse<Nothing>> {
        log.error("Unexpected error", ex)
        return ResponseEntity
            .internalServerError()
            .body(
                ApiResponse(
                    error = ApiError(
                        code = ErrorCode.INTERNAL_ERROR.name,
                        message = ErrorCode.INTERNAL_ERROR.defaultMessage
                    ),
                    timestamp = Instant.now().toString()
                )
            )
    }

    /**
     * The envelope every client-error arm above returns. `Content-Type` is always JSON, so an
     * `Accept` header that cannot be satisfied still gets the explanation rather than a second
     * failure while writing it. [headers] carries protocol-mandated fields such as 405's `Allow`.
     */
    private fun clientError(
        status: HttpStatus,
        code: ErrorCode,
        message: String?,
        headers: HttpHeaders = HttpHeaders.EMPTY
    ): ResponseEntity<ApiResponse<Nothing>> =
        ResponseEntity
            .status(status)
            .contentType(MediaType.APPLICATION_JSON)
            .headers(headers)
            .body(
                ApiResponse(
                    error = ApiError(
                        code = code.name,
                        message = message ?: code.defaultMessage
                    ),
                    timestamp = Instant.now().toString()
                )
            )
}
