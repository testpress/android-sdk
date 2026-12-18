package `in`.testpress.course.network

import `in`.testpress.core.TestpressSdk
import `in`.testpress.course.api.TestpressCourseApiClient
import `in`.testpress.course.api.TestpressCourseApiClient.*
import `in`.testpress.database.entities.*
import `in`.testpress.exam.api.TestpressExamApiClient
import `in`.testpress.exam.network.NetworkAttempt
import `in`.testpress.exam.network.NetworkExamContent
import `in`.testpress.exam.network.NetworkLanguage
import `in`.testpress.models.TestpressApiResponse
import `in`.testpress.models.greendao.Course
import `in`.testpress.network.RetrofitCall
import `in`.testpress.course.network.NetworkVideoQuestionResponse
import `in`.testpress.network.TestpressApiClient
import `in`.testpress.v2_4.models.ApiResponse
import `in`.testpress.v2_4.models.ContentsListResponse
import android.content.Context
import retrofit2.http.*

interface CourseService {
    @GET("{content_url}")
    fun getNetworkContent(
        @Path(value = "content_url", encoded = true) contentUrl: String
    ): RetrofitCall<NetworkContent>

    @POST(TestpressCourseApiClient.CONTENTS_PATH + "{content_id}" + TestpressCourseApiClient.ATTEMPTS_PATH)
    fun createContentAttempt(
        @Path(value = "content_id", encoded = true) contentId: Long,
        @Body queryParams: HashMap<String, Int>
    ): RetrofitCall<NetworkContentAttempt>

    @GET
    fun getContentAttempts(@Url attemptsUrl: String): RetrofitCall<TestpressApiResponse<NetworkContentAttempt>>

    @PUT("{end_exam_url}")
    fun endAttempt(
        @Path(value = "end_exam_url", encoded = true) endExamUrlFrag: String?
    ): RetrofitCall<NetworkAttempt>

    @PUT("{end_exam_url}")
    fun endContentAttempt(
        @Path(value = "end_exam_url", encoded = true) endExamUrlFrag: String?
    ): RetrofitCall<NetworkContentAttempt>

    @GET("{contents_url}")
    fun getContents(
        @Path(value = "contents_url", encoded = true) contentUrl: String,
        @QueryMap queryParams: HashMap<String, Any>
    ): RetrofitCall<ApiResponse<ContentsListResponse>>

    @GET(TestpressCourseApiClient.COURSE_LIST_PATH)
    fun getCourses(@QueryMap queryParams: HashMap<String, Any>): RetrofitCall<TestpressApiResponse<Course>>

    @POST(TestpressCourseApiClient.VIDEO_CONTENT_ATTEMPT_UPDATE_PATH)
    fun syncVideoWatchData(
        @Body arguments: HashMap<String, Any>
    ): RetrofitCall<Void>

    @POST("/api/v2.5/chapter_contents/{content_id}/drm_license/")
    fun getDRMLicenseURL(
        @Path(value = "content_id", encoded = true) contentId: Long, 
        @Query("download") download: Boolean?,
        @Body arguments: HashMap<String, Any>
    ): RetrofitCall<NetworkDRMLicenseAPIResult>

    @GET(TestpressCourseApiClient.APP_FESTIVE_CAMPAIGN_PATH)
    fun getAppFestiveCampaign(): RetrofitCall<NetworkAppFestiveCampaign>

    @GET(V5_PRODUCTS_LIST_PATH + PRODUCTS_CATEGORIES_PATH)
    fun getProductsCategories(
        @QueryMap arguments: HashMap<String, Any>
    ): RetrofitCall<ApiResponse<List<ProductCategoryEntity>>>

    @GET("$COURSE_PATH_v2_5{course_id}$RUNNING_CONTENTS_PATH")
    suspend fun getRunningContents(
        @Path(value = "course_id", encoded = true) courseId: Long,
        @QueryMap queryParams: HashMap<String, Any>
    ): ApiResponse<List<ContentEntityLite>>

    @GET("$COURSE_PATH_v2_5{course_id}$UPCOMING_CONTENTS_PATH")
    suspend fun getUpcomingContents(
        @Path(value = "course_id", encoded = true) courseId: Long,
        @QueryMap queryParams: HashMap<String, Any>
    ): ApiResponse<List<ContentEntityLite>>

    @GET("$CONTENTS_PATH_v2_4{content_id}/")
    fun getNetworkContentWithId(
        @Path(value = "content_id", encoded = true) contentId: Long
    ): RetrofitCall<NetworkContent>

    @GET("${TestpressExamApiClient.EXAMS_LIST_v2_3_PATH}{exam_slug}${TestpressExamApiClient.LANGUAGES_PATH}")
    fun getLanguages(
        @Path(value = "exam_slug", encoded = true) examSlug: String?
    ): RetrofitCall<TestpressApiResponse<NetworkLanguage>>

    @GET("api/v2.4/exams/{exam_id}/questions/")
    fun getQuestions(
        @Path(value = "exam_id", encoded = true) examId: Long,
        @QueryMap queryParams: HashMap<String, Any>
    ): RetrofitCall<ApiResponse<NetworkOfflineQuestionResponse>>

    @GET("api/v3/exams/")
    fun getExams(
        @QueryMap queryParams: HashMap<String, Any>
    ): RetrofitCall<ApiResponse<List<NetworkExamContent>>>

    @POST("/api/v3/exams/{exam_id}/submit-offline-exam-answers/")
    fun updateOfflineAnswers(
        @Path(value = "exam_id", encoded = true) examId: Long,
        @Body arguments: HashMap<String, Any>
    ): RetrofitCall<HashMap<String,String>>

    @GET("api/v2.5/video_contents/{video_content_id}/questions/")
    fun getVideoQuestions(
        @Path(value = "video_content_id", encoded = true) videoContentId: Long
    ): RetrofitCall<NetworkVideoQuestionResponse>

    @GET("/api/v3/bookmarks/")
    fun getBookmarks(
        @QueryMap queryParams: HashMap<String, Any>
    ): RetrofitCall<ApiResponse<BookmarksListApiResponse>>

    @POST("/api/v3/bookmarks/")
    fun createBookmark(
        @Body bookmark: HashMap<String, Any>
    ): RetrofitCall<NetworkBookmark>

    @DELETE("/api/v3/bookmarks/{id}/")
    fun deleteBookmark(
        @Path(value = "id", encoded = true) bookmarkId: Long
    ): RetrofitCall<Void>

    @GET("/api/v3/contents/{content_id}/annotations/highlights/")
    fun getHighlights(
        @Path(value = "content_id", encoded = true) contentId: Long
    ): RetrofitCall<ApiResponse<List<NetworkHighlight>>>

    @POST("/api/v3/contents/{content_id}/annotations/highlights/")
    fun createHighlight(
        @Path(value = "content_id", encoded = true) contentId: Long,
        @Body highlight: HashMap<String, Any>
    ): RetrofitCall<NetworkHighlight>

    @DELETE("/api/v3/contents/{content_id}/annotations/highlights/{id}/")
    fun deleteHighlight(
        @Path(value = "content_id", encoded = true) contentId: Long,
        @Path(value = "id", encoded = true) highlightId: Long
    ): RetrofitCall<Void>

    @GET("/api/v3/contents/{content_id}/artifacts/")
    fun getArtifacts(
        @Path(value = "content_id", encoded = true) contentId: Long
    ): RetrofitCall<NetworkContentArtifactsResponse>
}


class CourseNetwork(context: Context) : TestpressApiClient(context, TestpressSdk.getTestpressSession(context)) {
    private fun getCourseService() = retrofit.create(CourseService::class.java)

    fun getNetworkContent(url: String): RetrofitCall<NetworkContent> {
        return getCourseService().getNetworkContent(url)
    }

    fun createContentAttempt(
        contentId: Long,
        queryParams: HashMap<String, Int> = hashMapOf()
    ): RetrofitCall<NetworkContentAttempt> {
        return getCourseService().createContentAttempt(contentId, queryParams)
    }

    fun getVideoQuestions(videoContentId: Long): RetrofitCall<NetworkVideoQuestionResponse> {
        return getCourseService().getVideoQuestions(videoContentId)
    }

    fun getContentAttempts(url: String): RetrofitCall<TestpressApiResponse<NetworkContentAttempt>> {
        return getCourseService().getContentAttempts(url)
    }

    fun endAttempt(url: String):  RetrofitCall<NetworkAttempt> {
        return getCourseService().endAttempt(url)
    }

    fun endContentAttempt(url: String):  RetrofitCall<NetworkContentAttempt> {
        return getCourseService().endContentAttempt(url)
    }

    fun getContents(url: String, arguments: HashMap<String, Any>): RetrofitCall<ApiResponse<ContentsListResponse>> {
        return getCourseService().getContents(url, arguments)
    }

    fun getCourses(arguments: HashMap<String, Any>): RetrofitCall<TestpressApiResponse<Course>> {
        return getCourseService().getCourses(arguments)
    }

    fun syncVideoWatchData(arguments: HashMap<String, Any>): RetrofitCall<Void> {
        return getCourseService().syncVideoWatchData(arguments)
    }

    fun getDRMLicenseURL(contentId: Long, isDownload: Boolean = false): RetrofitCall<NetworkDRMLicenseAPIResult> {
        return getCourseService().getDRMLicenseURL(
            contentId = contentId,
            download = if (isDownload) true else null,
            arguments = hashMapOf("download" to isDownload)
        )
    }

    fun getAppFestiveCampaign(): RetrofitCall<NetworkAppFestiveCampaign> {
        return getCourseService().getAppFestiveCampaign()
    }

    fun getProductsCategories(arguments: HashMap<String, Any>): RetrofitCall<ApiResponse<List<ProductCategoryEntity>>> {
        return getCourseService().getProductsCategories(arguments)
    }

    suspend fun getRunningContents(courseId: Long, arguments: HashMap<String, Any>): ApiResponse<List<ContentEntityLite>> {
        return getCourseService().getRunningContents(courseId, arguments)
    }

    suspend fun getUpcomingContents(courseId: Long, arguments: HashMap<String, Any>): ApiResponse<List<ContentEntityLite>> {
        return getCourseService().getUpcomingContents(courseId, arguments)
    }

    fun getNetworkContentWithId(contentId: Long): RetrofitCall<NetworkContent> {
        return getCourseService().getNetworkContentWithId(contentId)
    }

    fun getLanguages(slug: String): RetrofitCall<TestpressApiResponse<NetworkLanguage>> {
        return getCourseService().getLanguages(slug)
    }

    fun getQuestions(
        examId: Long,
        queryParams: HashMap<String, Any>
    ): RetrofitCall<ApiResponse<NetworkOfflineQuestionResponse>> {
        return getCourseService().getQuestions(examId, queryParams)
    }

    fun getExams(
        queryParams: HashMap<String, Any>
    ): RetrofitCall<ApiResponse<List<NetworkExamContent>>> {
        return getCourseService().getExams(queryParams)
    }

    fun updateOfflineAnswers(
        examId: Long,
        offlineAttempt: OfflineAttemptDetail,
        offlineAnswers: List<OfflineAnswer>
    ): RetrofitCall<HashMap<String,String>> {
        val body = hashMapOf(
            "offline_attempt" to offlineAttempt,
            "offline_answers" to offlineAnswers
        )
        return getCourseService().updateOfflineAnswers(examId, body)
    }

    fun getBookmarks(queryParams: HashMap<String, Any>): RetrofitCall<ApiResponse<BookmarksListApiResponse>> {
        return getCourseService().getBookmarks(queryParams)
    }

    fun createBookmark(bookmark: HashMap<String, Any>): RetrofitCall<NetworkBookmark> {
        return getCourseService().createBookmark(bookmark)
    }

    fun deleteBookmark(bookmarkId: Long): RetrofitCall<Void> {
        return getCourseService().deleteBookmark(bookmarkId)
    }

    fun getHighlights(contentId: Long): RetrofitCall<ApiResponse<List<NetworkHighlight>>> {
        return getCourseService().getHighlights(contentId)
    }

    fun createHighlight(
        contentId: Long,
        highlight: HashMap<String, Any>
    ): RetrofitCall<NetworkHighlight> {
        return getCourseService().createHighlight(contentId, highlight)
    }

    fun deleteHighlight(contentId: Long, highlightId: Long): RetrofitCall<Void> {
        return getCourseService().deleteHighlight(contentId, highlightId)
    }

    fun getArtifacts(contentId: Long): RetrofitCall<NetworkContentArtifactsResponse> {
        return getCourseService().getArtifacts(contentId)
    }
}