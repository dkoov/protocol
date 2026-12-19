package ru.protokol.app.core.network

import ru.protokol.app.core.network.dto.UpdateMeRequest
import ru.protokol.app.core.network.dto.ChangeEmailRequest
import ru.protokol.app.core.network.dto.ChangeEmailResponseDto
import ru.protokol.app.core.network.dto.ConfirmEmailChangeRequest
import okhttp3.MultipartBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Streaming
import okhttp3.ResponseBody
import ru.protokol.app.core.network.dto.AuthProvidersDto
import ru.protokol.app.core.network.dto.AuthResponseDto
import ru.protokol.app.core.network.dto.EmailRequest
import ru.protokol.app.core.network.dto.OAuthExchangeRequest
import ru.protokol.app.core.network.dto.RegisterResponseDto
import ru.protokol.app.core.network.dto.ResetPasswordRequest
import ru.protokol.app.core.network.dto.VerifyEmailRequest
import ru.protokol.app.core.network.dto.CancelMeetingResponseDto
import ru.protokol.app.core.network.dto.CreateMeetingRequest
import ru.protokol.app.core.network.dto.CreatePaymentRequest
import ru.protokol.app.core.network.dto.PaymentDto
import ru.protokol.app.core.network.dto.ProductListDto
import ru.protokol.app.core.network.dto.LoginRequest
import ru.protokol.app.core.network.dto.MeetingDocumentDto
import ru.protokol.app.core.network.dto.MeetingDocumentListDto
import ru.protokol.app.core.network.dto.MeetingDto
import ru.protokol.app.core.network.dto.MeetingPageDto
import ru.protokol.app.core.network.dto.MeetingStatusResponseDto
import ru.protokol.app.core.network.dto.RefreshRequest
import ru.protokol.app.core.network.dto.RegisterRequest
import ru.protokol.app.core.network.dto.RenameSpeakerRequest
import ru.protokol.app.core.network.dto.SpeakerDto
import ru.protokol.app.core.network.dto.TaskDto
import ru.protokol.app.core.network.dto.TaskInputRequest
import ru.protokol.app.core.network.dto.TaskListDto
import ru.protokol.app.core.network.dto.TaskPageDto
import ru.protokol.app.core.network.dto.TaskEditRequest
import ru.protokol.app.core.network.dto.TaskPatchRequest
import ru.protokol.app.core.network.dto.TokenPairDto
import ru.protokol.app.core.network.dto.TranscriptDto
import ru.protokol.app.core.network.dto.UpdateMeetingRequest
import ru.protokol.app.core.network.dto.UserDto

/**
 * Клиент к серверу «Протокол». Один в один повторяет `openapi.yaml` из корня репозитория.
 * Токен подставляет [AuthInterceptor], просроченный access-токен обновляет [TokenAuthenticator].
 * Ошибки сервера приходят как [retrofit2.HttpException]; тело разбирается через [ApiException.from].
 */
interface ProtokolApi {

    // ------------------------------------------------------------ auth

    @POST("auth/register")
    suspend fun register(@Body body: RegisterRequest): RegisterResponseDto

    @POST("auth/email/verify")
    suspend fun verifyEmail(@Body body: VerifyEmailRequest): AuthResponseDto

    @POST("auth/email/resend")
    suspend fun resendCode(@Body body: EmailRequest)

    @POST("auth/password/forgot")
    suspend fun forgotPassword(@Body body: EmailRequest)

    @POST("auth/password/reset")
    suspend fun resetPassword(@Body body: ResetPasswordRequest): AuthResponseDto

    @GET("auth/providers")
    suspend fun getAuthProviders(): AuthProvidersDto

    /** Одноразовый код из ссылки protokol://auth?code=… после входа через Яндекс ID. */
    @POST("auth/oauth/exchange")
    suspend fun oauthExchange(@Body body: OAuthExchangeRequest): AuthResponseDto

    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): AuthResponseDto

    @POST("auth/refresh")
    suspend fun refresh(@Body body: RefreshRequest): TokenPairDto

    @POST("auth/logout")
    suspend fun logout(@Body body: RefreshRequest)

    // ------------------------------------------------------------ users

    @GET("users/me")
    suspend fun getMe(): UserDto

    @DELETE("users/me")
    suspend fun deleteMe()

    @PATCH("users/me")
    suspend fun updateMe(@Body body: UpdateMeRequest): UserDto

    @POST("users/me/email")
    suspend fun changeEmail(@Body body: ChangeEmailRequest): ChangeEmailResponseDto

    @POST("users/me/email/confirm")
    suspend fun confirmEmailChange(@Body body: ConfirmEmailChangeRequest): UserDto

    // ------------------------------------------------------------ billing

    @GET("billing/products")
    suspend fun getProducts(): ProductListDto

    @POST("billing/payments")
    suspend fun createPayment(@Body body: CreatePaymentRequest): PaymentDto

    @GET("billing/payments/{paymentId}")
    suspend fun getPayment(@Path("paymentId") paymentId: String): PaymentDto

    // ------------------------------------------------------------ meetings

    /** @param status `ready` | `processing` | `failed` или null — все. */
    @GET("meetings")
    suspend fun getMeetings(
        @Query("status") status: String? = null,
        @Query("q") query: String? = null,
        @Query("cursor") cursor: String? = null,
        @Query("limit") limit: Int? = null,
    ): MeetingPageDto

    @POST("meetings")
    suspend fun createMeeting(@Body body: CreateMeetingRequest): MeetingDto

    @GET("meetings/{meetingId}")
    suspend fun getMeeting(@Path("meetingId") meetingId: String): MeetingDto

    @PATCH("meetings/{meetingId}")
    suspend fun updateMeeting(@Path("meetingId") meetingId: String, @Body body: UpdateMeetingRequest): MeetingDto

    @DELETE("meetings/{meetingId}")
    suspend fun deleteMeeting(@Path("meetingId") meetingId: String)

    /** Часть `file` — аудио с content-type `audio/mp4`, `audio/ogg` или `audio/wav`. */
    @Multipart
    @POST("meetings/{meetingId}/audio")
    suspend fun uploadAudio(
        @Path("meetingId") meetingId: String,
        @Part file: MultipartBody.Part,
    ): MeetingStatusResponseDto

    /** Остановить обработку: встреча удаляется, минуты списываются только за уже распознанное. */
    @POST("meetings/{meetingId}/cancel")
    suspend fun cancelProcessing(@Path("meetingId") meetingId: String): CancelMeetingResponseDto

    @GET("meetings/{meetingId}/status")
    suspend fun getMeetingStatus(@Path("meetingId") meetingId: String): MeetingStatusResponseDto

    // ------------------------------------------------------------ transcript

    @GET("meetings/{meetingId}/transcript")
    suspend fun getTranscript(
        @Path("meetingId") meetingId: String,
        @Query("cursor") cursor: String? = null,
        @Query("limit") limit: Int? = null,
    ): TranscriptDto

    @PATCH("meetings/{meetingId}/speakers/{speakerId}")
    suspend fun renameSpeaker(
        @Path("meetingId") meetingId: String,
        @Path("speakerId") speakerId: String,
        @Body body: RenameSpeakerRequest,
    ): SpeakerDto

    // ------------------------------------------------------------ documents

    @GET("meetings/{meetingId}/documents")
    suspend fun getDocuments(@Path("meetingId") meetingId: String): MeetingDocumentListDto

    /** PDF, DOCX, TXT или MD до 20 МБ. */
    @Multipart
    @POST("meetings/{meetingId}/documents")
    suspend fun uploadDocument(
        @Path("meetingId") meetingId: String,
        @Part file: MultipartBody.Part,
    ): MeetingDocumentDto

    @DELETE("meetings/{meetingId}/documents/{documentId}")
    suspend fun deleteDocument(@Path("meetingId") meetingId: String, @Path("documentId") documentId: String)

    /** Пересчитать итоги по готовой расшифровке и текущим документам. */
    @POST("meetings/{meetingId}/resummarize")
    suspend fun resummarize(@Path("meetingId") meetingId: String): MeetingStatusResponseDto

    /** Протокол одним файлом (Word или PDF). */
    @Streaming
    @GET("meetings/{meetingId}/export")
    suspend fun exportMeeting(
        @Path("meetingId") meetingId: String,
        @Query("format") format: String,
        @Query("transcript") transcript: Boolean,
        @Query("tz") timeZone: String,
    ): ResponseBody

    // ------------------------------------------------------------ tasks

    @GET("tasks")
    suspend fun getTasks(
        @Query("done") done: Boolean? = null,
        @Query("cursor") cursor: String? = null,
        @Query("limit") limit: Int? = null,
    ): TaskPageDto

    @GET("meetings/{meetingId}/tasks")
    suspend fun getMeetingTasks(@Path("meetingId") meetingId: String): TaskListDto

    @POST("meetings/{meetingId}/tasks")
    suspend fun createTask(@Path("meetingId") meetingId: String, @Body body: TaskInputRequest): TaskDto

    @PATCH("tasks/{taskId}")
    suspend fun updateTask(@Path("taskId") taskId: String, @Body body: TaskPatchRequest): TaskDto

    /** Правка задачи из приложения: текст, ответственный и срок (в том числе «без срока»). */
    @PATCH("tasks/{taskId}")
    suspend fun editTask(@Path("taskId") taskId: String, @Body body: TaskEditRequest): TaskDto

    @DELETE("tasks/{taskId}")
    suspend fun deleteTask(@Path("taskId") taskId: String)
}
