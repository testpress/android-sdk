package in.testpress.course.util;

import android.media.MediaCodec;

import com.google.android.exoplayer2.PlaybackException;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.MockitoJUnitRunner;

import java.util.Map;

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
    public void testIsDrmL3FallbackError_returnsTrueForDrmSystemAndHalErrors() {
        int[] fallbackErrorCodes = new int[] {
                PlaybackException.ERROR_CODE_DRM_SYSTEM_ERROR,
                PlaybackException.ERROR_CODE_DRM_DISALLOWED_OPERATION,
                PlaybackException.ERROR_CODE_DRM_PROVISIONING_FAILED,
                PlaybackException.ERROR_CODE_DRM_DEVICE_REVOKED,
                PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
                PlaybackException.ERROR_CODE_DECODING_FAILED
        };

        for (int errorCode : fallbackErrorCodes) {
            PlaybackException exception = new PlaybackException("DRM/Decoder failure", null, errorCode);
            assertThat("Expected L3 fallback for errorCode=" + errorCode,
                    ExoPlayerUtil.isDrmL3FallbackError(exception),
                    is(true));
        }
    }

    @Test
    public void testIsDrmL3FallbackError_returnsTrueForCryptoExceptionCause() {
        MediaCodec.CryptoException cryptoException = Mockito.mock(MediaCodec.CryptoException.class);
        PlaybackException exception = new PlaybackException(
                "Crypto failure",
                new RuntimeException("Wrapped", cryptoException),
                PlaybackException.ERROR_CODE_UNSPECIFIED
        );

        assertThat("Expected L3 fallback when MediaCodec.CryptoException is in cause chain",
                ExoPlayerUtil.isDrmL3FallbackError(exception),
                is(true));
    }

    @Test
    public void testIsDrmL3FallbackError_returnsFalseForLicenseAcquisitionAndNonDrmErrors() {
        PlaybackException licenseError = new PlaybackException(
                "License failed",
                null,
                PlaybackException.ERROR_CODE_DRM_LICENSE_ACQUISITION_FAILED
        );
        PlaybackException networkError = new PlaybackException(
                "No network",
                null,
                PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED
        );

        assertThat("6004 license acquisition failure should not trigger L3 fallback",
                ExoPlayerUtil.isDrmL3FallbackError(licenseError),
                is(false));
        assertThat("Network failure should not trigger L3 fallback",
                ExoPlayerUtil.isDrmL3FallbackError(networkError),
                is(false));
        assertThat("Null exception should not trigger L3 fallback",
                ExoPlayerUtil.isDrmL3FallbackError(null),
                is(false));
    }

    @Test
    public void testCanFallbackToL3_skipsDownloadedAndAlreadyAttempted() {
        int[] fallbackCodes = new int[] {
                PlaybackException.ERROR_CODE_DRM_SYSTEM_ERROR,
                PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
                PlaybackException.ERROR_CODE_DECODING_FAILED
        };

        for (int errorCode : fallbackCodes) {
            PlaybackException exception = new PlaybackException("Failure", null, errorCode);
            assertThat("Downloaded content must not trigger L3 fallback for errorCode=" + errorCode,
                    ExoPlayerUtil.canFallbackToL3(exception, false, true),
                    is(false));
            assertThat("Already attempted L3 fallback must not retry again for errorCode=" + errorCode,
                    ExoPlayerUtil.canFallbackToL3(exception, true, false),
                    is(false));
            assertThat("Streaming content should trigger L3 fallback for errorCode=" + errorCode,
                    ExoPlayerUtil.canFallbackToL3(exception, false, false),
                    is(true));
        }
    }

    @Test
    public void testGetDrmErrorStringRes_splitsLicenseAcquisitionFromDrmSystemErrors() {
        assertThat("6004 should map to license_request_failed",
                ExoPlayerUtil.getDrmErrorStringRes(PlaybackException.ERROR_CODE_DRM_LICENSE_ACQUISITION_FAILED),
                is(in.testpress.course.R.string.license_request_failed));
        assertThat("6006 should map to exoplayer_drm_error",
                ExoPlayerUtil.getDrmErrorStringRes(PlaybackException.ERROR_CODE_DRM_SYSTEM_ERROR),
                is(in.testpress.course.R.string.exoplayer_drm_error));
        assertThat("6005 should map to exoplayer_drm_error",
                ExoPlayerUtil.getDrmErrorStringRes(PlaybackException.ERROR_CODE_DRM_DISALLOWED_OPERATION),
                is(in.testpress.course.R.string.exoplayer_drm_error));
    }

}
