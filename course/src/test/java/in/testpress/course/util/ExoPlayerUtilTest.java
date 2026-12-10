package in.testpress.course.util;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.MockitoJUnitRunner;

import com.google.android.exoplayer2.upstream.HttpDataSource;

import java.io.IOException;
import java.net.UnknownHostException;
import java.util.Map;

import in.testpress.course.helpers.DrmLicenseRequestException;
import in.testpress.models.greendao.Content;
import in.testpress.models.greendao.Video;
import in.testpress.models.greendao.VideoAttempt;

import static in.testpress.course.api.TestpressCourseApiClient.LAST_POSITION;
import static in.testpress.course.api.TestpressCourseApiClient.TIME_RANGES;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.notNullValue;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.mockito.Matchers.anyInt;
import static org.mockito.Matchers.anyLong;
import static org.mockito.Matchers.eq;
import static org.mockito.Mockito.when;

@RunWith(MockitoJUnitRunner.class)
public class ExoPlayerUtilTest {

    private static final float TEST_START_POSITION = 111.111f;
    private static final float TEST_CURRENT_POSITION = 222.222f;

    @Mock
    private ExoPlayerUtil exoPlayerUtilMocked;

    @Mock
    private Content content;

    @Test
    public void testExoPlayerUtil_getVideoAttemptParameters_returnCorrectValue() {

        when(exoPlayerUtilMocked.getCurrentPosition()).thenReturn(TEST_CURRENT_POSITION);

        Mockito.doCallRealMethod().when(exoPlayerUtilMocked).setStartPosition(TEST_START_POSITION);
        exoPlayerUtilMocked.setStartPosition(TEST_START_POSITION);

        Mockito.doCallRealMethod().when(exoPlayerUtilMocked).getVideoAttemptParameters();
        Map<String, Object> parameters = exoPlayerUtilMocked.getVideoAttemptParameters();
        float lastPosition = (float) parameters.get(LAST_POSITION);

        assertThat("last_position field needs to present on the video attempt parameters",
                lastPosition,
                is(notNullValue()));

        assertThat("last_position value needs to same as current content position of exo player",
                lastPosition,
                is(TEST_CURRENT_POSITION));

        String[][] timeRanges = (String[][]) parameters.get(TIME_RANGES);

        assertThat("time_ranges field needs to present on the video attempt parameters",
                timeRanges,
                is(notNullValue()));

        assertThat("time_ranges start position needs to be start position given to exo player",
                timeRanges[0][0],
                is(String.valueOf(TEST_START_POSITION)));

        assertThat("time_ranges current position needs to be current content position of exo player",
                timeRanges[0][1],
                is(String.valueOf(lastPosition)));
    }

    @Test
    public void testExoPlayerUtil_updateVideoWatchedPercentage_updateCorrectValue() {

        final long testTotalDuration = 222222;
        final String testWatchedDuration = "111.111";

        VideoAttempt videoAttempt = new VideoAttempt();
        Video video = new Video();
        video.setDuration(String.valueOf(testTotalDuration));
        videoAttempt.setVideoContent(video);
        videoAttempt.setWatchedDuration(testWatchedDuration);

        Mockito.doCallRealMethod().when(content).setVideoWatchedPercentage(anyInt());

        Mockito.doCallRealMethod()
                .when(exoPlayerUtilMocked).setVideoAttemptParameters(anyLong(), eq(content));

        exoPlayerUtilMocked.setVideoAttemptParameters(1, content);

        Mockito.doCallRealMethod().when(exoPlayerUtilMocked).updateVideoWatchedPercentage(videoAttempt);
        exoPlayerUtilMocked.updateVideoWatchedPercentage(videoAttempt);

        when(content.getVideoWatchedPercentage()).thenCallRealMethod();

        long watchedDuration = (long) (Float.parseFloat(testWatchedDuration) * 1000);
        int watchedPercentage = (int) (((watchedDuration * 100) / testTotalDuration) / 1000);

        assertThat("videoWatchedPercentage needs to be valid",
                content.getVideoWatchedPercentage(),
                is(watchedPercentage));
    }

    @Test
    public void testGetDrmFailureCategoryRes_returnsLicenseRequestCategory() {
        int category = ExoPlayerUtil.getDrmFailureCategoryRes(
                new DrmLicenseRequestException("License service returned no license URL")
        );

        assertThat(category, is(in.testpress.course.R.string.drm_failure_license_request));
    }

    @Test
    public void testGetDrmFailureCategoryRes_returnsLicenseRequestCategoryForHttpError() {
        int category = ExoPlayerUtil.getDrmFailureCategoryRes(
                Mockito.mock(HttpDataSource.InvalidResponseCodeException.class)
        );

        assertThat(category, is(in.testpress.course.R.string.drm_failure_license_request));
    }

    @Test
    public void testGetDrmFailureCategoryRes_returnsNetworkCategory() {
        int category = ExoPlayerUtil.getDrmFailureCategoryRes(
                new IOException("DRM request failed", new UnknownHostException("private host"))
        );

        assertThat(category, is(in.testpress.course.R.string.drm_failure_network));
    }

    @Test
    public void testGetDrmFailureCategoryRes_returnsDrmCategoryForUnclassifiedFailure() {
        int category = ExoPlayerUtil.getDrmFailureCategoryRes(
                new IllegalStateException("MediaDrm failure")
        );

        assertThat(category, is(in.testpress.course.R.string.drm_failure_device));
    }

}
