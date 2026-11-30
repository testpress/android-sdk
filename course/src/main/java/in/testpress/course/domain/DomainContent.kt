package `in`.testpress.course.domain

import `in`.testpress.core.TestpressSDKDatabase
import `in`.testpress.database.ContentEntity
import `in`.testpress.database.entities.ContentEntityLite
import `in`.testpress.models.greendao.Attachment
import `in`.testpress.models.greendao.Content
import `in`.testpress.models.greendao.ContentDao
import `in`.testpress.models.greendao.CourseAttempt
import `in`.testpress.models.greendao.CourseAttemptDao
import `in`.testpress.util.FormatDate
import android.content.Context
import android.text.format.DateUtils
import com.google.android.exoplayer2.C
import com.google.android.exoplayer2.util.Util
import `in`.testpress.database.entities.CourseContentType
import `in`.testpress.exam.domain.DomainExamContent
import `in`.testpress.exam.domain.asDomainContent
import java.util.concurrent.TimeUnit

data class DomainContent(
    val id: Long,
    val title: String? = null,
    val description: String? = null,
    val image: String? = null,
    val order: Int? = null,
    val url: String? = "",
    val chapterId: Long? = null,
    val chapterSlug: String? = null,
    val chapterUrl: String? = null,
    val courseId: Long? = null,
    val freePreview: Boolean? = null,
    val modified: String? = null,
    val contentType: String? = null,
    val examUrl: String? = null,
    val videoUrl: String? = null,
    val attachmentUrl: String? = null,
    val htmlUrl: String? = null,
    val isLocked: Boolean?,
    val isScheduled: Boolean?,
    val attemptsCount: Int? = 0,
    var bookmarkId: Long? = null,
    val videoWatchedPercentage: Int? = null,
    val active: Boolean?,
    val examId: Long? = null,
    val attachmentId: Long? = null,
    val videoId: Long? = null,
    val videoConferenceID: Long? = null,
    val liveStreamId: Long? = null,
    val htmlId: Long? = null,
    val start: String? = null,
    val end: String? = null,
    val htmlContentTitle: String? = null,
    val htmlContentUrl: String? = null,
    val attemptsUrl: String? = null,
    val hasStarted: Boolean?,
    var coverImage: String? = null,
    val attachment: DomainAttachmentContent? = null,
    val htmlContent: DomainHtmlContent? = null,
    var exam: DomainExamContent? = null,
    val video: DomainVideoContent? = null,
    val videoConference: DomainVideoConferenceContent? = null,
    val liveStream: DomainLiveStream? = null,
    val isCourseAvailable: Boolean?,
    val coverImageSmall: String? = null,
    val coverImageMedium: String? = null,
    var nextContentId: Long? = null,
    val hasEnded: Boolean?,
    val examStartUrl: String? = null,
    val isAIEnabled: Boolean? = null,
    val learnlensAssetId: String? = null,
    val canEnableLearnLensAI: Boolean? = null,
    val aiNotesUrl: String? = null,
    val learnlensAssetStatus: String? = null,
    val enableTranscript: Boolean? = null,
    val videoSubtitle: DomainVideoSubtitle? = null,
    val treePath: String? = null,
    val icon: String? = null,
    val type: Int = CourseContentType.RUNNING_CONTENT.ordinal,
    val hasArtifacts: Boolean? = null,
    val artifactsUrl: String? = null,
    val position: Int? = null,
) {
    companion object {
        val comparator: Comparator<DomainContent> =
            compareBy({ it.position == null }, { it.position }, { it.order }, { it.id })

        internal fun formatRemainingUnderOneDay(diffMillis: Long): String? {
            if (diffMillis <= 0L || diffMillis >= TimeUnit.DAYS.toMillis(1)) return null
            val totalMinutes = minOf(
                Math.round(diffMillis / TimeUnit.MINUTES.toMillis(1).toDouble()),
                TimeUnit.DAYS.toMinutes(1) - 1L
            )
            if (totalMinutes <= 0L) {
                return "in less than a minute"
            }
            val hours = totalMinutes / 60L
            val minutes = totalMinutes % 60L
            return when {
                hours == 0L -> "in ${minutes}m"
                minutes == 0L -> "in ${hours}h"
                else -> "in ${hours}h ${minutes}m"
            }
        }
    }
    val contentTypeEnum: ContentType
        get() = contentType?.asEnumOrDefault(ContentType.Unknown)!!

    val isCourseNotPurchased = isCourseAvailable == false

    fun getFormattedStart(): String? {
        start?.let {
            val parsedDate = FormatDate.getDate(
                start,
                "yyyy-MM-dd'T'HH:mm:ss", "UTC"
            ) ?: return null
            val dateInMillis: Long = parsedDate.time
            val diffMillis: Long = dateInMillis - System.currentTimeMillis()
            return formatRemainingUnderOneDay(diffMillis)
                ?: DateUtils.getRelativeTimeSpanString(dateInMillis).toString()
        }
        return null
    }

    fun getFormattedEnd(): String? {
        end?.let {
            val date = FormatDate.getDate(
                end,
                "yyyy-MM-dd'T'HH:mm:ss", "UTC"
            )
            date?.let {
                return DateUtils.getRelativeTimeSpanString(it.time).toString()
            }
        }
        return null
    }

    fun getAttemptsCount(): Int {
        return exam?.attemptsCount ?: attemptsCount ?: 0
    }

    fun hasAttempted(): Boolean {
        return getAttemptsCount() > 0
    }

    fun hasNotAttempted() = !hasAttempted()

    private fun canRetakeExam(): Boolean {
        if (exam?.allowRetake == true) {
            return (getAttemptsCount() <= (exam?.maxRetakes ?: 0)) || (exam?.maxRetakes == -1)
        }

        return false
    }

    fun canAttemptExam(): Boolean {
        if (exam == null) {
            return false
        }

        if (exam!!.isEnded() || exam!!.isWebOnly()) {
            return false
        }

        return canRetakeExam() || hasNotAttempted()
    }

    fun canShowRecordedVideo(): Boolean {
        return video != null &&
                (videoConference?.showRecordedVideo == true || liveStream?.showRecordedVideo == true)
    }
}

data class DomainVideoSubtitle(
    val url: String? = null,
    val language: String? = null,
    val jobStatus: String? = null,
)

enum class VideoSubtitleJobStatus {
    PENDING,
    RUNNING,
    COMPLETED,
    FAILED,
    UNKNOWN
}

fun DomainVideoSubtitle.jobStatusEnum(): VideoSubtitleJobStatus {
    return when (jobStatus?.trim()?.uppercase()) {
        "PENDING" -> VideoSubtitleJobStatus.PENDING
        "RUNNING" -> VideoSubtitleJobStatus.RUNNING
        "COMPLETED" -> VideoSubtitleJobStatus.COMPLETED
        "FAILED" -> VideoSubtitleJobStatus.FAILED
        else -> VideoSubtitleJobStatus.UNKNOWN
    }
}

private fun toDomainVideoSubtitle(
    url: String?,
    language: String?,
    jobStatus: String?,
): DomainVideoSubtitle? {
    return DomainVideoSubtitle(
        url = url,
        language = language,
        jobStatus = jobStatus
    ).takeIf { it.url != null || it.language != null || it.jobStatus != null }
}

private fun ContentEntity.toDomainVideoSubtitle(): DomainVideoSubtitle? {
    return toDomainVideoSubtitle(
        url = videoSubtitleUrl,
        language = videoSubtitleLanguage,
        jobStatus = videoSubtitleJobStatus,
    )
}

private fun Content.toDomainVideoSubtitle(): DomainVideoSubtitle? {
    return toDomainVideoSubtitle(
        url = videoSubtitleUrl,
        language = videoSubtitleLanguage,
        jobStatus = videoSubtitleJobStatus,
    )
}

fun createDomainContent(contentEntity: ContentEntity): DomainContent {
    return DomainContent(
        id = contentEntity.id,
        title = contentEntity.title,
        description = contentEntity.description,
        image = contentEntity.image,
        order = contentEntity.order,
        url = contentEntity.url,
        chapterId = contentEntity.chapterId,
        chapterSlug = contentEntity.chapterSlug,
        chapterUrl = contentEntity.chapterUrl,
        courseId = contentEntity.courseId,
        freePreview = contentEntity.freePreview,
        modified = contentEntity.modified,
        contentType = contentEntity.contentType,
        examUrl = contentEntity.examUrl,
        videoUrl = contentEntity.videoUrl,
        attachmentUrl = contentEntity.attachmentUrl,
        htmlUrl = contentEntity.htmlUrl,
        isLocked = contentEntity.isLocked,
        isScheduled = contentEntity.isScheduled,
        attemptsCount = contentEntity.attemptsCount,
        bookmarkId = contentEntity.bookmarkId,
        videoWatchedPercentage = contentEntity.videoWatchedPercentage,
        active = contentEntity.active,
        examId = contentEntity.examId,
        attachmentId = contentEntity.attachmentId,
        videoId = contentEntity.videoId,
        htmlId = contentEntity.htmlId,
        start = contentEntity.start,
        end = contentEntity.end,
        hasStarted = contentEntity.hasStarted,
        isCourseAvailable = contentEntity.isCourseAvailable,
        coverImage = contentEntity.coverImage,
        coverImageSmall = contentEntity.coverImageSmall,
        coverImageMedium = contentEntity.coverImageMedium,
        nextContentId = contentEntity.nextContentId,
        hasEnded = contentEntity.hasEnded,
        examStartUrl = contentEntity.examStartUrl,
        isAIEnabled = contentEntity.isAIEnabled,
        learnlensAssetId = contentEntity.learnlensAssetId,
        canEnableLearnLensAI = contentEntity.canEnableLearnLensAI,
        aiNotesUrl = contentEntity.aiNotesUrl,
        learnlensAssetStatus = contentEntity.learnlensAssetStatus,
        enableTranscript = contentEntity.enableTranscript,
        videoSubtitle = contentEntity.toDomainVideoSubtitle(),
        hasArtifacts = contentEntity.hasArtifacts,
        artifactsUrl = contentEntity.artifactsUrl
    )
}

fun createDomainContent(content: Content): DomainContent {
    val attachment: Attachment? = content.rawAttachment
    return DomainContent(
        id = content.id,
        title = content.title,
        description = content.description,
        image = content.image,
        order = content.order,
        url = content.url,
        chapterId = content.chapterId,
        chapterSlug = content.chapterSlug,
        chapterUrl = content.chapterUrl,
        courseId = content.courseId,
        freePreview = content.freePreview,
        modified = content.modified,
        contentType = content.contentType,
        examUrl = null,
        videoUrl = null,
        attachmentUrl = null,
        htmlUrl = null,
        isLocked = content.isLocked,
        isScheduled = content.isScheduled,
        attemptsCount = content.attemptsCount,
        bookmarkId = content.bookmarkId,
        videoWatchedPercentage = content.videoWatchedPercentage,
        active = content.active,
        examId = content.examId,
        attachmentId = content.attachmentId,
        videoId = content.videoId,
        htmlId = content.htmlId,
        start = content.start,
        end = content.end,
        hasStarted = content.hasStarted,
        attachment = attachment?.asDomainContent(),
        htmlContent = content.rawHtmlContent?.asDomainContent(),
        exam = content.rawExam?.asDomainContent(),
        video = content.rawVideo?.asDomainContent(),
        attemptsUrl = content.attemptsUrl,
        videoConferenceID = content.videoConferenceId,
        videoConference = content.rawVideoConference?.asDomainContent(),
        liveStreamId = content.liveStreamId,
        liveStream = content.liveStream?.asDomainContent(),
        isCourseAvailable = content.isCourseAvailable,
        coverImageMedium = content.coverImageMedium,
        coverImage = content.coverImage,
        coverImageSmall = content.coverImageSmall,
        nextContentId = content.nextContentId,
        hasEnded = content.hasEnded,
        examStartUrl = content.examStartUrl,
        isAIEnabled = content.isAIEnabled,
        learnlensAssetId = content.learnlensAssetId,
        canEnableLearnLensAI = content.canEnableLearnLensAI,
        aiNotesUrl = content.aiNotesUrl,
        learnlensAssetStatus = content.learnlensAssetStatus,
        enableTranscript = content.enableTranscript,
        videoSubtitle = content.toDomainVideoSubtitle(),
        hasArtifacts = content.hasArtifacts,
        artifactsUrl = content.artifactsUrl,
        position = content.position
    )
}

fun ContentEntityLite.asDomainContent(): DomainContent {
    return DomainContent(
        id = this.id,
        order = this.order,
        chapterId = this.chapterId,
        freePreview = this.freePreview,
        title = this.title,
        courseId = this.courseId,
        examId = this.examId,
        videoId = this.videoId,
        attachmentId = this.attachmentId,
        contentType = this.contentType,
        start = this.start,
        end = this.end,
        treePath = this.treePath,
        icon = this.icon,
        isLocked = null,
        isScheduled = null,
        active = null,
        hasEnded = null,
        isCourseAvailable = null,
        hasStarted = null,
        type = this.type
    )
}

fun ContentEntity.asDomainContent(): DomainContent {
    return createDomainContent(this)
}

fun List<ContentEntity>.asDomainContent(): List<DomainContent> {
    return this.map {
        createDomainContent(it)
    }
}

fun Content.asDomainContent(): DomainContent {
    return createDomainContent(this)
}

fun List<Content>.asDomainContents(): List<DomainContent> {
    return this.map {
        createDomainContent(it)
    }
}

fun DomainContent.getGreenDaoContent(context: Context): Content? {
    val contentDao = TestpressSDKDatabase.getContentDao(context)
    val contents =  contentDao.queryBuilder().where(ContentDao.Properties.Id.eq(this.id)).list()
    if (contents.isNotEmpty()) {
        return contents[0]
    }

    return null
}

fun DomainContent.getGreenDaoContentAttempts(context: Context): List<CourseAttempt> {
    val courseAttemptDao = TestpressSDKDatabase.getCourseAttemptDao(context)
    return courseAttemptDao.queryBuilder()
        .where(CourseAttemptDao.Properties.ChapterContentId.eq(this.id), CourseAttemptDao.Properties.ObjectUrl.isNotNull).list()
}

enum class ContentType {
    Exam, Quiz, Video, Attachment, Notes, LiveStream, Assignment, Unknown
}

inline fun <reified T : Enum<T>> String.asEnumOrDefault(defaultValue: T? = null): T? =
        enumValues<T>().firstOrNull { it.name.equals(this, ignoreCase = true) } ?: defaultValue