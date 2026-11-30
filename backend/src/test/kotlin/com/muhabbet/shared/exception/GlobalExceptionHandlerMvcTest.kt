package com.muhabbet.shared.exception

import com.muhabbet.shared.security.JwtAuthFilter
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.ComponentScan
import org.springframework.context.annotation.FilterType
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.header
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RequestPart
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.multipart.MaxUploadSizeExceededException
import org.springframework.web.multipart.MultipartException
import org.springframework.web.multipart.MultipartFile

/**
 * Drives real requests through the real DispatcherServlet, which is the only way to see this
 * advice's client-error arms: none of the exceptions below is raised inside a controller, so the
 * plain controller unit tests cannot reach them.
 *
 * No database, no Redis, no Docker — [WebMvcTest] builds a web slice and MockMvc dispatches into it.
 */
@WebMvcTest(
    controllers = [ProbeController::class],
    // The slice's component scan includes jakarta.servlet.Filter beans, and JwtAuthFilter needs
    // JwtProvider from the full context. The advice under test needs neither.
    excludeFilters = [
        ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = [JwtAuthFilter::class])
    ]
)
@AutoConfigureMockMvc(addFilters = false)
class GlobalExceptionHandlerMvcTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @Test
    fun `should answer 405 with Allow when the verb is not mapped`() {
        mockMvc.perform(delete("/probe/resource"))
            .andExpect(status().isMethodNotAllowed)
            .andExpect(header().exists("Allow"))
            .andExpect(header().string("Allow", org.hamcrest.Matchers.containsString("GET")))
            .andExpect(header().string("Allow", org.hamcrest.Matchers.containsString("PATCH")))
            .andExpect(jsonPath("$.error.code").value(ErrorCode.VALIDATION_ERROR.name))
    }

    @Test
    fun `should answer 415 when the content type cannot be read`() {
        mockMvc.perform(
            post("/probe/json")
                .contentType(MediaType.TEXT_PLAIN)
                .content("plain")
        )
            .andExpect(status().isUnsupportedMediaType)
            .andExpect(jsonPath("$.error.code").value(ErrorCode.VALIDATION_ERROR.name))
    }

    @Test
    fun `should answer 406 when the accept header cannot be satisfied`() {
        mockMvc.perform(get("/probe/accept").accept(MediaType.APPLICATION_XML))
            .andExpect(status().isNotAcceptable)
            .andExpect(jsonPath("$.error.code").value(ErrorCode.VALIDATION_ERROR.name))
    }

    @Test
    fun `should answer 404 when no handler maps to the address`() {
        mockMvc.perform(get("/probe/no-such-endpoint"))
            .andExpect(status().isNotFound)
            .andExpect(jsonPath("$.error.code").value(ErrorCode.VALIDATION_ERROR.name))
    }

    @Test
    fun `should answer 413 with MEDIA_TOO_LARGE when the upload exceeds the limit`() {
        mockMvc.perform(post("/probe/upload"))
            .andExpect(status().`is`(413))
            .andExpect(jsonPath("$.error.code").value(ErrorCode.MEDIA_TOO_LARGE.name))
    }

    @Test
    fun `should answer 400 when a required query parameter is missing`() {
        mockMvc.perform(get("/probe/param"))
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.error.code").value(ErrorCode.VALIDATION_ERROR.name))
    }

    @Test
    fun `should answer 400 when a required header is missing`() {
        mockMvc.perform(get("/probe/header"))
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.error.code").value(ErrorCode.VALIDATION_ERROR.name))
    }

    @Test
    fun `should answer 400 when a required multipart part is missing`() {
        mockMvc.perform(multipart("/probe/part"))
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.error.code").value(ErrorCode.VALIDATION_ERROR.name))
    }

    @Test
    fun `should keep 500 for a path variable the mapping declares but the URI lacks`() {
        mockMvc.perform(get("/probe/missing-path"))
            .andExpect(status().isInternalServerError)
            .andExpect(jsonPath("$.error.code").value(ErrorCode.INTERNAL_ERROR.name))
    }

    @Test
    fun `should keep 500 for a multipart body that cannot be parsed`() {
        mockMvc.perform(post("/probe/torn"))
            .andExpect(status().isInternalServerError)
            .andExpect(jsonPath("$.error.code").value(ErrorCode.INTERNAL_ERROR.name))
    }
}

/**
 * Endpoints chosen so the MVC infrastructure raises the exception before, or instead of, a
 * controller body — except where that is impossible under MockMvc (multipart limits are not
 * enforced on a pre-built MockMultipartHttpServletRequest), where the controller rethrows the
 * same exception the container would have thrown.
 */
@RestController
@RequestMapping("/probe")
class ProbeController {

    @GetMapping("/resource")
    fun getResource(): Map<String, String> = mapOf("ok" to "true")

    @PatchMapping("/resource")
    fun patchResource(): Map<String, String> = mapOf("ok" to "true")

    @PostMapping("/json", consumes = [MediaType.APPLICATION_JSON_VALUE])
    fun json(@RequestBody body: Map<String, String>): Map<String, String> = body

    @GetMapping("/accept", produces = [MediaType.APPLICATION_JSON_VALUE])
    fun accept(): Map<String, String> = mapOf("ok" to "true")

    @GetMapping("/param")
    fun param(@RequestParam("q") q: String): String = q

    @GetMapping("/header")
    fun header(@RequestHeader("X-Probe") probe: String): String = probe

    @PostMapping("/part", consumes = [MediaType.MULTIPART_FORM_DATA_VALUE])
    fun part(@RequestPart("file") file: MultipartFile): String = file.name

    @GetMapping("/missing-path")
    fun missingPath(@PathVariable("id") id: String): String = id

    @PostMapping("/upload")
    fun upload(): String = throw MaxUploadSizeExceededException(1024L)

    @PostMapping("/torn")
    fun torn(): String = throw MultipartException("torn body")
}
