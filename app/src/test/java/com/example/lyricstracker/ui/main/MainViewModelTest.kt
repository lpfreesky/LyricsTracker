package com.example.lyricstracker.ui.main

import com.example.lyricstracker.lyrics.LyricLine
import com.example.lyricstracker.lyrics.LyricsRepository
import com.example.lyricstracker.lyrics.LyricsTrack
import com.example.lyricstracker.playback.NotificationAccessChecker
import com.example.lyricstracker.playback.PlaybackMonitor
import com.example.lyricstracker.playback.PlaybackSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.net.SocketException

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `shows permission required when notification access is missing`() = runTest {
        val viewModel = MainViewModel(
            notificationAccessChecker = FakeNotificationAccessChecker(false),
            playbackMonitor = FakePlaybackMonitor(flowOf(null)),
            lyricsRepository = FakeLyricsRepository(Result.success(null)),
            mainDispatcher = dispatcher,
            ioDispatcher = dispatcher
        )

        viewModel.refresh()

        assertTrue(viewModel.uiState.value is MainUiState.PermissionRequired)
    }

    @Test
    fun `shows no playback when access exists but no active session is available`() = runTest {
        val viewModel = MainViewModel(
            notificationAccessChecker = FakeNotificationAccessChecker(true),
            playbackMonitor = FakePlaybackMonitor(flowOf(null)),
            lyricsRepository = FakeLyricsRepository(Result.success(null)),
            mainDispatcher = dispatcher,
            ioDispatcher = dispatcher
        )

        viewModel.refresh()

        assertTrue(viewModel.uiState.value is MainUiState.NoActivePlayback)
    }

    @Test
    fun `shows synced lyrics when playback and synced track are both available`() = runTest {
        val playback = PlaybackSnapshot(
            playerPackage = "player.package",
            title = "Song",
            artist = "Artist",
            isPlaying = true,
            positionMs = 1_500,
            durationMs = 10_000
        )
        val track = LyricsTrack(
            source = "test",
            title = "Song",
            artist = "Artist",
            lines = listOf(
                LyricLine(timestampMs = 1_000, text = "Line one"),
                LyricLine(timestampMs = 2_000, text = "Line two")
            )
        )
        val viewModel = MainViewModel(
            notificationAccessChecker = FakeNotificationAccessChecker(true),
            playbackMonitor = FakePlaybackMonitor(flowOf(playback)),
            lyricsRepository = FakeLyricsRepository(Result.success(track)),
            mainDispatcher = dispatcher,
            ioDispatcher = dispatcher
        )

        viewModel.refresh()

        val state = viewModel.uiState.value
        check(state is MainUiState.ShowingLyrics)
        assertTrue(state.currentLineIndex == 0)
    }

    @Test
    fun `shows unsynced state when repository returns no synced lyrics`() = runTest {
        val playback = PlaybackSnapshot(
            playerPackage = "player.package",
            title = "Song",
            artist = "Artist",
            isPlaying = true,
            positionMs = 1_500,
            durationMs = 10_000
        )
        val viewModel = MainViewModel(
            notificationAccessChecker = FakeNotificationAccessChecker(true),
            playbackMonitor = FakePlaybackMonitor(flowOf(playback)),
            lyricsRepository = FakeLyricsRepository(Result.success(null)),
            mainDispatcher = dispatcher,
            ioDispatcher = dispatcher
        )

        viewModel.refresh()

        assertTrue(viewModel.uiState.value is MainUiState.UnsyncedLyrics)
    }

    @Test
    fun `shows error state when repository request fails`() = runTest {
        val playback = PlaybackSnapshot(
            playerPackage = "player.package",
            title = "Song",
            artist = "Artist",
            isPlaying = true,
            positionMs = 1_500,
            durationMs = 10_000
        )
        val viewModel = MainViewModel(
            notificationAccessChecker = FakeNotificationAccessChecker(true),
            playbackMonitor = FakePlaybackMonitor(flowOf(playback)),
            lyricsRepository = FakeLyricsRepository(Result.failure(IllegalStateException("boom"))),
            mainDispatcher = dispatcher,
            ioDispatcher = dispatcher
        )

        viewModel.refresh()

        assertTrue(viewModel.uiState.value is MainUiState.Error)
    }

    @Test
    fun `shows friendly network permission message when lyrics request lacks internet access`() = runTest {
        val playback = PlaybackSnapshot(
            playerPackage = "player.package",
            title = "Song",
            artist = "Artist",
            isPlaying = true,
            positionMs = 1_500,
            durationMs = 10_000
        )
        val viewModel = MainViewModel(
            notificationAccessChecker = FakeNotificationAccessChecker(true),
            playbackMonitor = FakePlaybackMonitor(flowOf(playback)),
            lyricsRepository = FakeLyricsRepository(
                Result.failure(SocketException("Permission denied (missing INTERNET permission?)"))
            ),
            mainDispatcher = dispatcher,
            ioDispatcher = dispatcher
        )

        viewModel.refresh()

        val state = viewModel.uiState.value
        check(state is MainUiState.Error)
        assertTrue(
            state.message.contains(
                "missing internet permission. reinstall with the latest build",
                ignoreCase = true
            )
        )
    }
}

private class FakeNotificationAccessChecker(
    private val hasAccess: Boolean
) : NotificationAccessChecker {
    override fun hasAccess(): Boolean = hasAccess
}

private class FakePlaybackMonitor(
    private val snapshots: Flow<PlaybackSnapshot?>
) : PlaybackMonitor {
    override fun observeActivePlayback(): Flow<PlaybackSnapshot?> = snapshots
}

private class FakeLyricsRepository(
    private val result: Result<LyricsTrack?>
) : LyricsRepository {
    override suspend fun getLyrics(title: String, artist: String): Result<LyricsTrack?> = result
}
