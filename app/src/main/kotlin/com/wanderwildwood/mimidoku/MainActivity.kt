package com.wanderwildwood.mimidoku

import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.wanderwildwood.mimidoku.lockscreen.LockScreenControls
import com.wanderwildwood.mimidoku.lockscreen.LockScreenService
import com.wanderwildwood.mimidoku.lockscreen.SystemLockPlayer
import android.content.ComponentName
import android.content.res.Resources
import android.content.Intent
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import android.os.Bundle
import android.text.format.DateFormat
import android.text.format.DateUtils
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalCursorBlinkEnabled
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.MoreExecutors
import com.wanderwildwood.mimidoku.BuildConfig
import com.wanderwildwood.mimidoku.librivox.LibriVox
import com.wanderwildwood.mimidoku.ui.LibriVoxRow
import com.wanderwildwood.mimidoku.ui.LibriVoxScreen
import com.wanderwildwood.mimidoku.ui.LibriVoxSearch
import com.wanderwildwood.mimidoku.data.BookEntity
import com.wanderwildwood.mimidoku.data.ChapterEntity
import com.wanderwildwood.mimidoku.data.MarkEntity
import com.wanderwildwood.mimidoku.data.DurationReader
import com.wanderwildwood.mimidoku.data.LibraryRepository
import com.wanderwildwood.mimidoku.data.SOURCE_LOCAL
import com.wanderwildwood.mimidoku.library.Folders
import com.wanderwildwood.mimidoku.data.SOURCE_OPENED
import com.wanderwildwood.mimidoku.glance.GlanceProvider
import com.wanderwildwood.mimidoku.library.OpenedBook
import com.wanderwildwood.mimidoku.library.NotesMarkdown
import com.wanderwildwood.mimidoku.library.Progress
import com.wanderwildwood.mimidoku.ui.DarkMode
import com.wanderwildwood.mimidoku.library.Sameness
import com.wanderwildwood.mimidoku.library.LEADING_NUMBER
import com.wanderwildwood.mimidoku.library.shownAuthor
import com.wanderwildwood.mimidoku.library.shownTitle
import com.wanderwildwood.mimidoku.data.Preferences
import com.wanderwildwood.mimidoku.data.Shake
import com.wanderwildwood.mimidoku.data.Shelving
import kotlin.math.abs
import com.wanderwildwood.mimidoku.library.Reading
import com.wanderwildwood.mimidoku.library.TreeShape
import com.wanderwildwood.mimidoku.playback.CoverArt
import com.wanderwildwood.mimidoku.playback.PlaybackService
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.wanderwildwood.mimidoku.ui.DownloadBar
import com.wanderwildwood.mimidoku.ui.BookRow
import com.wanderwildwood.mimidoku.ui.BooksScreen
import com.wanderwildwood.mimidoku.ui.LibraryRow
import com.wanderwildwood.mimidoku.ui.LibraryScreen
import com.wanderwildwood.mimidoku.ui.RestrictedSettings
import com.wanderwildwood.mimidoku.ui.MimidokuTheme
import com.wanderwildwood.mimidoku.ui.NowPlaying
import com.wanderwildwood.mimidoku.ui.Playback
import com.wanderwildwood.mimidoku.ui.PlaybackTools
import com.wanderwildwood.mimidoku.ui.PlayerScreen
import com.wanderwildwood.mimidoku.ui.AboutDialog
import com.wanderwildwood.mimidoku.ui.ChoiceDialog
import com.wanderwildwood.mimidoku.ui.ConfirmDialog
import com.wanderwildwood.mimidoku.ui.NoteDialog
import com.wanderwildwood.mimidoku.ui.NoticeDialog
import com.wanderwildwood.mimidoku.ui.Icons
import com.wanderwildwood.mimidoku.ui.BookmarkRow
import com.wanderwildwood.mimidoku.ui.ChapterRow
import com.wanderwildwood.mimidoku.ui.Chapters
import com.wanderwildwood.mimidoku.ui.FolderRow
import com.wanderwildwood.mimidoku.ui.FoldersScreen
import com.wanderwildwood.mimidoku.ui.BookmarksScreen
import com.wanderwildwood.mimidoku.ui.SearchScreen
import com.wanderwildwood.mimidoku.ui.SettingRow
import com.wanderwildwood.mimidoku.data.NotesFiles
import com.wanderwildwood.mimidoku.data.PlacesFiles
import com.wanderwildwood.mimidoku.library.PlacesBackup
import com.wanderwildwood.mimidoku.ui.SettingsScreen
import com.wanderwildwood.mimidoku.ui.ServerScreen
import com.wanderwildwood.mimidoku.ui.ServerEntry
import com.wanderwildwood.mimidoku.ui.KeptBook
import com.wanderwildwood.mimidoku.server.AbsClient
import com.wanderwildwood.mimidoku.server.AbsDownloader
import com.wanderwildwood.mimidoku.server.KeepService
import com.wanderwildwood.mimidoku.server.NotificationAsk
import com.wanderwildwood.mimidoku.server.AbsResult
import com.wanderwildwood.mimidoku.server.AbsServer
import com.wanderwildwood.mimidoku.server.AbsSync
import com.wanderwildwood.mimidoku.server.HomeAccount
import com.wanderwildwood.mimidoku.server.HomeLink
import com.wanderwildwood.mimidoku.server.NextcloudAccount
import com.wanderwildwood.mimidoku.server.NextcloudClient
import com.wanderwildwood.mimidoku.server.NextcloudSync
import com.wanderwildwood.mimidoku.server.isServerSource
import com.wanderwildwood.mimidoku.ui.FromHome
import com.wanderwildwood.mimidoku.ui.NextcloudScreen
import com.wanderwildwood.mimidoku.server.ServerAddress
import com.wanderwildwood.mimidoku.shelf.ShelfLookup
import com.wanderwildwood.mimidoku.ui.StepperDialog
import com.wanderwildwood.mimidoku.ui.Transport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.Date
import com.wanderwildwood.mimidoku.ui.rememberArmedFlag

class MainActivity : ComponentActivity() {

    /** An audiobook file another app has asked this one to open, until it has been. */
    private val opened = mutableStateOf<Uri?>(null)

    /** A book of the library Shelf has asked this one to open, by its key, until it has been. */
    private val openedBook = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The volume buttons set the sound this app plays, also while nothing is playing.
        volumeControlStream = android.media.AudioManager.STREAM_MUSIC
        // Android 15 on draws every app targeting it edge to edge, and on a white bar left the
        // status icons white too, an empty gap: dark icons on the white bar there. Android 12
        // is left exactly as it was.
        if (android.os.Build.VERSION.SDK_INT >= 35) {
            enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
                navigationBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            )
        }
        // Only a fresh start: a screen rebuilt after Android reclaimed it is handed the same
        // intent again, and the book was opened the first time.
        if (savedInstanceState == null) takeOpenedFile(intent)
        LockScreenService.matchPhone(this)
        setContent {
            // A steady cursor: a blinking one is a repaint twice a second on an e-ink panel
            // for as long as a field has focus.
            CompositionLocalProvider(LocalCursorBlinkEnabled provides false) {
                MimidokuTheme {
                    Mimidoku(
                        openedFile = opened.value,
                        onOpenedFileTaken = { opened.value = null },
                        openedBook = openedBook.value,
                        onOpenedBookTaken = { openedBook.value = null },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        takeOpenedFile(intent)
    }

    private fun takeOpenedFile(intent: Intent?) {
        if (intent?.action == ShelfLookup.ACTION_OPEN_BOOK) {
            intent.getStringExtra(ShelfLookup.EXTRA_BOOK)?.let { openedBook.value = it }
            return
        }
        if (intent?.action != Intent.ACTION_VIEW) return
        intent.data?.takeIf { OpenedBook.mayOpen(this, it) }?.let { opened.value = it }
    }
}

/** Where the reader is. Shallow on purpose: everything here is one step from the library. */
private sealed interface Screen {
    data object Library : Screen
    /**
     * One shelf, or - where [name] is null - the books whose files never said.
     *
     * Shelved the reader's way unless [by] says otherwise: the player's author link opens an
     * author's shelf whatever the library is sorted by, and back from there is the player.
     */
    data class Shelf(val name: String?, val by: Shelving? = null, val back: Screen = Library) : Screen
    /** The books lately read, newest first, from every shelf. */
    data object Recent : Screen
    data object Player : Screen
    data object Settings : Screen
    data object Search : Screen
    data object Bookmarks : Screen
    data object Folders : Screen
    /** The two server forms, and where their Back goes: the empty library opens them too. */
    data class Server(val back: Screen = Settings) : Screen
    data class Nextcloud(val back: Screen = Settings) : Screen
    data object LibriVox : Screen
}

/** A preference the reader has opened, and is about to change or leave alone. */
private sealed interface Editing {
    data object Shelving : Editing
    data object Skip : Editing
    data object AutoRewind : Editing
    data object Sleep : Editing
    data object AutoSleepStart : Editing
    data object AutoSleepEnd : Editing
    data object Shake : Editing
    data object Speed : Editing
}

@Composable
private fun Mimidoku(
    openedFile: Uri? = null,
    onOpenedFileTaken: () -> Unit = {},
    openedBook: String? = null,
    onOpenedBookTaken: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val library = remember { LibraryRepository(context) }
    val preferences = remember { Preferences.of(context) }

    // An hour is written the way the phone writes hours, so that a reader who has set a 24-hour
    // clock is not handed "10:00 PM" by this one app.
    val timeFormat = remember(context) { DateFormat.getTimeFormat(context) }
    val clock = { minutesOfDay: Int -> timeFormat.format(dayAt(minutesOfDay)) }

    // Everything the screens are built from, worked out away from the thread that draws them --
    // see [Shelves]. The database says again every few seconds while a book plays, and sorting
    // a library of thousands into shelves each time it did was done in the middle of drawing:
    // every screen took seconds to open while anything was playing.
    val shelves by remember(library) {
        library.books.distinctUntilChanged().map { Shelves.of(it) }.flowOn(Dispatchers.Default)
    }.collectAsState(initial = Shelves.EMPTY)
    val books = shelves.books
    val byUri = shelves.byUri
    val shelvedCopies = shelves.shelvedCopies
    // While Home is signed out of Nextcloud, so is this app: a book that is only on the server
    // cannot be fetched, so the shelves show only what is on the phone until Home is back.
    val nextcloudSignedOut = preferences.usesHomeAccount && !preferences.hasNextcloud
    val shelvedBooks = remember(shelves, nextcloudSignedOut) {
        if (nextcloudSignedOut) {
            shelves.shelvedBooks.filter { it.kept || it.sourceType != NextcloudSync.SOURCE_NC }
        } else {
            shelves.shelvedBooks
        }
    }
    val copiesOf = shelves.copiesOf
    val recentBooks = shelves.recentBooks
    // The book in the player comes straight from the database, so it is named the same way here.
    val authorOf = { book: BookEntity -> (byUri[book.uri] ?: book).shownAuthor() }

    var screen by remember { mutableStateOf<Screen>(Screen.Library) }
    var controller by remember { mutableStateOf<MediaController?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var position by remember { mutableStateOf(0L) }
    // Whether the book playing has been played to its end, so the strip says finished at once.
    var endNoted by remember { mutableStateOf(false) }
    var duration by remember { mutableStateOf(0L) }
    var scanning by remember { mutableStateOf(false) }
    var playing by remember { mutableStateOf<BookEntity?>(null) }
    var chapters by remember { mutableStateOf<List<ChapterEntity>>(emptyList()) }
    var chapterUri by remember { mutableStateOf<String?>(null) }
    var marks by remember { mutableStateOf<List<MarkEntity>>(emptyList()) }
    var editing by remember { mutableStateOf<Editing?>(null) }
    // The place a note is being written at, or null.
    var noting by remember { mutableStateOf<Noting?>(null) }
    var query by remember { mutableStateOf("") }
    // Set when Search is opened from the library, cleared once the field has taken focus.
    var searchFocusPending by remember { mutableStateOf(false) }

    // Where each list was scrolled to, kept here rather than in the screen so that opening a shelf
    // or a book and coming back lands on the rows that were on screen, not at the top. The
    // library, Recent and search each have one list; a shelf's place is kept per shelf, since a
    // reader well down one author should not find the next author's shelf starting there.
    val libraryList = rememberLazyListState()
    val recentList = rememberLazyListState()
    val searchShelfList = rememberLazyListState()
    val searchFoundList = rememberLazyListState()
    val shelfLists = rememberSaveable(saver = shelfListsSaver) { mutableMapOf<String, LazyListState>() }
    var announcement by remember { mutableStateOf<String?>(null) }
    // The sleep timer belongs to the service. These are the screen's copy of what it says.
    var sleepArmed by remember { mutableStateOf(false) }
    var sleepRemainingMs by remember { mutableStateOf(0L) }
    var sleepEventId by remember { mutableStateOf(0) }
    var showAbout by remember { mutableStateOf(false) }
    // The granted folders are held by the system, not by the app. This is the app's view of them,
    // refreshed whenever one is added or given up.
    var grants by remember { mutableStateOf(context.contentResolver.persistedUriPermissions.map { it.uri }) }
    var shapes by remember { mutableStateOf<Map<String, TreeShape>>(emptyMap()) }
    // The server, and whatever it is in the middle of. One job at a time: syncing a catalogue and
    // fetching a book both talk to the same server over the same wifi, and a reader who starts
    // both gets neither any sooner.
    var serverBusy by remember { mutableStateOf(false) }
    // The Connect or Sync now that is running, so Cancel has something to stop.
    var serverJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var serverStatus by remember { mutableStateOf<String?>(null) }
    // What a swipe down on the library set going, said in a line above the shelves: asking while
    // it asks, then how it went for a few seconds.
    var pullSaid by remember { mutableStateOf<String?>(null) }
    // The book a reader has asked about keeping, waiting on the question being answered.
    var keeping by remember { mutableStateOf<BookEntity?>(null) }
    // Asked from the download line or the row of the book being fetched.
    var stoppingDownload by remember { mutableStateOf(false) }
    // How the last download ended, said along the bottom for a few seconds.
    var downloadSaid by remember { mutableStateOf<String?>(null) }
    // Which book is being fetched and how far along, so the row it belongs to can say so. A
    // download is minutes of waiting and the shelf is where the reader will be waiting.
    val keepingState by KeepService.now.collectAsState()
    val keepingNow = keepingState?.let {
        it.bookUri to if (it.total > 0) {
            stringResource(R.string.library_keeping_progress, it.done, it.total)
        } else {
            stringResource(R.string.library_keeping)
        }
    }
    // Said on the shelf while the shelf is on screen, and only then: listening from a screen the
    // reader has left would swallow the news, where not listening lets the service put it in a
    // notification instead.
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            KeepService.said.collect { downloadSaid = it }
        }
    }
    // Home's Nextcloud account: asked on every start and resume and on each change notice from
    // Home, off the main thread, and followed as HomeAccount.follow says (HomeLink). Whether it
    // has an account for this app is what shows the row on the Nextcloud screen.
    var homeAvailable by remember { mutableStateOf(false) }
    val askHome: () -> Unit = {
        scope.launch { homeAvailable = HomeLink.refresh(context) is HomeAccount.Answer.Has }
    }
    DisposableEffect(lifecycleOwner) {
        var stopWatching: (() -> Unit)? = null
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    stopWatching?.invoke()
                    stopWatching = HomeAccount.observe(context) { askHome() }
                }
                Lifecycle.Event.ON_RESUME -> askHome()
                Lifecycle.Event.ON_STOP -> {
                    stopWatching?.invoke()
                    stopWatching = null
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            stopWatching?.invoke()
        }
    }
    // What each kept book takes up. Read off the files rather than trusted from the server,
    // because the question is what this phone is carrying.
    var keptSizes by remember { mutableStateOf<Map<String, Long>>(emptyMap()) }
    // A book the reader has asked to give back, waiting on the question being answered.
    var givingBack by remember { mutableStateOf<KeptBook?>(null) }
    // LibriVox: what Search found for the query, where that search has got to, a book being
    // added from it, and the two questions its own screen asks.
    var libriVoxHits by remember { mutableStateOf<List<LibriVox.Hit>>(emptyList()) }
    var libriVoxStatus by remember { mutableStateOf<String?>(null) }
    var libriVoxAdding by remember { mutableStateOf(false) }
    var takingOff by remember { mutableStateOf<LibriVoxRow?>(null) }
    var removingLv by remember { mutableStateOf<LibriVoxRow?>(null) }
    var libriVoxSizes by remember { mutableStateOf<Map<String, Long>>(emptyMap()) }
    // Something the app has to say: a file that cannot be opened, places saved or not.
    var notice by remember { mutableStateOf<String?>(null) }
    // The folder whose reading is being asked about: set when one is granted, and again whenever
    // a row is pressed to correct it.
    var asking by remember { mutableStateOf<Uri?>(null) }
    // A folder just granted, waiting on the scan that will suggest an answer for it.
    var newlyGranted by remember { mutableStateOf<Uri?>(null) }
    var locked by remember { mutableStateOf(false) }
    var chaptersOpen by remember { mutableStateOf(false) }

    // The controller is the activity's handle on the service's player. It is asynchronous: the
    // service may not be running yet when this screen appears.
    DisposableEffect(Unit) {
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener(
            {
                // A refused or cancelled connection leaves no controller, rather than a crash.
                runCatching { future.get() }.getOrNull()?.let { controller = it }
            },
            MoreExecutors.directExecutor(),
        )
        onDispose {
            // Releases the controller, or cancels one still connecting so it never holds the service.
            MediaController.releaseFuture(future)
            controller = null
        }
    }

    // Position is polled rather than observed: the player reports it continuously while playing,
    // and there is no callback that fires per second.
    LaunchedEffect(controller) {
        var failureSaidAt = 0L
        var countdownWaited = 0
        while (true) {
            controller?.let {
                isPlaying = it.isPlaying

                // A book whose files will not open is said once for each try, in words that stay
                // until they are dismissed: Play going back to Play with nothing on the screen
                // reads as a missed press. The failure's own time tells one try from the next.
                val failedAt = it.playerError?.timestampMs
                if (failedAt != null && failedAt != failureSaidAt) {
                    failureSaidAt = failedAt
                    // A LibriVox book that is not on the phone fails for want of the internet, and
                    // "moved or deleted" would send the reader looking for files that never were.
                    val streaming = playing?.uri
                        ?.takeIf(LibriVox::isLibriVox)
                        ?.let { uri -> library.chaptersOf(uri).any { !it.audioUri.startsWith("file:") } } == true
                    notice = context.getString(
                        if (streaming) {
                            R.string.librivox_cannot_play
                        } else {
                            R.string.player_cannot_open
                        },
                    )
                }
                // Whole seconds, assigned only when they change: every other half-second the
                // screen would be told about a position it draws no differently, and the panel
                // was redrawn twice a second for nothing.
                val placeMoved = (it.currentPosition / 1000 * 1000) != position
                if (placeMoved) position = it.currentPosition / 1000 * 1000

                // A book played to its end shows as finished at once. The service writes it down
                // as finished; this screen only draws it.
                val over = it.playbackState == Player.STATE_ENDED
                if (over && playing != null && !endNoted) {
                    endNoted = true
                } else if (!over) {
                    endNoted = false
                }

                // The timer's own state, kept by the service. A controller holds a copy of the
                // session's extras, so reading them here costs nothing across the binder.
                val extras = it.sessionExtras
                val armedNow = extras.getBoolean(PlaybackService.SLEEP_ARMED)
                val armedChanged = armedNow != sleepArmed
                sleepArmed = armedNow
                // The countdown is drawn in the same frame as the place in the book, not half a
                // second after it: see [Progress.drawCountdown].
                (extras.getLong(PlaybackService.SLEEP_REMAINING) / 1000 * 1000).let { whole ->
                    if (whole == sleepRemainingMs) {
                        countdownWaited = 0
                    } else if (armedChanged || Progress.drawCountdown(placeMoved, it.isPlaying, countdownWaited)) {
                        sleepRemainingMs = whole
                        countdownWaited = 0
                    } else {
                        countdownWaited++
                    }
                }
                val said = extras.getInt(PlaybackService.SLEEP_EVENT_ID)
                if (said != sleepEventId) {
                    sleepEventId = said
                    extras.getString(PlaybackService.SLEEP_EVENT)?.let { word ->
                        announcement = word
                    }
                }

                (it.duration.takeIf { d -> d > 0 } ?: 0L).let { d -> if (d != duration) duration = d }
                it.currentMediaItem?.mediaId?.takeIf { id -> id.isNotEmpty() }.let { id -> if (id != chapterUri) chapterUri = id }

                // The reader's place is written by PlaybackService, not here: this screen can be
                // gone for hours while the book plays on, and a place written only by the screen
                // was lost with it.
            }
            delay(500)
        }
    }

    // Settings the reader chose last time mean nothing until there is a player to apply them to.
    LaunchedEffect(controller) {
        val c = controller ?: return@LaunchedEffect
        c.setPlaybackSpeed(preferences.speedTenths / 10f)
        c.ask(PlaybackService.VOLUME_BOOST, preferences.volumeBoosted)
        c.ask(PlaybackService.SKIP_SILENCE, preferences.skipSilence)
    }

    // The service outlives the screen, so the app can be opened onto a book that is already
    // playing. When it is, the strip at the bottom has to know about it without being told.
    LaunchedEffect(chapterUri) {
        val chapter = chapterUri ?: return@LaunchedEffect
        if (playing != null) return@LaunchedEffect
        val book = library.bookOfChapter(chapter) ?: return@LaunchedEffect
        playing = book
        chapters = library.chaptersOf(book.uri)
        marks = library.marksOf(book.uri)
    }

    // And when nothing is playing at all, the strip offers back whatever was being read last:
    // opening the app and pressing one button is the whole of what most sessions are.
    LaunchedEffect(books.isEmpty()) {
        if (playing != null || books.isEmpty()) return@LaunchedEffect
        val book = library.lastRead() ?: return@LaunchedEffect
        if (playing != null) return@LaunchedEffect
        playing = book
        chapters = library.chaptersOf(book.uri)
        // Its marks as well as its files. Without them a book that is one long recording is
        // offered back with no chapters at all, and the way into its chapter list - the line
        // naming what is playing - is not drawn.
        marks = library.marksOf(book.uri)
    }

    // What the app last said - an announcement in the player, how a download or a pull went - stays
    // until the next press or the next screen: on this panel words on a timer could be gone before
    // they were read. A pull still asking keeps its line until it has an answer.
    fun clearSaid() {
        announcement = null
        downloadSaid = null
        if (!serverBusy) pullSaid = null
    }
    LaunchedEffect(screen) { clearSaid() }

    // Places and bookmarks, to and from a file the reader picks. The restore row is armed (see
    // restoreArmed under Screen.Settings).
    val savePlaces = rememberLauncherForActivityResult(FilesCreateDocument("application/json")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val ok = PlacesFiles.save(context, uri)
            notice = context.getString(if (ok) R.string.places_saved else R.string.places_not_saved)
        }
    }
    // The marks and notes of the book in the player, as Markdown, to a file the reader picks.
    val saveNotes = rememberLauncherForActivityResult(FilesCreateDocument("text/markdown")) { uri ->
        val book = playing
        if (uri == null || book == null) return@rememberLauncherForActivityResult
        scope.launch {
            val files = library.chaptersOf(book.uri)
            val inside = library.marksOf(book.uri)
            val ok = NotesFiles.save(
                context,
                uri,
                book,
                partsOf(files, inside).map { NotesMarkdown.Chapter(it.title, it.chapterUri, it.startMs) },
            )
            notice = context.getString(if (ok) R.string.notes_saved else R.string.notes_not_saved)
        }
    }
    val restorePlaces = rememberLauncherForActivityResult(FilesOpenDocument(writable = false)) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        // Paused first, or the player would go on writing its own place over the restored one.
        // The pause itself writes the old place once more, from the playback service and in its
        // own time, so it may land after the restore: the player is sent to the restored place
        // below, which the service then writes after it.
        controller?.pause()
        scope.launch {
            val r = context.resources
            val result = PlacesFiles.restore(context, uri)
            val message = when (result) {
                is PlacesFiles.Result.Done -> buildString {
                    append(r.getQuantityString(R.plurals.places_restored, result.books, result.books))
                    if (result.notFound > 0) append(' ').append(r.getQuantityString(R.plurals.places_not_found, result.notFound, result.notFound))
                }
                is PlacesFiles.Result.Refused -> context.getString(
                    when (result.kind) {
                        PlacesBackup.BackupException.Kind.NOT_A_BACKUP -> R.string.places_not_ours
                        PlacesBackup.BackupException.Kind.NEWER -> R.string.places_newer
                        PlacesBackup.BackupException.Kind.DAMAGED -> R.string.places_damaged
                    },
                )
                PlacesFiles.Result.Unreadable -> context.getString(R.string.places_unreadable)
            }
            // The book in the strip holds its place from before the restore, and Play would carry
            // on from there and write it back. Take the restored place, in the player too.
            playing?.let { held ->
                val fresh = library.book(held.uri) ?: return@let
                // The place from the file rather than the row read back, which the pause's late
                // write may already have put back to the old one.
                val place = (result as? PlacesFiles.Result.Done)?.places?.firstOrNull { it.bookUri == held.uri }
                playing = if (place == null) fresh else fresh.copy(
                    currentChapterUri = place.chapterUri,
                    positionMs = place.positionMs,
                    lastPlayedAt = place.lastPlayedAt,
                )
                val c = controller ?: return@let
                if (c.mediaItemCount == 0 || c.getMediaItemAt(0).mediaId != chapters.firstOrNull()?.uri) return@let
                val chapterUri = place?.chapterUri ?: fresh.currentChapterUri
                val at = chapters.indexOfFirst { it.uri == chapterUri }
                if (at >= 0) c.seekTo(at, place?.positionMs ?: fresh.positionMs)
            }
            notice = message
        }
    }

    val pickFolder = rememberLauncherForActivityResult(
        FilesOpenTree(),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        // Without taking the permission, the grant dies with this activity.
        // Reading only: the app plays what is in the folder and never writes to it. (A folder
        // granted before 23 November may hold writing too; it is left as it is, and unused.)
        context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        grants = context.contentResolver.persistedUriPermissions.map { it.uri }
        // Asked once the folder has been read, not before: what is in it decides which answer the
        // question opens on, and the app cannot suggest one without looking.
        newlyGranted = uri
        scanning = true
    }

    // A folder the reader granted stays granted, so the card is re-read every time the app opens:
    // books get added and removed while the app is not running, and the reader should not have to
    // ask for a scan they never asked to skip.
    // With no folder left there is still something to read off: books a folder left behind.
    LaunchedEffect(Unit) {
        if (Folders.scanOnOpen(folders = grants.size, cardBooks = library.cardBooks())) scanning = true
    }

    // The server's catalogue is read again, once, when this app has learnt to keep something
    // new from it -- see [Preferences.serverPass]. Quietly: the shelves fill in as it lands, and
    // a failure is nothing to announce, since the next open tries again.
    LaunchedEffect(Unit) {
        if (!preferences.hasServer || preferences.serverLibraryId.isBlank() || preferences.serverPass >= SERVER_PASS) return@LaunchedEffect
        val client = AbsClient(AbsServer(preferences.serverUrl, preferences.serverToken), context.resources)
        val synced = AbsSync.sync(client, preferences.serverLibraryId, library.library, context) { _, _ -> }
        if (synced is AbsResult.Success) preferences.serverPass = SERVER_PASS
    }

    // Reading a tree over SAF is disk work and belongs off the main thread.
    LaunchedEffect(scanning) {
        if (!scanning) return@LaunchedEffect
        // With no folder left the scan still runs, over nothing: that is what takes the books of
        // the last folder off the shelves when the reader stops reading it. Skipping it left them
        // listed, and after the next start Play could not open them and said nothing.
        shapes = withContext(Dispatchers.IO) { library.rescan(grants) }
        // A folder chosen while another cannot be read may be that same folder at a new address.
        // Then the old row is given up, its places and bookmarks carried over first, so the reader
        // is not left with a row that never reads and every book listed twice.
        val picked = newlyGranted?.toString()
        val gone = shapes.filterValues { it == TreeShape.Unreadable }.keys - setOfNotNull(picked)
        if (picked != null && shapes[picked] != TreeShape.Unreadable && gone.isNotEmpty()) {
            val replaced = withContext(Dispatchers.IO) { library.carryOver(picked, gone) }
            if (replaced.isNotEmpty()) {
                replaced.forEach { old ->
                    // Writing too: a folder granted before 23 November may hold it.
                    runCatching {
                        context.contentResolver.releasePersistableUriPermission(
                            old.toUri(),
                            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                        )
                    }
                    preferences.forgetReading(old)
                }
                grants = context.contentResolver.persistedUriPermissions.map { it.uri }
                shapes = withContext(Dispatchers.IO) { library.rescan(grants) }
            }
        }
        // The book in the player may be one the scan has just dropped. It goes from the strip too.
        val held = playing
        if (held != null && held.sourceType == SOURCE_LOCAL && library.book(held.uri) == null) {
            controller?.stop()
            controller?.clearMediaItems()
            playing = null
            chapters = emptyList()
            marks = emptyList()
        }
        scanning = false
        newlyGranted?.let {
            asking = it
            newlyGranted = null
        }
    }

    // Lengths are read after the library is on screen, and go on being read for as long as the app
    // is open. Cancelling with the screen is the point: this is work that can always be resumed.
    LaunchedEffect(scanning) {
        if (scanning) return@LaunchedEffect
        DurationReader(context).run()
    }

    // What is left of the book, not of the chapter: the strip is there to say how much reading is
    // still in front of you, and a chapter boundary is not something the reader chose.
    val remaining = remember(chapters, chapterUri, position, duration, playing) {
        // Where the reader is comes from the player when there is one, and from what was written
        // down when there is not — a book offered back after a cold start has no player yet.
        val at = chapters.indexOfFirst { it.uri == (chapterUri ?: playing?.currentChapterUri) }
        val here = if (chapterUri != null) position else playing?.positionMs ?: 0L
        val chapterLength = Progress.chapterLength(
            if (chapterUri != null) duration else 0L,
            chapters.getOrNull(at)?.durationMs ?: 0L,
        )
        Progress.remaining(
            if (at < 0) emptyList() else chapters.drop(at + 1).map { it.durationMs },
            chapterLength,
            here,
        )
    }
    // A book is read in parts. Usually a part is a file; for a book delivered as one long
    // recording it is a mark inside that file. Everything downstream treats them the same, so
    // neither kind of book needs its own transport, its own list or its own label.
    val parts = remember(chapters, marks) { partsOf(chapters, marks) }
    val startsAt = remember(parts, chapters) {
        // Where a part begins in the whole book: everything before its file, plus its own offset.
        var before = 0L
        val ends = chapters.associate { chapter ->
            val at = before
            before += chapter.durationMs.coerceAtLeast(0)
            chapter.uri to at
        }
        parts.map { (ends[it.chapterUri] ?: 0L) + it.startMs }
    }
    val atPart = remember(parts, chapterUri, position, playing) {
        // A book opened but not yet started has nothing prepared, so chapterUri is null and no
        // part matches - which left this at -1, emptied the chapter name, and took away the only
        // way into the chapter list: the book looked as though it had no chapters at all until
        // you pressed play. Unprepared, the book itself is the one that knows where it is.
        val inPart = chapterUri ?: playing?.currentChapterUri
        val into = if (chapterUri != null) position else playing?.positionMs ?: 0L
        parts.indexOfLast { it.chapterUri == inPart && it.startMs <= into }
            .takeIf { it >= 0 }
            ?: parts.indexOfFirst { it.chapterUri == inPart }.coerceAtLeast(0)
    }
    /**
     * Does something to the player, handing it the book first if it has never been given one.
     *
     * A book offered back after a cold start is known to the app and unknown to the player, and
     * everything that moves through a book asks the player - so pressing any of it did nothing at
     * all until play had been pressed once. The first press now loads the book and then does what
     * it was pressed for. Loading it earlier, on arrival at the screen, would work as well and put
     * a paused notification in the shade for a book nobody has touched yet.
     */
    val withPlayer = { action: (MediaController) -> Unit ->
        val c = controller
        val book = playing
        if (c != null && book != null) {
            if (c.mediaItemCount == 0 && chapters.isNotEmpty()) {
                scope.launch {
                    c.load(context, chapters, book)
                    action(c)
                }
            } else {
                action(c)
            }
        }
        Unit
    }

    val goToPart = { index: Int ->
        parts.getOrNull(index)?.let { part ->
            val at = chapters.indexOfFirst { it.uri == part.chapterUri }
            if (at >= 0) withPlayer { it.seekTo(at, part.startMs) }
        }
        Unit
    }

    // Where the reader is, and how long the part is, as the screen should say it: from the player
    // when it holds the book, and from what was written down when it does not. Without this a
    // book that has not been started reads 0:00:00 of 0:00:00 however far into it the reader is,
    // and the bar sits at the beginning of a book they are eleven hours through.
    val shownPosition = if (chapterUri != null) position else playing?.positionMs ?: 0L
    val shownDuration = run {
        // A book that has never been started has no chapter written down, and pressing play would
        // start it at the first one, so that is the length to show.
        val part = chapters.firstOrNull { it.uri == (chapterUri ?: playing?.currentChapterUri) } ?: chapters.firstOrNull()
        Progress.chapterLength(if (chapterUri != null) duration else 0L, part?.durationMs ?: 0L)
    }

    // A length the library has not read yet is read now, for the one file the player is about to
    // show: the background pass works through the whole library and may be hours from this book,
    // and the chapters held here are a snapshot, so they are read again afterwards.
    LaunchedEffect(playing?.uri, chapters.size, chapterUri, playing?.currentChapterUri) {
        if (chapterUri != null && duration > 0) return@LaunchedEffect
        val part = chapters.firstOrNull { it.uri == (chapterUri ?: playing?.currentChapterUri) }
            ?: chapters.firstOrNull() ?: return@LaunchedEffect
        if (part.durationMs > 0) return@LaunchedEffect
        val book = playing ?: return@LaunchedEffect
        DurationReader(context).now(part)
        if (playing?.uri == book.uri) chapters = library.chaptersOf(book.uri)
    }

    val nowPlaying = playing?.let {
        // Minutes off the player and seconds on it: the strip is read at a glance, and a number
        // that changes every second makes the panel redraw every second to say nothing new.
        NowPlaying(
            title = it.shownTitle(),
            remaining = when {
                screen == Screen.Player -> remaining.asClock()
                // A book read to its end says so, not "0 min left". The book held here is the
                // copy taken when it was opened, so the end just reached is asked of the player,
                // and whether it is still finished of the library's row as it is now.
                Progress.saysFinished(endNoted, isPlaying, (byUri[it.uri] ?: it).isFinished()) ->
                    context.getString(R.string.library_finished)
                else -> remaining.asMinutesLeft(context.resources)
            },
            isPlaying = isPlaying,
        )
    }
    // Coming back after a pause, playback steps back a little first: the last few seconds before
    // a reader stops listening are the ones they did not take in.
    /**
     * Opening a book, from wherever it was tapped.
     *
     * One function rather than a copy per list, because the two lists that show books had a copy
     * each and only one of them learnt that a book can now be somewhere else: a book still on the
     * server opened the player from the search results and sat there at 0:00 of 49:02 with
     * nothing to play. A list should not have to know that.
     *
     * [start] is false for a file another app handed over: any app can hand one over, so the
     * book is put in the player and left for the reader to start.
     */
    val openBookThen: (BookEntity, Boolean) -> Unit = { book, start ->
        if (!book.kept) {
            // Nothing to play yet. Tapping it can only usefully mean "fetch this", or, while it is
            // being fetched, "stop".
            if (keepingState?.bookUri == book.uri) stoppingDownload = true else keeping = book
        } else {
            playing = book
            screen = Screen.Player
            scope.launch {
                chapters = library.chaptersOf(book.uri)
                marks = library.marksOf(book.uri)
                val c = controller ?: return@launch
                // The book already in the player carries on from where it is. Loading it again
                // would seek to the place last written, up to a few seconds behind, and then
                // write that older place over the true one.
                if (carriesOnInPlace(c.holds(chapters), c.playbackState, c.playerError != null)) {
                    // A stop from a headset or the system leaves the book in the player but idle,
                    // and an idle player does not play until it is prepared again.
                    if (c.playbackState == Player.STATE_IDLE) c.prepare()
                    if (start) c.playWhenReady = true
                } else if (start) {
                    c.play(context, chapters, book)
                } else {
                    // The book playing before is put down, so the new one does not start in its
                    // place.
                    c.playWhenReady = false
                    c.load(context, chapters, book)
                }
            }
        }
    }
    val openBook: (BookEntity) -> Unit = { book -> openBookThen(book, true) }

    // An audiobook file another app handed over, opened as a book of its own once there is a
    // player to hand it to, and from where the reader stopped if it has been opened before.
    var fileToOpen by remember { mutableStateOf<Uri?>(null) }
    LaunchedEffect(openedFile) {
        if (openedFile != null) {
            fileToOpen = openedFile
            onOpenedFileTaken()
        }
    }
    // A book Shelf asked for: opened as a tap on it would open it, once there is a player.
    LaunchedEffect(openedBook, controller) {
        val key = openedBook ?: return@LaunchedEffect
        if (controller == null) return@LaunchedEffect
        // Taken off first, which cancels this effect, so the opening runs in the screen's scope.
        onOpenedBookTaken()
        scope.launch { library.book(key)?.let { openBook(it) } }
    }
    var fileWaitingForAccess by remember { mutableStateOf<Uri?>(null) }
    val askForAudioAccess = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val uri = fileWaitingForAccess
        fileWaitingForAccess = null
        if (granted) {
            fileToOpen = uri
        } else {
            notice = context.getString(R.string.opened_file_needs_access)
        }
    }
    LaunchedEffect(fileToOpen, controller) {
        val uri = fileToOpen ?: return@LaunchedEffect
        if (controller == null) return@LaunchedEffect
        // Taken off before the work is started elsewhere: clearing it changes this effect's
        // key, which cancels the effect, and would cancel the opening with it.
        fileToOpen = null
        scope.launch {
            val book = OpenedBook.open(context, uri)
            if (book != null) {
                openBookThen(book, false)
                return@launch
            }
            // A file named by its path can only be read with access to the phone's audio files,
            // which is asked for here, when it is needed, and nowhere else.
            val permission = if (android.os.Build.VERSION.SDK_INT >= 33) {
                android.Manifest.permission.READ_MEDIA_AUDIO
            } else {
                android.Manifest.permission.READ_EXTERNAL_STORAGE
            }
            val allowed = ContextCompat.checkSelfPermission(context, permission) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED
            if (OpenedBook.needsMediaAccess(uri) && !allowed) {
                fileWaitingForAccess = uri
                askForAudioAccess.launch(permission)
            } else {
                notice = context.getString(R.string.opened_file_unreadable)
            }
        }
    }

    // Server books with audio on the phone, all of it or not: one the server gave another file
    // waits to fetch it and still holds the files it had, which stay listed here to be given back.
    val withAudio by remember(library) {
        library.library.serverBooksWithAudioNow().distinctUntilChanged().map { it.toSet() }
    }.collectAsState(initial = emptySet())

    // The LibriVox books that would play with the wifi off: every chapter a file on the phone.
    val libriVoxOnPhone by remember(library) {
        library.library.booksAllOnPhoneNow(LibriVox.SOURCE).distinctUntilChanged().map { it.toSet() }
    }.collectAsState(initial = emptySet())
    LaunchedEffect(libriVoxOnPhone) {
        libriVoxSizes = libriVoxOnPhone.associateWith { AbsDownloader.sizeOf(context, library.library, it) }
    }
    // The book in the player has just come down whole: from now on it plays from the files.
    LaunchedEffect(libriVoxOnPhone, controller) {
        val book = playing ?: return@LaunchedEffect
        val c = controller ?: return@LaunchedEffect
        if (book.uri !in libriVoxOnPhone) return@LaunchedEffect
        val fresh = library.chaptersOf(book.uri)
        chapters = fresh
        c.takeFiles(context, fresh)
    }

    // Asked as the reader types, once they stop for a moment: two requests a search, and the
    // catalogue asks to be used considerately. Nothing at all while LibriVox is off.
    LaunchedEffect(query, preferences.libriVox, screen == Screen.Search) {
        val words = query.trim()
        if (!preferences.libriVox || screen != Screen.Search || words.length < 2) {
            libriVoxHits = emptyList()
            libriVoxStatus = null
            return@LaunchedEffect
        }
        libriVoxStatus = context.getString(R.string.librivox_searching)
        delay(700)
        when (val found = LibriVox.search(words, context.resources)) {
            is AbsResult.Failure -> {
                libriVoxHits = emptyList()
                libriVoxStatus = found.message
            }
            is AbsResult.Success -> {
                libriVoxHits = found.value
                libriVoxStatus = if (found.value.isEmpty()) context.getString(R.string.librivox_found_none) else null
            }
        }
    }

    // A LibriVox book tapped in Search: one already in the library opens as it is; a new one is
    // asked for its chapters, added, and started.
    val openLibriVox: (String) -> Unit = { id ->
        val uri = LibriVox.bookUri(id)
        val have = books.firstOrNull { it.uri == uri }
        if (have != null) {
            openBook(have)
        } else if (!libriVoxAdding) {
            libriVoxAdding = true
            val title = libriVoxHits.firstOrNull { it.id == id }?.title.orEmpty()
            libriVoxStatus = context.getString(R.string.librivox_adding, title)
            scope.launch {
                try {
                    when (val got = LibriVox.book(id, context.resources)) {
                        is AbsResult.Failure -> libriVoxStatus = got.message
                        is AbsResult.Success -> {
                            val row = LibriVox.add(library.library, got.value)
                            libriVoxStatus = null
                            openBook(row)
                        }
                    }
                } finally {
                    libriVoxAdding = false
                }
            }
        }
    }

    // Every book downloaded from a server or a Nextcloud folder; each screen shows its own.
    val keptBooks = remember(books, keptSizes, withAudio) {
        books.filter { isServerSource(it.sourceType) && (it.kept || it.uri in withAudio) }
            .map {
                KeptBook(
                    id = it.uri,
                    title = it.shownTitle(),
                    author = it.shownAuthor(),
                    size = keptSizes[it.uri]?.asSize(context.resources),
                )
            }
    }

    // Adding up files is disk work, so it happens once per change in what is kept rather than on
    // every draw. The rows appear immediately and gain their sizes a moment later, which is the
    // right way round: the list is the answer and the size is a detail of it.
    LaunchedEffect(keptBooks.map { it.id }) {
        val ids = keptBooks.map { it.id }
        keptSizes = ids.associateWith { AbsDownloader.sizeOf(context, library.library, it) }
    }

    val playPause: () -> Unit = {
        val c = controller
        val book = playing
        if (c != null && book != null && c.mediaItemCount == 0) {
            // Offered back rather than playing: the player has never been given this book.
            scope.launch {
                if (chapters.isEmpty()) {
                    chapters = library.chaptersOf(book.uri)
                    marks = library.marksOf(book.uri)
                }
                c.play(context, chapters, book)
            }
        } else if (c != null) {
            if (c.isPlaying) {
                c.pause()
            } else if (c.playbackState == Player.STATE_ENDED ||
                (c.mediaItemCount > 0 && c.currentMediaItemIndex == c.mediaItemCount - 1 &&
                    c.duration > 0 && c.currentPosition >= c.duration - 1_000)
            ) {
                // The book has been played to its end (or paused within its last second): play
                // begins it again, from the first chapter, rather than seeking back from the
                // end and ending at once.
                c.seekTo(0, 0L)
                c.play()
            } else {
                // A player that could not open the book stands idle until it is asked to open it
                // again; without that a second press of Play did nothing and said nothing.
                if (c.playerError != null) c.prepare()
                val back = preferences.autoRewindSeconds * 1_000L
                if (back > 0) c.seekTo((c.currentPosition - back).coerceAtLeast(0))
                c.play()
            }
        }
    }

    // The hardware key means exactly what that screen's cross means, and a reader who presses it
    // on the library should leave the app rather than be held there.
    BackHandler(enabled = chaptersOpen) { chaptersOpen = false }

    BackHandler(enabled = screen != Screen.Library && !chaptersOpen) {
        screen = when (val leaving = screen) {
            Screen.Bookmarks -> Screen.Player
            is Screen.Shelf -> leaving.back
            Screen.Folders -> Screen.Settings
            is Screen.Server -> leaving.back
            is Screen.Nextcloud -> leaving.back
            Screen.LibriVox -> Screen.Settings
            else -> Screen.Library
        }
    }

    // Every screen sits above the download line, so a book being fetched is never out of sight.
    Column(
        modifier = Modifier
            .fillMaxSize()
            // Any press anywhere takes down what was said, seen before the press does its own work
            // and never taking the press from it.
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    clearSaid()
                }
            },
    ) {
        Box(modifier = Modifier.weight(1f)) {
            when (val current = screen) {
                Screen.Library -> {
                    // A shelf is whatever the reader chose to group by. Books that cannot answer -- no
                    // author, no genre -- get one shelf of their own at the end, because a book the app
                    // can see and the reader cannot is worse than a plain heading saying so. It is not a
                    // made-up author: it says the files do not name one. The row is only there when
                    // something is on it, so a tidy library never sees it.
                    val shelves = remember(shelvedBooks, preferences.shelving) {
                        val named = shelvedBooks.shelfHeadings(preferences.shelving)
                            .map { name ->
                                // Only an author's shelf can be removed, and only when some of it is
                                // on the phone: a genre is not a thing anyone meant to delete.
                                val here = if (preferences.shelving == Shelving.Author) {
                                    shelvedBooks.filter { it.kept && it.isOnShelf(name, Shelving.Author) }
                                } else {
                                    emptyList()
                                }
                                LibraryRow(
                                    title = preferences.shelving.shown(name, context.resources),
                                    id = name,
                                    removable = here.isNotEmpty(),
                                )
                            }
                        if (shelvedBooks.any { it.shelf(preferences.shelving) == null }) {
                            named + LibraryRow(title = preferences.shelving.unnamed(context.resources), id = UNNAMED)
                        } else {
                            named
                        }
                    }
                    LibraryScreen(
                        rows = shelves,
                        status = when {
                            pullSaid != null -> pullSaid
                            scanning -> stringResource(R.string.library_scanning)
                            // Lasting, for as long as a folder cannot be read: its books are still
                            // on the shelves and will not play until it can.
                            TreeShape.Unreadable in shapes.values -> stringResource(R.string.library_folder_unreadable)
                            else -> null
                        },
                        nowPlaying = nowPlaying,
                        onRowClick = { screen = Screen.Shelf(it.id.takeIf { id -> id != UNNAMED }) },
                        onSearchClick = { query = ""; searchFocusPending = true; screen = Screen.Search },
                        onSettingsClick = { screen = Screen.Settings },
                        onNowPlayingClick = { screen = Screen.Player },
                        onPlayPauseClick = playPause,
                        listState = libraryList,
                        onPullAtTop = {
                            // One job at a time on the server, as everywhere else: a pull while it
                            // is already busy is not a second request.
                            if (!serverBusy) scope.launch {
                                serverBusy = true
                                pullSaid = context.getString(R.string.library_pull_checking)
                                var failed: String? = null
                                if (preferences.hasServer && preferences.serverLibraryId.isNotBlank()) {
                                    val client = AbsClient(AbsServer(preferences.serverUrl, preferences.serverToken), context.resources)
                                    (AbsSync.sync(client, preferences.serverLibraryId, library.library, context) as? AbsResult.Failure)
                                        ?.let { failed = it.message }
                                }
                                // Home's account is asked for again before each read of the folder.
                                if (preferences.usesHomeAccount) HomeLink.refresh(context)
                                if (preferences.nextcloudReady) {
                                    val client = NextcloudClient(preferences.nextcloudAccount(), context.resources)
                                    (NextcloudSync.sync(client, library.library) as? AbsResult.Failure)
                                        ?.let { failed = failed ?: it.message }
                                    client.userId?.let { preferences.nextcloudUserId = it }
                                }
                                pullSaid = failed ?: context.getString(R.string.library_pull_done)
                                serverBusy = false
                            }
                        }.takeIf { (preferences.hasServer && preferences.serverLibraryId.isNotBlank()) || preferences.hasNextcloud },
                        onRecentClick = { screen = Screen.Recent }.takeIf { recentBooks.isNotEmpty() },
                        onChooseFolder = { pickFolder.launch(null) },
                        onConnectServer = { screen = Screen.Server(back = Screen.Library) }.takeIf { !preferences.hasServer },
                        onConnectNextcloud = { serverStatus = null; screen = Screen.Nextcloud(back = Screen.Library) }.takeIf { !preferences.hasNextcloud },
                    )
                }

                Screen.Recent -> {
                    val recent = remember(recentBooks, keepingNow, preferences.failedDownloads) {
                        recentBooks.map { book ->
                            book.toRow(
                                context.resources,
                                keepingNow?.takeIf { it.first == book.uri }?.second,
                                failed = book.uri in preferences.failedDownloads,
                            )
                        }
                    }
                    BooksScreen(
                        shelf = stringResource(R.string.library_recent),
                        books = recent,
                        nowPlaying = nowPlaying,
                        onClose = { screen = Screen.Library },
                        onBookClick = { row ->
                            books.firstOrNull { it.uri == row.id }?.let(openBook)
                        },
                        onNowPlayingClick = { screen = Screen.Player },
                        onPlayPauseClick = playPause,
                        showAuthor = true,
                        listState = recentList,
                    )
                }

                is Screen.Shelf -> {
                    val shelving = current.by ?: preferences.shelving
                    val shelved = remember(shelvedBooks, current.name, shelving, keepingNow, preferences.failedDownloads) {
                        // Matched the same way the shelf was named, or a shelf collated from two
                        // spellings would open holding only the books that used one of them.
                        shelvedBooks.filter { book ->
                            val shelf = book.shelf(shelving)
                            if (current.name == null) shelf == null else shelf != null && Sameness.key(shelf) == Sameness.key(current.name)
                        }.map { book ->
                            book.toRow(
                                context.resources,
                                keepingNow?.takeIf { it.first == book.uri }?.second,
                                failed = book.uri in preferences.failedDownloads,
                            )
                        }
                    }

                    BooksScreen(
                        shelf = current.name?.let { shelving.shown(it, context.resources) }
                            ?: shelving.unnamed(context.resources),
                        books = shelved,
                        nowPlaying = nowPlaying,
                        onClose = { screen = current.back },
                        onBookClick = { row ->
                            books.firstOrNull { it.uri == row.id }?.let(openBook)
                        },
                        onNowPlayingClick = { screen = Screen.Player },
                        onPlayPauseClick = playPause,
                        listState = shelfLists.getOrPut("$shelving\u0000${current.name ?: UNNAMED}") { LazyListState() },
                    )
                }

                Screen.Player -> {
                    val book = playing
                    if (book == null) {
                        screen = Screen.Library
                    } else {
                        PlayerScreen(
                            playback = Playback(
                                author = authorOf(book),
                                title = book.shownTitle(),
                                chapter = if (parts.size > 1) parts.getOrNull(atPart)?.title.orEmpty() else "",
                                positionMs = shownPosition,
                                durationMs = shownDuration,
                                isPlaying = isPlaying,
                                announcement = announcement,
                                skipSeconds = preferences.skipSeconds,
                                sleepArmed = sleepArmed,
                                sleepMinutes = preferences.sleepMinutes,
                                sleepRemaining = sleepRemainingMs.takeIf { sleepArmed }?.asMinutes(),
                                volumeBoosted = preferences.volumeBoosted,
                                skipSilence = preferences.skipSilence,
                                locked = locked,
                            ),
                            tools = PlaybackTools(
                                onClose = { screen = Screen.Library },
                                onSleepTimer = {
                                    controller?.ask(PlaybackService.SLEEP_TIMER, !sleepArmed)
                                },
                                onVolume = {
                                    preferences.volumeBoosted = !preferences.volumeBoosted
                                    controller?.ask(PlaybackService.VOLUME_BOOST, preferences.volumeBoosted)
                                    announcement =
                                        context.getString(if (preferences.volumeBoosted) R.string.player_volume_boost_on else R.string.player_volume_boost_off)
                                },
                                onSpeed = { editing = Editing.Speed },
                                onSkipSilence = {
                                    preferences.skipSilence = !preferences.skipSilence
                                    controller?.ask(PlaybackService.SKIP_SILENCE, preferences.skipSilence)
                                    announcement =
                                        context.getString(if (preferences.skipSilence) R.string.player_skip_silence_on else R.string.player_skip_silence_off)
                                },
                                onBookmarks = { screen = Screen.Bookmarks },
                                onNote = {
                                    // Read before the pause, so the note stands where it was asked for.
                                    val c = controller
                                    val loaded = c != null && c.mediaItemCount > 0 && chapterUri != null
                                    val at = if (loaded) c!!.currentPosition.coerceAtLeast(0) else shownPosition
                                    val chapter = chapterUri ?: book.currentChapterUri ?: chapters.firstOrNull()?.uri
                                    if (chapter != null) {
                                        val resume = loaded && c!!.isPlaying
                                        if (resume) c!!.pause()
                                        noting = Noting(null, book.uri, chapter, at, "", resume)
                                    }
                                },
                                onAuthor = authorOf(book)?.let { author ->
                                    { screen = Screen.Shelf(author, by = Shelving.Author, back = Screen.Player) }
                                },
                                onLock = {
                                    locked = !locked
                                    announcement = context.getString(if (locked) R.string.player_controls_locked else R.string.player_controls_unlocked)
                                },
                            ),
                            transport = Transport(
                                // Back to the start of this part, or to the one before it when the
                                // reader is already at the start - which is how every other player
                                // behaves and what the button is reached for in the dark.
                                onPreviousChapter = {
                                    val into = shownPosition - (parts.getOrNull(atPart)?.startMs ?: 0L)
                                    goToPart(if (into > RESTART_MS || atPart <= 0) atPart else atPart - 1)
                                },
                                onRewind = {
                                    val skip = preferences.skipSeconds * 1_000L
                                    withPlayer { it.seekTo((it.currentPosition - skip).coerceAtLeast(0)) }
                                },
                                onPlayPause = playPause,
                                onForward = {
                                    val skip = preferences.skipSeconds * 1_000L
                                    withPlayer { it.seekTo(it.currentPosition + skip) }
                                },
                                onNextChapter = { goToPart((atPart + 1).coerceAtMost(parts.size - 1)) },
                                onSeekTo = { to -> withPlayer { it.seekTo(to) } },
                            ),
                            chapters = Chapters(
                                // Where a chapter begins is where everything before it ended, which is
                                // what a reader means by "how far in is chapter nine".
                                rows = remember(parts, startsAt) {
                                    parts.mapIndexed { index, part ->
                                        ChapterRow(
                                            id = index,
                                            number = index + 1,
                                            name = part.title,
                                            startsAt = (startsAt.getOrNull(index) ?: 0L).asClock(),
                                        )
                                    }
                                },
                                playingIndex = atPart,
                                open = chaptersOpen,
                                onOpen = { chaptersOpen = true },
                                onPick = { row ->
                                    goToPart(row.id)
                                    chaptersOpen = false
                                },
                                onDismiss = { chaptersOpen = false },
                            ),
                        )
                    }
                }

                Screen.Search -> {
                    // Matched on both the book and whoever wrote it, because a reader looking for a book
                    // by author does not think of that as a different kind of search.
                    // Said the same way the shelf says it: a book found here is as likely to be
                    // the one downloading, or the one that failed to.
                    val found = remember(shelvedBooks, query, keepingNow, preferences.failedDownloads) {
                        if (query.isBlank()) {
                            emptyList()
                        } else {
                            // Accents and capitals do not matter: "Elodie" finds "Élodie".
                            val wanted = Sameness.fold(query)
                            shelvedBooks.filter {
                                Sameness.fold(it.shownTitle()).contains(wanted) ||
                                    it.shownAuthor()?.let { author -> Sameness.fold(author).contains(wanted) } == true
                            }.map { book ->
                                book.toRow(
                                    context.resources,
                                    keepingNow?.takeIf { it.first == book.uri }?.second,
                                    failed = book.uri in preferences.failedDownloads,
                                )
                            }
                        }
                    }
                    val searchShelves = remember(shelvedBooks, preferences.shelving) {
                        shelvedBooks.shelfHeadings(preferences.shelving)
                            .map { LibraryRow(title = preferences.shelving.shown(it, context.resources), id = it) }
                    }
                    SearchScreen(
                        query = query,
                        shelves = searchShelves,
                        found = found,
                        nowPlaying = nowPlaying,
                        onQueryChange = { query = it },
                        onBack = { screen = Screen.Library },
                        onShelfClick = { screen = Screen.Shelf(it.id) },
                        onBookClick = { row ->
                            books.firstOrNull { it.uri == row.id }?.let(openBook)
                        },
                        onNowPlayingClick = { screen = Screen.Player },
                        onPlayPauseClick = playPause,
                        shelfListState = searchShelfList,
                        foundListState = searchFoundList,
                        focusOnArrival = searchFocusPending,
                        onArrivalFocused = { searchFocusPending = false },
                        libriVox = if (preferences.libriVox && query.trim().length >= 2) {
                            LibriVoxSearch(
                                status = libriVoxStatus,
                                hits = libriVoxHits.map { hit ->
                                    BookRow(
                                        id = hit.id,
                                        title = hit.title,
                                        author = hit.author,
                                        duration = (hit.seconds * 1000).takeIf { it > 0 }?.asClock(),
                                        percent = null,
                                        // English is most of the catalogue; any other language is said.
                                        state = hit.language?.takeIf { !it.equals("English", ignoreCase = true) }
                                            ?: stringResource(R.string.librivox_in_library).takeIf { books.any { it.uri == LibriVox.bookUri(hit.id) } },
                                    )
                                },
                            )
                        } else {
                            null
                        },
                        onLibriVoxClick = { row -> openLibriVox(row.id) },
                    )
                }

                Screen.Bookmarks -> {
                    val book = playing
                    if (book == null) {
                        screen = Screen.Library
                    } else {
                        val marks by library.bookmarks(book.uri).collectAsState(initial = emptyList())
                        val now = System.currentTimeMillis()
                        BookmarksScreen(
                            bookmarks = marks.map {
                                BookmarkRow(
                                    id = it.id,
                                    when_ = stringResource(
                                        R.string.bookmarks_when,
                                        if (now - it.createdAt < DateUtils.MINUTE_IN_MILLIS) {
                                            stringResource(R.string.bookmarks_just_now)
                                        } else {
                                            DateUtils.getRelativeTimeSpanString(it.createdAt, now, DateUtils.MINUTE_IN_MILLIS)
                                        },
                                        DateFormat.getTimeFormat(context).format(it.createdAt),
                                    ),
                                    position = it.positionMs.asClock(),
                                    automatic = it.automatic,
                                    label = it.label,
                                    note = it.note,
                                )
                            },
                            onClose = { screen = Screen.Player },
                            onGoTo = { row ->
                                val mark = marks.firstOrNull { it.id == row.id } ?: return@BookmarksScreen
                                val at = chapters.indexOfFirst { it.uri == mark.chapterUri }
                                if (at >= 0) withPlayer { it.seekTo(at, mark.positionMs) }
                                screen = Screen.Player
                            },
                            onDelete = { row -> scope.launch { library.deleteBookmark(row.id) } },
                            onRename = { row, name -> scope.launch { library.renameBookmark(row.id, name) } },
                            onNote = { row ->
                                marks.firstOrNull { it.id == row.id }?.let {
                                    noting = Noting(it.id, it.bookUri, it.chapterUri, it.positionMs, it.note, resume = false)
                                }
                            },
                            onSaveNotes = if (marks.any { NotesMarkdown.wanted(it.automatic, it.label, it.note) }) {
                                { saveNotes.launch(NotesMarkdown.fileName(PlacesFiles.titleOf(book))) }
                            } else {
                                null
                            },
                            onAdd = {
                                val chapter = chapterUri
                                if (chapter != null) {
                                    scope.launch {
                                        library.addBookmark(book.uri, chapter, position, automatic = false)
                                    }
                                }
                            },
                        )
                    }
                }

                Screen.Folders -> {
                    FoldersScreen(
                        folders = grants.map { uri ->
                            FolderRow(
                                id = uri.toString(),
                                // The tail of the document id is what the reader called the folder; the
                                // rest is the provider's business.
                                name = uri.lastPathSegment.orEmpty().substringAfterLast('/')
                                    .substringAfterLast(':').ifBlank { uri.toString() },
                                byAuthor = shapes[uri.toString()] == TreeShape.AuthorsThenBooks,
                                // What the scan made of it, which is the answer the reader needs when a
                                // book has not turned up. Until one has run, what they said it was.
                                how = when (shapes[uri.toString()]) {
                                    TreeShape.AuthorsThenBooks -> stringResource(R.string.folders_shape_authors_then_books)
                                    TreeShape.BooksInFolders -> stringResource(R.string.folders_shape_books)
                                    TreeShape.SingleBook -> stringResource(R.string.folders_shape_one_book)
                                    TreeShape.Empty -> stringResource(R.string.folders_shape_none)
                                    TreeShape.Unreadable -> stringResource(R.string.folders_shape_unreadable)
                                    null -> preferences.reading(uri.toString())?.let { stringResource(it.labelRes) }.orEmpty()
                                },
                            )
                        },
                        onBack = { screen = Screen.Settings },
                        onScanNow = { scanning = true },
                        onAdd = { pickFolder.launch(null) },
                        onChange = { row -> asking = row.id.toUri() },
                        onRemove = { row ->
                            // Giving the grant back is the removal: there is nowhere else the folder is
                            // written down, so it cannot come back out of step with what is permitted.
                            // Writing is given back too, for a folder granted before 23 November.
                            runCatching {
                                context.contentResolver.releasePersistableUriPermission(
                                    row.id.toUri(),
                                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                                )
                            }
                            preferences.forgetReading(row.id)
                            grants = context.contentResolver.persistedUriPermissions.map { it.uri }
                            scanning = true
                        },
                    )
                }

                is Screen.Server -> {
                    ServerScreen(
                        address = preferences.serverUrl,
                        key = preferences.serverToken,
                        bookCount = books.count { it.sourceType == AbsSync.SOURCE_ABS },
                        kept = keptBooks.filter { it.id.startsWith(AbsSync.SOURCE_ABS + ":") },
                        isBusy = serverBusy,
                        status = serverStatus,
                        onBack = { screen = current.back },
                        onCancel = { serverJob?.cancel() },
                        onConnect = { entered ->
                            serverJob = scope.launch {
                              try {
                                serverBusy = true
                                serverStatus = context.getString(R.string.server_asking)
                                val server = AbsServer(ServerAddress.withScheme(entered.address), entered.token)
                                val client = AbsClient(server, context.resources)
                                when (val found = client.libraries()) {
                                    is AbsResult.Failure -> serverStatus = found.message
                                    is AbsResult.Success -> {
                                        // A server can hold podcasts as well as books, and this app has
                                        // nothing to say about a podcast.
                                        val shelf = found.value.firstOrNull { it.mediaType == "book" }
                                        if (shelf == null) {
                                            serverStatus = context.getString(R.string.server_no_book_library)
                                        } else {
                                            preferences.serverUrl = server.base
                                            preferences.serverToken = entered.token
                                            preferences.serverLibraryId = shelf.id
                                            serverStatus = syncServer(context, client, shelf.id, library.library) {
                                                serverStatus = it
                                            }
                                        }
                                    }
                                }
                              } catch (e: kotlinx.coroutines.CancellationException) {
                                serverStatus = context.getString(R.string.server_stopped)
                                throw e
                              } finally {
                                serverBusy = false
                              }
                            }
                        },
                        onGiveBack = { givingBack = it },
                        onSyncNow = {
                            serverJob = scope.launch {
                              try {
                                serverBusy = true
                                val client = AbsClient(AbsServer(preferences.serverUrl, preferences.serverToken), context.resources)
                                serverStatus = syncServer(context, client, preferences.serverLibraryId, library.library) {
                                    serverStatus = it
                                }
                              } catch (e: kotlinx.coroutines.CancellationException) {
                                serverStatus = context.getString(R.string.server_stopped)
                                throw e
                              } finally {
                                serverBusy = false
                              }
                            }
                        },
                        onForget = {
                            scope.launch {
                                serverBusy = true
                                // A book still arriving would land after its row had gone, as a file
                                // nothing knows about. Stopped first, and waited for.
                                if (KeepService.now.value != null) {
                                    KeepService.stop(context)
                                    withTimeoutOrNull(10_000) { KeepService.now.first { it == null } }
                                }
                                // The downloads go with it. Keeping hours of audio for a server the
                                // reader has just disowned is keeping it for nothing.
                                books.filter { it.sourceType == AbsSync.SOURCE_ABS }
                                    .forEach { AbsDownloader.remove(context, library.library, it.uri) }
                                library.library.forgetSource(AbsSync.SOURCE_ABS)
                                preferences.serverUrl = ""
                                preferences.serverToken = ""
                                preferences.serverLibraryId = ""
                                serverStatus = context.getString(R.string.server_forgotten)
                                serverBusy = false
                            }
                        },
                    )
                }

                Screen.LibriVox -> {
                    val rows = remember(books, libriVoxOnPhone, libriVoxSizes, keepingNow, preferences.failedDownloads) {
                        books.filter { it.sourceType == LibriVox.SOURCE }
                            .sortedBy { it.shownTitle().lowercase() }
                            .map {
                                LibriVoxRow(
                                    id = it.uri,
                                    title = it.shownTitle(),
                                    author = it.shownAuthor(),
                                    size = libriVoxSizes[it.uri]?.asSize(context.resources),
                                    onPhone = it.uri in libriVoxOnPhone,
                                    keeping = keepingNow?.takeIf { k -> k.first == it.uri }?.second,
                                    failed = it.uri in preferences.failedDownloads,
                                )
                            }
                    }
                    LibriVoxScreen(
                        books = rows,
                        onBack = { screen = Screen.Settings },
                        onOpen = { row -> books.firstOrNull { it.uri == row.id }?.let(openBook) },
                        onDownload = { row -> books.firstOrNull { it.uri == row.id }?.let { keeping = it } },
                        onTakeOff = { takingOff = it },
                        onRemove = { removingLv = it },
                    )
                }

                is Screen.Nextcloud -> {
                    // Whether Home has an account for this app is asked again each time the screen opens.
                    LaunchedEffect(Unit) { askHome() }
                    // One job at a time on the network, shared with the Audiobookshelf screen.
                    val readFolder: suspend (NextcloudClient) -> Unit = { client ->
                        serverStatus = context.getString(R.string.nextcloud_reading)
                        val synced = NextcloudSync.sync(client, library.library)
                        client.userId?.let { preferences.nextcloudUserId = it }
                        serverStatus = when (synced) {
                            is AbsResult.Failure -> synced.message
                            is AbsResult.Success -> context.resources.getQuantityString(
                                R.plurals.nextcloud_books_in_folder, synced.value.read, synced.value.read,
                            )
                        }
                    }
                    // Home's account, taken or asked for again: the folder is checked, then read.
                    val connectHome: suspend () -> Unit = {
                        serverStatus = context.getString(R.string.nextcloud_reading)
                        val client = NextcloudClient(preferences.nextcloudAccount(), context.resources)
                        when (val found = client.check()) {
                            is AbsResult.Failure -> serverStatus = found.message
                            is AbsResult.Success -> {
                                client.userId?.let { preferences.nextcloudUserId = it }
                                readFolder(client)
                            }
                        }
                    }
                    NextcloudScreen(
                        address = preferences.nextcloudUrl,
                        login = preferences.nextcloudLogin,
                        folder = preferences.nextcloudFolder,
                        connected = preferences.hasNextcloud,
                        bookCount = books.count { it.sourceType == NextcloudSync.SOURCE_NC },
                        kept = keptBooks.filter { it.id.startsWith(NextcloudSync.SOURCE_NC + ":") },
                        isBusy = serverBusy,
                        status = serverStatus,
                        onBack = { screen = current.back },
                        onCancel = { serverJob?.cancel() },
                        onConnect = { entered ->
                            serverJob = scope.launch {
                              try {
                                serverBusy = true
                                serverStatus = context.getString(R.string.nextcloud_reading)
                                val account = NextcloudAccount(
                                    server = ServerAddress.withScheme(entered.address).trimEnd('/'),
                                    login = entered.login.trim(),
                                    password = entered.password,
                                    folder = entered.folder.trim().trim('/'),
                                )
                                val client = NextcloudClient(account, context.resources)
                                when (val found = client.check()) {
                                    is AbsResult.Failure -> serverStatus = found.message
                                    is AbsResult.Success -> {
                                        // Kept only once it has answered: a typing mistake is
                                        // not saved as the reader's Nextcloud.
                                        preferences.nextcloudUrl = account.server
                                        preferences.nextcloudLogin = account.login
                                        preferences.nextcloudPassword = account.password
                                        preferences.nextcloudFolder = account.folder
                                        client.userId?.let { preferences.nextcloudUserId = it }
                                        readFolder(client)
                                    }
                                }
                              } catch (e: kotlinx.coroutines.CancellationException) {
                                serverStatus = context.getString(R.string.server_stopped)
                                throw e
                              } finally {
                                serverBusy = false
                              }
                            }
                        },
                        onGiveBack = { givingBack = it },
                        onSyncNow = {
                            serverJob = scope.launch {
                              try {
                                serverBusy = true
                                if (preferences.usesHomeAccount) HomeLink.refresh(context)
                                if (preferences.nextcloudReady) {
                                    readFolder(NextcloudClient(preferences.nextcloudAccount(), context.resources))
                                }
                              } catch (e: kotlinx.coroutines.CancellationException) {
                                serverStatus = context.getString(R.string.server_stopped)
                                throw e
                              } finally {
                                serverBusy = false
                              }
                            }
                        },
                        onForget = {
                            scope.launch {
                                serverBusy = true
                                if (KeepService.now.value != null) {
                                    KeepService.stop(context)
                                    withTimeoutOrNull(10_000) { KeepService.now.first { it == null } }
                                }
                                books.filter { it.sourceType == NextcloudSync.SOURCE_NC }
                                    .forEach { AbsDownloader.remove(context, library.library, it.uri) }
                                library.library.forgetSource(NextcloudSync.SOURCE_NC)
                                HomeLink.stop(context)
                                preferences.nextcloudFolder = ""
                                serverStatus = context.getString(R.string.server_forgotten)
                                serverBusy = false
                            }
                        },
                        homeAvailable = homeAvailable,
                        fromHome = if (preferences.usesHomeAccount) {
                            FromHome(
                                user = preferences.nextcloudLogin,
                                server = HomeAccount.sameServer(preferences.nextcloudUrl).substringAfter("://"),
                                signedOut = !preferences.hasNextcloud,
                            )
                        } else {
                            null
                        },
                        onUseHome = { folder ->
                            serverJob = scope.launch {
                              try {
                                serverBusy = true
                                serverStatus = null
                                if (HomeLink.use(context) == null) {
                                    homeAvailable = false
                                    return@launch
                                }
                                preferences.nextcloudFolder = folder
                                connectHome()
                              } catch (e: kotlinx.coroutines.CancellationException) {
                                serverStatus = context.getString(R.string.server_stopped)
                                throw e
                              } finally {
                                serverBusy = false
                              }
                            }
                        },
                        onConnectHome = { folder ->
                            serverJob = scope.launch {
                              try {
                                serverBusy = true
                                serverStatus = null
                                HomeLink.refresh(context)
                                if (preferences.nextcloudReady) {
                                    preferences.nextcloudFolder = folder
                                    connectHome()
                                }
                              } catch (e: kotlinx.coroutines.CancellationException) {
                                serverStatus = context.getString(R.string.server_stopped)
                                throw e
                              } finally {
                                serverBusy = false
                              }
                            }
                        },
                        onStopHome = {
                            HomeLink.stop(context)
                            serverStatus = null
                            askHome()
                        },
                    )
                }

                Screen.Settings -> {
                    // The restore row is armed: the first press says what a second will do, and it
                    // stays armed until the next other touch, Back or leaving. Declared here, after
                    // the screen's own BackHandler, so Back disarms it before it closes Settings.
                    var restoreArmed by rememberArmedFlag()
                    // Read again whenever the app comes back, which is how the reader returns from
                    // turning the service on in Android's settings.
                    var lockScreenControlsOn by remember { mutableStateOf(LockScreenControls.isEnabled(context)) }
                    // Glance's row is for a reader who has Glance, or whose switch is still on.
                    var glanceHere by remember { mutableStateOf(context.packageManager.getLaunchIntentForPackage(GlanceProvider.READER) != null) }
                    // Asked for and still off on the way back: on Android 13+ that is restricted settings.
                    var lockScreenAsked by rememberSaveable { mutableStateOf(false) }
                    var restricted by remember { mutableStateOf(false) }
                    val settingsLifecycle = LocalLifecycleOwner.current
                    DisposableEffect(settingsLifecycle) {
                        val observer = LifecycleEventObserver { _, event ->
                            if (event == Lifecycle.Event.ON_RESUME) {
                                lockScreenControlsOn = LockScreenControls.isEnabled(context)
                                glanceHere = context.packageManager.getLaunchIntentForPackage(GlanceProvider.READER) != null
                                restricted = RestrictedSettings.blocked(context)
                            }
                        }
                        settingsLifecycle.lifecycle.addObserver(observer)
                        onDispose { settingsLifecycle.lifecycle.removeObserver(observer) }
                    }
                    SettingsScreen(
                        rows = buildList {
                            // How many folders, not a sentence about what the row is for: a row
                            // earns its second line by saying something that changes.
                            add(
                                SettingRow(
                                    key = "folders",
                                    title = stringResource(R.string.settings_folders),
                                    value = when (grants.size) {
                                        0 -> stringResource(R.string.settings_folders_none)
                                        else -> pluralStringResource(R.plurals.settings_folders_count, grants.size, grants.size)
                                    },
                                ),
                            )
                            // Under the folders, because it answers the same question: where the books
                            // come from. A reader without a server sees a row that says so and nothing
                            // more, which is cheaper than a screen they have to open to find out.
                            add(
                                SettingRow(
                                    key = "server",
                                    title = stringResource(R.string.settings_server),
                                    value = if (preferences.hasServer) {
                                        val onServer = books.count { it.sourceType == AbsSync.SOURCE_ABS }
                                        val here = books.count { it.sourceType == AbsSync.SOURCE_ABS && it.kept }
                                        stringResource(R.string.settings_server_kept, here, onServer)
                                    } else {
                                        stringResource(R.string.settings_server_none)
                                    },
                                ),
                            )
                            add(
                                SettingRow(
                                    key = "nextcloud",
                                    title = stringResource(R.string.settings_nextcloud),
                                    value = if (preferences.hasNextcloud) {
                                        val inFolder = books.count { it.sourceType == NextcloudSync.SOURCE_NC }
                                        val here = books.count { it.sourceType == NextcloudSync.SOURCE_NC && it.kept }
                                        stringResource(R.string.settings_server_kept, here, inFolder)
                                    } else {
                                        stringResource(R.string.settings_server_none)
                                    },
                                ),
                            )
                            // The third place books come from, and the only one that is a switch:
                            // there is nothing to sign in to. Its books have a row of their own
                            // under it while it is on.
                            add(
                                SettingRow(
                                    key = "librivox",
                                    title = stringResource(R.string.settings_librivox),
                                    value = stringResource(R.string.settings_librivox_note),
                                    toggle = preferences.libriVox,
                                ),
                            )
                            if (preferences.libriVox) {
                                val fromLv = books.count { it.sourceType == LibriVox.SOURCE }
                                add(
                                    SettingRow(
                                        key = "libriVoxBooks",
                                        title = stringResource(R.string.settings_librivox_books),
                                        value = if (fromLv == 0) {
                                            stringResource(R.string.settings_librivox_none)
                                        } else {
                                            stringResource(R.string.settings_server_kept, libriVoxOnPhone.size, fromLv)
                                        },
                                        beneath = true,
                                    ),
                                )
                            }
                            // Only where there is a card to choose, and only with a server to fetch
                            // from: it is a question about where fetched books go and nothing else.
                            if ((preferences.hasServer || preferences.hasNextcloud || preferences.libriVox) && AbsDownloader.card(context) != null) {
                                add(
                                    SettingRow(
                                        key = "keepon",
                                        title = stringResource(R.string.settings_keep_on),
                                        value = stringResource(
                                            if (preferences.keepOnCard) R.string.settings_keep_on_card
                                            else R.string.settings_keep_on_phone,
                                        ),
                                        beneath = true,
                                    ),
                                )
                            }
                            add(SettingRow("shelving", stringResource(R.string.settings_library_view), stringResource(preferences.shelving.labelRes)))
                            // Only while something is hidden: the way back for a book taken off the shelf
                            // with its files left alone.
                            if (preferences.hiddenBooks.isNotEmpty()) {
                                add(
                                    SettingRow(
                                        "unhide",
                                        stringResource(R.string.settings_unhide),
                                        pluralStringResource(R.plurals.settings_unhide_count, preferences.hiddenBooks.size, preferences.hiddenBooks.size),
                                    ),
                                )
                            }
                            add(SettingRow("skip", stringResource(R.string.settings_skip_amount), pluralStringResource(R.plurals.settings_seconds, preferences.skipSeconds, preferences.skipSeconds)))
                            add(SettingRow("rewind", stringResource(R.string.settings_auto_rewind), pluralStringResource(R.plurals.settings_seconds, preferences.autoRewindSeconds, preferences.autoRewindSeconds)))
                            add(SettingRow("sleep", stringResource(R.string.settings_sleep_duration), pluralStringResource(R.plurals.settings_minutes, preferences.sleepMinutes, preferences.sleepMinutes)))
                            // Under the duration, because it is the other half of the same thing:
                            // how long the timer runs, and how hard you have to shake to keep it
                            // running when it is about to stop on you and you are still awake.
                            add(SettingRow("shake", stringResource(R.string.settings_shake), stringResource(preferences.shake.labelRes)))
                            add(
                                SettingRow(
                                    key = "chime",
                                    title = stringResource(R.string.settings_sleep_chime),
                                    value = stringResource(R.string.settings_sleep_chime_note),
                                    toggle = preferences.sleepChime,
                                ),
                            )
                            if (DarkMode.ownSwitch(context)) add(
                                SettingRow(
                                    key = "dark",
                                    title = stringResource(R.string.settings_dark),
                                    value = stringResource(R.string.settings_dark_note),
                                    toggle = DarkMode.on,
                                ),
                            )
                            // Off until turned on in Android's own settings, the only place it can be;
                            // the row says which it is and goes there. Where the phone's lock screen
                            // has its own player for every app the strip never shows, so the row is
                            // left out, unless the service is still on and can be turned off there.
                            if (!SystemLockPlayer.present() || lockScreenControlsOn) add(
                                SettingRow(
                                    key = "lockscreen",
                                    title = stringResource(R.string.settings_lockscreen_controls),
                                    value = stringResource(
                                        when {
                                            SystemLockPlayer.present() -> R.string.settings_lockscreen_controls_system
                                            lockScreenControlsOn -> R.string.settings_lockscreen_controls_on
                                            else -> R.string.settings_lockscreen_controls_off
                                        },
                                    ),
                                    restricted = lockScreenAsked && !lockScreenControlsOn && restricted,
                                ),
                            )
                            // Beside the controls, because it is the other thing this app puts on
                            // the lock screen - and unlike them it is this app's to switch.
                            if (glanceHere || preferences.readingOnLockScreen) add(
                                SettingRow(
                                    key = "glance",
                                    title = stringResource(R.string.settings_reading_on_lock_screen),
                                    value = null,
                                    toggle = preferences.readingOnLockScreen,
                                ),
                            )
                            // Last, with the two hours it governs. It is the one setting here that
                            // is a standing arrangement rather than a value, and it brings rows of
                            // its own, so it does not belong in the middle of a list of numbers.
                            add(
                                SettingRow(
                                    key = "autosleep",
                                    title = stringResource(R.string.settings_auto_sleep),
                                    value = null,
                                    toggle = preferences.autoSleep,
                                ),
                            )
                            // The hours only exist while the window does. Two rows saying when something
                            // that is switched off starts and ends are two rows of nothing.
                            if (preferences.autoSleep) {
                                // One line, two columns, indented under the switch that governs them:
                                // a start and an end are read together, and they exist only while it is on.
                                add(
                                    SettingRow(
                                        key = "autosleepstart",
                                        title = stringResource(R.string.settings_starts_at),
                                        value = clock(preferences.autoSleepStart),
                                        beside = SettingRow(
                                            key = "autosleepend",
                                            title = stringResource(R.string.settings_ends_at),
                                            value = clock(preferences.autoSleepEnd),
                                        ),
                                        beneath = true,
                                    )
                                )
                            }
                            add(SettingRow("saveplaces", stringResource(R.string.settings_save_places), stringResource(R.string.settings_save_places_note)))
                            add(
                                SettingRow(
                                    "restoreplaces",
                                    stringResource(R.string.settings_restore_places),
                                    stringResource(if (restoreArmed) R.string.settings_restore_places_armed else R.string.settings_restore_places_note),
                                ),
                            )
                        },
                        onClose = { screen = Screen.Library },
                        onAbout = { showAbout = true },
                        onRowClick = { row ->
                            when (row.key) {
                                "folders" -> screen = Screen.Folders
                                // What one screen last said is not news on the other.
                                "server" -> { if (!serverBusy) serverStatus = null; screen = Screen.Server() }
                                "nextcloud" -> { if (!serverBusy) serverStatus = null; screen = Screen.Nextcloud() }
                                "librivox" -> preferences.libriVox = !preferences.libriVox
                                "libriVoxBooks" -> screen = Screen.LibriVox
                                "shelving" -> editing = Editing.Shelving
                                "unhide" -> {
                                    preferences.hiddenBooks = emptySet()
                                    scanning = true
                                }
                                "skip" -> editing = Editing.Skip
                                "rewind" -> editing = Editing.AutoRewind
                                "sleep" -> editing = Editing.Sleep
                                // A switch is its own dialog: there is one other value and no question
                                // worth asking about it.
                                "autosleep" -> preferences.autoSleep = !preferences.autoSleep
                                "chime" -> preferences.sleepChime = !preferences.sleepChime
                                "keepon" -> preferences.keepOnCard = !preferences.keepOnCard
                                "glance" -> {
                                    preferences.readingOnLockScreen = !preferences.readingOnLockScreen
                                    GlanceProvider.changed(context)
                                }
                                "autosleepstart" -> editing = Editing.AutoSleepStart
                                "autosleepend" -> editing = Editing.AutoSleepEnd
                                "shake" -> editing = Editing.Shake
                                "dark" -> DarkMode.set(context, !DarkMode.on)
                                "saveplaces" -> runCatching { savePlaces.launch("audio-reader-places-${java.time.LocalDate.now()}.json") }
                                "restoreplaces" -> if (!restoreArmed) {
                                    restoreArmed = true
                                } else {
                                    restoreArmed = false
                                    runCatching { restorePlaces.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }
                                }
                                "lockscreen" -> {
                                    lockScreenAsked = true
                                    runCatching {
                                        context.startActivity(
                                            Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                        )
                                    }
                                }
                            }
                        },
                    )
                }
            }
        }
        val fetching = keepingState
        when {
            fetching != null -> DownloadBar(
                text = stringResource(R.string.download_bar, fetching.title),
                progress = if (fetching.total > 0) {
                    stringResource(R.string.download_bar_progress, fetching.done, fetching.total)
                } else {
                    null
                },
                onClick = { stoppingDownload = true },
            )
            downloadSaid != null -> DownloadBar(text = downloadSaid.orEmpty(), progress = null, onClick = null)
        }
    }

    // Android 13 and later: asked once, the first time a book is kept, so the download's
    // notification can show. The download goes ahead whatever the answer.
    val askNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    // A book on the server is a book you can have, not a book you have. Asking first is worth it
    // for the size of the thing: this is hours of audio over a home network, and a reader who
    // meant to press the book below it should not discover that in a hundred megabytes.
    keeping?.let { book ->
        ConfirmDialog(
            title = if (book.sourceType == LibriVox.SOURCE && book.durationMs > 0) {
                stringResource(
                    R.string.librivox_keep_title,
                    book.shownTitle(),
                    LibriVox.estimatedBytes(book.durationMs).asSize(context.resources),
                )
            } else {
                stringResource(R.string.library_keep_title, book.shownTitle())
            },
            action = stringResource(R.string.library_keep_action),
            onDismiss = { keeping = null },
            onConfirm = {
                keeping = null
                // Handed to a service rather than done here, so it carries on with the screen
                // off or the app closed. The shelf hears back through [KeepService].
                KeepService.keep(context, book.uri, book.shownTitle())
                if (NotificationAsk.shouldAsk(context)) {
                    NotificationAsk.asked(context)
                    runCatching { askNotifications.launch(android.Manifest.permission.POST_NOTIFICATIONS) }
                }
            },
        )
    }

    if (stoppingDownload) {
        val fetching = keepingState
        if (fetching == null) {
            // Finished while the question was being read: there is nothing left to stop.
            stoppingDownload = false
        } else {
            ConfirmDialog(
                title = stringResource(R.string.download_stop_title, fetching.title),
                action = stringResource(R.string.keep_stop),
                onDismiss = { stoppingDownload = false },
                onConfirm = {
                    stoppingDownload = false
                    KeepService.stop(context)
                },
            )
        }
    }

    // Asked, the same way removing a bookmark is. What it costs to undo is minutes of wifi, and
    // the reader's place in the book is not at stake either way -- that stays whether the audio
    // is here or not, which is worth saying on the dialog rather than leaving them to wonder.
    noting?.let { place ->
        val done = {
            noting = null
            if (place.resume) controller?.play()
        }
        NoteDialog(
            title = stringResource(R.string.note_title, place.positionMs.asClock()),
            note = place.note,
            onSave = { text ->
                scope.launch {
                    if (place.markId != null) library.noteBookmark(place.markId, text)
                    else library.addBookmark(place.bookUri, place.chapterUri, place.positionMs, automatic = false, note = text)
                }
                if (place.markId == null) announcement = context.getString(R.string.note_kept)
                done()
            },
            onCancel = { done() },
        )
    }

    notice?.let { NoticeDialog(text = it, onDismiss = { notice = null }) }

    givingBack?.let { book ->
        ConfirmDialog(
            title = stringResource(R.string.server_give_back_title, book.title),
            action = stringResource(R.string.server_give_back_action),
            onDismiss = { givingBack = null },
            onConfirm = {
                givingBack = null
                scope.launch {
                    // A book taken off the phone stops being the one in the player, rather than
                    // staying on the strip with nothing behind it to play.
                    if (playing?.uri == book.id) {
                        controller?.stop()
                        controller?.clearMediaItems()
                        playing = null
                        chapters = emptyList()
                        marks = emptyList()
                    }
                    AbsDownloader.remove(context, library.library, book.id)
                    // The row it was on goes; what it was taking up goes with it.
                    keptSizes = keptSizes - book.id
                }
            },
        )
    }

    // A LibriVox book off the phone goes back to playing from the internet, from the same place.
    // The player is left alone unless it is this book, which is put down so it does not go on
    // reading files that are no longer there.
    takingOff?.let { row ->
        ConfirmDialog(
            title = stringResource(R.string.librivox_take_off_title, row.title),
            action = stringResource(R.string.librivox_take_off_action),
            onDismiss = { takingOff = null },
            onConfirm = {
                takingOff = null
                scope.launch {
                    if (playing?.uri == row.id) {
                        controller?.stop()
                        controller?.clearMediaItems()
                        playing = null
                        chapters = emptyList()
                        marks = emptyList()
                    }
                    AbsDownloader.remove(context, library.library, row.id)
                }
            },
        )
    }

    // Out of the library altogether, with the place and the bookmarks: asked first, because
    // those cannot be fetched again.
    removingLv?.let { row ->
        ConfirmDialog(
            title = stringResource(
                if (row.onPhone) R.string.librivox_remove_downloaded_title else R.string.librivox_remove_title,
                row.title,
            ),
            action = stringResource(R.string.librivox_remove_action),
            onDismiss = { removingLv = null },
            onConfirm = {
                removingLv = null
                scope.launch {
                    if (playing?.uri == row.id) {
                        controller?.stop()
                        controller?.clearMediaItems()
                        playing = null
                        chapters = emptyList()
                        marks = emptyList()
                    }
                    AbsDownloader.remove(context, library.library, row.id)
                    library.library.forgetBook(row.id)
                }
            },
        )
    }

    // What a folder holds cannot be worked out from the folder: a shelf of books that each arrived
    // as one file looks exactly like one book in chapters. So it is asked, once, and can be
    // answered again from the row.
    asking?.let { folder ->
        // What they have said, or failing that what the scan made of it. A folder of one-file
        // books and a book of numbered files are the same shape, so this is a suggestion and not
        // an answer -- which is the whole reason for asking.
        val shown = preferences.reading(folder.toString())
            ?: when (shapes[folder.toString()]) {
                TreeShape.BooksInFolders -> Reading.Books
                TreeShape.SingleBook -> Reading.OneBook
                else -> Reading.Authors
            }
        ChoiceDialog(
            title = stringResource(R.string.folders_holds_title),
            options = Reading.entries,
            chosen = shown,
            label = { context.getString(it.labelRes) },
            onDismiss = {
                // Closing the question answers it. The dialog opens with an option already
                // filled in, and a reader who presses OK on it has said that is the answer --
                // leaving it unstored would show them one reading and then apply another.
                preferences.setReading(folder.toString(), shown)
                asking = null
                scanning = true
            },
            onChoose = { preferences.setReading(folder.toString(), it) },
        )
    }

    if (showAbout) {
        AboutDialog(
            version = BuildConfig.VERSION_NAME,
            onDismiss = { showAbout = false },
        )
    }

    val close = { editing = null }
    when (editing) {
        null -> Unit
        Editing.Shelving -> ChoiceDialog(
            title = stringResource(R.string.settings_library_view),
            options = Shelving.entries,
            chosen = preferences.shelving,
            label = { context.getString(it.labelRes) },
            onDismiss = close,
            onChoose = { preferences.shelving = it },
        )
        Editing.Shake -> ChoiceDialog(
            title = stringResource(R.string.settings_shake),
            options = Shake.entries,
            chosen = preferences.shake,
            label = { context.getString(it.labelRes) },
            onDismiss = close,
            onChoose = { preferences.shake = it },
        )
        Editing.Skip -> StepperDialog(
            title = stringResource(R.string.settings_skip_amount),
            initial = preferences.skipSeconds,
            range = 5..300 step 5,
            label = { context.resources.getQuantityString(R.plurals.settings_seconds, it, it) },
            onDismiss = close,
            onSet = { preferences.skipSeconds = it },
        )
        Editing.AutoRewind -> StepperDialog(
            title = stringResource(R.string.settings_auto_rewind),
            initial = preferences.autoRewindSeconds,
            range = 0..30 step 1,
            label = { context.resources.getQuantityString(R.plurals.settings_seconds, it, it) },
            onDismiss = close,
            onSet = { preferences.autoRewindSeconds = it },
        )
        Editing.Speed -> StepperDialog(
            title = stringResource(R.string.settings_playback_speed),
            initial = preferences.speedTenths,
            range = 5..30 step 1,
            label = { context.getString(R.string.settings_speed_value, it / 10, it % 10) },
            live = true,
            onDismiss = close,
            onSet = {
                preferences.speedTenths = it
                controller?.setPlaybackSpeed(it / 10f)
            },
        )
        Editing.Sleep -> StepperDialog(
            title = stringResource(R.string.settings_sleep_duration),
            initial = preferences.sleepMinutes,
            range = 5..120 step 5,
            label = { context.resources.getQuantityString(R.plurals.settings_minutes, it, it) },
            onDismiss = close,
            onSet = { preferences.sleepMinutes = it },
        )
        // Half hours, because that is how bedtimes are said. Every minute of the day would be
        // forty-eight times the presses to say the same thing.
        Editing.AutoSleepStart -> StepperDialog(
            title = stringResource(R.string.settings_starts_at),
            initial = preferences.autoSleepStart,
            range = 0..(23 * 60 + 30) step 30,
            label = { clock(it) },
            onDismiss = close,
            onSet = { preferences.autoSleepStart = it },
        )
        Editing.AutoSleepEnd -> StepperDialog(
            title = stringResource(R.string.settings_ends_at),
            initial = preferences.autoSleepEnd,
            range = 0..(23 * 60 + 30) step 30,
            label = { clock(it) },
            onDismiss = close,
            onSet = { preferences.autoSleepEnd = it },
        )
    }
}

/**
 * Every name a book can be matched to a copy of itself by: its tag title, its folder's name,
 * and what it shows, each with and without a number in front. A card copied from a server keeps
 * the server's folder names, so a book on both is the same folder under the same name even when
 * the server's librarian has typed a tidier title than the folder carries.
 */
private fun BookEntity.sameBookKeys(): Set<String> {
    // "Basil Moor - The Marsh Book": a folder often carries the author in front, and a server
    // reads that as author and title and keeps only the title.
    val byline = shownAuthor()?.let { Sameness.key(it) }?.takeIf { it.isNotBlank() }
    return listOfNotNull(tagTitle, name, shownTitle())
        .map { Sameness.key(it) }
        .flatMap { listOf(it, it.replace(LEADING_NUMBER, "")) }
        .flatMap { key ->
            val sansByline = byline?.let { key.removePrefix("$it - ").removePrefix("$it-").trim() }
            listOfNotNull(key, sansByline)
        }
        .filter { it.isNotBlank() }
        .toSet()
}

/** The name of the folder a book sits in, as the card and the server both have it. */
private fun BookEntity.folderKey(): String = Sameness.key(name)

/**
 * The books with each author's folder named once, the way [Sameness.folderHeading] chooses: the
 * folder's own name, which is who the reader filed there, with capitals lent by a tag only where
 * the tag spells that same name. Folders spelled alike ("Basil Moor", "basil moor ") count as
 * one folder. Only the name shown changes; nothing is written back.
 */
private fun List<BookEntity>.namedByFolder(): List<BookEntity> {
    val filed = filter { it.sourceType == SOURCE_LOCAL && it.author != null }
    if (filed.isEmpty()) return this
    val names = filed.groupBy { Sameness.key(it.author!!) }
        .mapValues { (_, inFolder) -> Sameness.folderHeading(inFolder.map { it.author!! }, inFolder.map { it.tagAuthor }) }
    return map { book ->
        val folder = book.author
        if (book.sourceType == SOURCE_LOCAL && folder != null) book.copy(author = names[Sameness.key(folder)] ?: folder) else book
    }
}

/**
 * The name of the shelf for books that cannot answer.
 *
 * Named after what is missing rather than after a person, because that is all the files say.
 * Status always answers -- a book has either been started or it has not -- so its heading is
 * there for the compiler and nothing else.
 */
private fun Shelving.unnamed(resources: Resources): String = when (this) {
    Shelving.Author -> resources.getString(R.string.library_no_author)
    Shelving.Genre -> resources.getString(R.string.library_no_genre)
    Shelving.Status -> resources.getString(R.string.library_no_status)
}

/**
 * The key for that shelf, which is not a name anyone could have.
 *
 * A plain heading string would be a real author on the day somebody tags a book "No author".
 */
private const val UNNAMED = "\u0000unnamed"

/**
 * The shelves' headings: one per name however the files spell it -- see [Sameness.headings]. The
 * card's spelling is preferred, being the one the reader filed.
 */
private fun List<BookEntity>.shelfHeadings(shelving: Shelving): List<String> =
    Sameness.headings(mapNotNull { book -> book.shelf(shelving)?.let { Sameness.Spelling(it, book.sourceType == SOURCE_LOCAL) } })
        .let { headings ->
            // Names by the alphabet; the status shelves in their own order, finished last.
            if (shelving == Shelving.Status) headings.sortedBy { STATUS_KEYS.values.indexOf(it) }
            else headings.sortedWith(String.CASE_INSENSITIVE_ORDER)
        }

/** Whether a book sits on the shelf headed [name], matched the way the headings were made. */
private fun BookEntity.isOnShelf(name: String, shelving: Shelving): Boolean =
    shelf(shelving)?.let { Sameness.key(it) == Sameness.key(name) } == true

/**
 * The library with each book once: copies of one book -- one title by one author at one length --
 * folded into the copy most worth showing, which is the one on the phone, then the one being read,
 * then the card's. Nothing is deleted; the copies stay behind the row, and go with it if it is
 * removed.
 */
private fun List<BookEntity>.oneOfEach(): List<List<BookEntity>> =
    Sameness.copies(
        this,
        title = { it.shownTitle() },
        author = { it.shownAuthor() },
        lengthMs = { it.durationMs },
        toleranceMs = SAME_BOOK_MS,
        prefer = compareByDescending<BookEntity> { it.kept }
            .thenByDescending { it.lastPlayedAt ?: Long.MIN_VALUE }
            .thenByDescending { it.sourceType == SOURCE_LOCAL }
            .thenBy { it.uri },
    )

/**
 * The shelves' scroll places across a configuration change or the process being put down: each
 * shelf's key, then the first row on screen and how far it was scrolled past, which is what a
 * [LazyListState] is made from.
 */
private val shelfListsSaver = listSaver<MutableMap<String, LazyListState>, Any>(
    save = { lists ->
        lists.flatMap { (key, state) -> listOf(key, state.firstVisibleItemIndex, state.firstVisibleItemScrollOffset) }
    },
    restore = { saved ->
        saved.chunked(3).associate { (key, index, offset) -> key as String to LazyListState(index as Int, offset as Int) }
            .toMutableMap()
    },
)

/** How many books Recent lists: a few screens' worth, the books a reader is plausibly between. */
private const val RECENT_COUNT = 20

/** The catalogue reading that records each server book's folder -- see [Preferences.serverPass]. */
private const val SERVER_PASS = 2

/**
 * The library as the screens read it, made once from what the database holds.
 *
 * [books] is every book with each author folder named once -- see [namedByFolder]. The shelves
 * show everything on the card, and from a server only what is not already here -- see
 * [withoutServerCopiesOfWhatIsHere] -- with copies of one recording folded into one row; the
 * unfiltered list stays for the places that count what the *server* holds. A file opened from
 * another app is a book too, but not one on a shelf: see [OpenedBook]. [recentBooks] is every
 * book that has been played and is still here to play, the last one first; an opened file
 * counts, since it was read and this is the way back to it.
 */
private class Shelves(
    val books: List<BookEntity>,
    val byUri: Map<String, BookEntity>,
    val shelvedCopies: List<List<BookEntity>>,
    val shelvedBooks: List<BookEntity>,
    /** Every copy behind a row, by the row's book: removing the row removes all of them. */
    val copiesOf: Map<String, List<BookEntity>>,
    val recentBooks: List<BookEntity>,
) {
    companion object {
        val EMPTY = of(emptyList())

        fun of(stored: List<BookEntity>): Shelves {
            val books = stored.namedByFolder()
            val shelvedCopies = books.filter { it.sourceType != SOURCE_OPENED }
                .withoutServerCopiesOfWhatIsHere().oneOfEach()
            return Shelves(
                books = books,
                byUri = books.associateBy { it.uri },
                shelvedCopies = shelvedCopies,
                shelvedBooks = shelvedCopies.map { it.first() },
                copiesOf = shelvedCopies.associate { it.first().uri to it.drop(1) },
                recentBooks = books.filter { it.lastPlayedAt != null && it.kept }
                    .withoutServerCopiesOfWhatIsHere()
                    .oneOfEach().map { it.first() }
                    .sortedByDescending { it.lastPlayedAt }
                    .take(RECENT_COUNT),
            )
        }
    }
}

/**
 * Which shelf a book belongs on, which depends on what the reader asked to see.
 *
 * This is the shelf's key, not what the reader sees: [shown] words it. For an author or a genre
 * the two are the same thing, a name out of the files.
 */
private fun BookEntity.shelf(shelving: Shelving): String? = when (shelving) {
    Shelving.Author -> shownAuthor()
    Shelving.Genre -> genre
    Shelving.Status -> STATUS_KEYS.getValue(Progress.status(lastPlayedAt != null, durationMs, progressMs))
}

/**
 * The keys of the status shelves. English only because they always were; they are compared,
 * never shown, and [shown] gives the heading in the reader's language.
 */
private const val NOT_STARTED = "Not started"
private const val STARTED = "Started"
private const val FINISHED = "Finished"

/** Each standing's shelf, in the order the shelves are listed. */
private val STATUS_KEYS = linkedMapOf(
    Progress.Status.NotStarted to NOT_STARTED,
    Progress.Status.Started to STARTED,
    Progress.Status.Finished to FINISHED,
)

/** The heading for a shelf whose key is [key]. A name out of the files is shown as it is. */
private fun Shelving.shown(key: String, resources: Resources): String = when {
    this == Shelving.Status && key == NOT_STARTED -> resources.getString(R.string.library_not_started)
    this == Shelving.Status && key == STARTED -> resources.getString(R.string.library_started)
    this == Shelving.Status && key == FINISHED -> resources.getString(R.string.library_finished)
    else -> key
}

/** One part of a book: a file of its own, or a marked place inside a longer one. */
private data class Part(val title: String, val chapterUri: String, val startMs: Long)

private fun partsOf(chapters: List<ChapterEntity>, marks: List<MarkEntity>): List<Part> =
    if (marks.isNotEmpty()) {
        marks.map { Part(it.title, it.chapterUri, it.startMs) }
    } else {
        chapters.map { Part(it.name.withoutExtension(), it.uri, 0L) }
    }

/**
 * A note being written. [markId] is null for one at a place not marked yet, which is marked when
 * the note is saved; [resume] is whether the book was playing and goes on when the box closes.
 */
private data class Noting(
    val markId: Long?,
    val bookUri: String,
    val chapterUri: String,
    val positionMs: Long,
    val note: String,
    val resume: Boolean,
)

/**
 * Far enough into a part that "previous" means the start of this one rather than the last one.
 */
private const val RESTART_MS = 3_000L

/**
 * A size the way a phone's own storage screen writes one: powers of a thousand, and no more
 * precision than the decision needs.
 */
private fun Long.asSize(resources: Resources): String = when {
    this >= 1_000_000_000L -> resources.getString(R.string.server_size_gb, this / 1_000_000_000.0)
    this >= 1_000_000L -> resources.getString(R.string.server_size_mb, this / 1_000_000)
    this > 0L -> resources.getString(R.string.server_size_kb, this / 1_000)
    // A book whose files have gone from under it. The row still has a name and a way out.
    else -> resources.getString(R.string.server_nothing_on_disk)
}

/**
 * How far apart two measurements of the same recording may sit and still be the same recording.
 *
 * The server reads a file's length with one tool and this phone reads it with another, so each
 * file can come back a few hundredths of a second apart -- and a book is often a hundred files or
 * more, so the gap adds up to seconds. Thirty seconds covers several hundred files, and is still
 * far narrower than the minutes between two readings of one book.
 */
private const val SAME_BOOK_MS = 30_000L

/**
 * Everything on the card, and from a server only what is not already here.
 *
 * A card and a server often hold the same library -- one is usually a copy of the other -- and
 * when they do, every book was listed twice: once to play and once to fetch, the same title
 * above the same length. A book you already have is not a book to fetch, which is the whole of
 * what the server support claims, so the copy that would have to be downloaded is the one that
 * goes.
 *
 * Matched on title *and* length together, because either alone is not enough: a library can hold
 * two recordings of one book by different readers, and they differ in length. Two different books
 * agreeing on both, to the second, is not a thing that happens.
 *
 * Two books deliberately survive this. A book whose length is not yet known matches nothing and
 * stays -- the card's lengths are read in the background, so the pairing simply arrives a moment
 * later. And a book already **kept** stays whatever else is true: hiding it would leave hours of
 * audio on the phone that nothing on screen could reach or give back.
 */
private fun List<BookEntity>.withoutServerCopiesOfWhatIsHere(): List<BookEntity> {
    // Every card book under every name it answers to -- see [sameBookKeys]. A server book
    // whose title matched nothing on the card still matched its folder: "The Marsh Book" on
    // the server was "01 The Marsh Book" on the card, and was listed twice for it.
    val here = HashMap<String, MutableList<BookEntity>>()
    // The card's folders by name and by author: a card copied from a server holds the server's
    // folder under the server's author, and two folders of the same name under the same author
    // are one folder, however the two sides measured its length. Lengths are the tie-breaker
    // for titles, where two readings of one book really can share a name; a folder is a place.
    val folders = HashSet<Pair<String, String>>()
    for (book in this) {
        if (book.sourceType != SOURCE_LOCAL) continue
        folders += book.folderKey() to Sameness.key(book.shownAuthor().orEmpty())
        if (book.durationMs <= 0) continue
        for (key in book.sameBookKeys()) here.getOrPut(key) { mutableListOf() } += book
    }
    if (here.isEmpty() && folders.isEmpty()) return this
    return filterNot { book ->
        book.sourceType != SOURCE_LOCAL &&
            !book.kept &&
            (
                (book.folderKey() to Sameness.key(book.shownAuthor().orEmpty())) in folders ||
                    book.durationMs > 0 &&
                    book.sameBookKeys().any { key ->
                        here[key]?.any { abs(it.durationMs - book.durationMs) <= SAME_BOOK_MS } == true
                    }
                )
    }
}

/** A chapter is named by its file, and the extension is not part of the name to a reader. */
private fun String.withoutExtension(): String = substringBeforeLast('.')


private fun BookEntity.toRow(resources: Resources, keepingNow: String? = null, failed: Boolean = false) = BookRow(
    id = uri,
    title = shownTitle(),
    author = shownAuthor(),
    duration = durationMs.takeIf { it > 0 }?.asClock(),
    // Only once the reader has actually started it. A row of zeroes against every book they have
    // not opened yet says nothing and reads as clutter.
    percent = if (isFinished()) {
        resources.getString(R.string.library_finished)
    } else if (lastPlayedAt != null && durationMs > 0) {
        resources.getString(R.string.library_percent, (progressMs * 100 / durationMs).coerceIn(0, 99))
    } else {
        null
    },
    removable = kept && sourceType != SOURCE_OPENED,
    fromServer = isServerSource(sourceType),
    state = when {
        kept -> null
        keepingNow != null -> keepingNow
        failed -> resources.getString(R.string.library_download_failed)
        else -> resources.getString(R.string.library_not_on_phone)
    },
)

/**
 * Reads a whole catalogue, saying where it has got to.
 *
 * One request per book is the api's shape, so this is a minute rather than a moment on a library
 * of any size, and a screen that said nothing for a minute would read as a screen that had hung.
 */
private suspend fun syncServer(
    context: android.content.Context,
    client: AbsClient,
    libraryId: String,
    dao: com.wanderwildwood.mimidoku.data.LibraryDao,
    onProgress: (String) -> Unit,
): String = when (
    val synced = AbsSync.sync(client, libraryId, dao, context) { done, total ->
        onProgress(context.resources.getString(R.string.server_reading_catalogue, done, total))
    }
) {
    is AbsResult.Failure -> synced.message
    is AbsResult.Success -> when {
        synced.value.listed == 0 -> context.resources.getString(R.string.server_library_empty)
        synced.value.read < synced.value.listed ->
            context.resources.getString(R.string.server_synced_some, synced.value.read, synced.value.listed)
        else -> context.resources.getQuantityString(R.plurals.server_synced_books, synced.value.read, synced.value.read)
    }
}

/** Whether the player is holding exactly this book's chapters, in this order. */
private fun MediaController.holds(chapters: List<ChapterEntity>): Boolean =
    chapters.isNotEmpty() && mediaItemCount == chapters.size &&
        chapters.indices.all { getMediaItemAt(it).mediaId == chapters[it].uri }

/**
 * Whether opening a book the player already holds carries on from where the player is, rather
 * than loading the book again. Not once it has ended or failed; an idle player (stopped from a
 * headset or the system) still carries on, once it is prepared again.
 */
internal fun carriesOnInPlace(holdsBook: Boolean, playbackState: Int, failed: Boolean): Boolean =
    holdsBook && playbackState != Player.STATE_ENDED && !failed

private suspend fun MediaController.play(
    context: android.content.Context,
    chapters: List<ChapterEntity>,
    book: BookEntity,
) {
    load(context, chapters, book)
    playWhenReady = true
}

/**
 * Hands the player a book and leaves it standing there.
 *
 * Until this has happened the player holds nothing, and everything on the playback screen that
 * moves through a book — the bar, the two skips, the chapter list — is asking an empty player to
 * move and being answered with nothing, over a screen that reads 0:00:00 of 0:00:00 because that
 * is all an empty player can say. Loading the book without starting it makes the screen true and
 * the controls work; pressing play stays the reader's to do.
 */
private suspend fun MediaController.load(
    context: android.content.Context,
    chapters: List<ChapterEntity>,
    book: BookEntity,
) {
    // Only the artwork is set here. Everything else the notification shows - the title, the
    // author - is read out of the file itself, and a field set on the item would override it.
    val cover = CoverArt.mark(context)
    setMediaItems(chapters.map { it.toMediaItem(cover) })
    // Pick up where the reader left off, if they have been here before.
    // A finished book begins again from the top rather than being offered at its last second.
    val resumeAt = chapters.indexOfFirst { it.uri == book.currentChapterUri }
    if (resumeAt >= 0 && !book.isFinished()) seekTo(resumeAt, book.positionMs)
    prepare()
}

/**
 * One chapter as the player holds it. The id is what the chapter is and the uri is where its
 * audio sits, and they are only the same thing for a file on the card. Everything that remembers
 * a place -- the position writer, the sleep timer, a bookmark -- reads the id.
 */
private fun ChapterEntity.toMediaItem(cover: ByteArray?): MediaItem =
    MediaItem.Builder()
        .setMediaId(uri)
        .setUri(audioUri)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setArtworkData(cover, MediaMetadata.PICTURE_TYPE_FRONT_COVER)
                .build()
        )
        .build()

/**
 * A LibriVox book downloaded while the player holds it still has the addresses it streamed from,
 * and with the wifi off it stops at the next chapter it had not fetched (seen on the test
 * Kompakt, 12-19). So once the whole book is on the phone the player is handed the files, at the
 * same chapter and the same millisecond, playing or not as it was. Handed over whole rather than
 * one chapter at a time: replacing items one by one through the controller left the player
 * holding a single chapter (test Kompakt, 12-19).
 */
private suspend fun MediaController.takeFiles(context: android.content.Context, chapters: List<ChapterEntity>) {
    if (!holds(chapters) || playerError != null) return
    val cover = CoverArt.mark(context)
    val index = currentMediaItemIndex.coerceIn(chapters.indices)
    val at = currentPosition.coerceAtLeast(0L)
    val wasPlaying = playWhenReady
    setMediaItems(chapters.map { it.toMediaItem(cover) }, index, at)
    prepare()
    playWhenReady = wasPlaying
}

/** Long enough to read a three-word sentence, short enough not to become part of the screen. */

/** The sleep timer is shown the way a kitchen timer is: minutes and seconds, never hours. */
private fun Long.asMinutes(): String {
    val total = (this / 1000).coerceAtLeast(0)
    return "${total / 60}:${(total % 60).toString().padStart(2, '0')}"
}

/** Minutes since midnight as a moment today, which is all a time formatter will take. */
private fun dayAt(minutesOfDay: Int): Date = Calendar.getInstance().apply {
    set(Calendar.HOUR_OF_DAY, minutesOfDay / 60)
    set(Calendar.MINUTE, minutesOfDay % 60)
}.time

/** Named commands the service understands but a MediaController has no vocabulary for. */
private fun MediaController.ask(action: String, on: Boolean) {
    sendCustomCommand(SessionCommand(action, Bundle.EMPTY), Bundle().apply { putBoolean(PlaybackService.ON, on) })
}

/** Hours only when there are hours, because most chapters do not have any. */
/** The strip's reading off the player: hours and minutes left, never seconds. */
private fun Long.asMinutesLeft(resources: Resources): String {
    val minutes = Progress.minutesLeft(this)
    return if (minutes >= 60) {
        resources.getString(R.string.now_playing_hours, minutes / 60, minutes % 60)
    } else {
        resources.getString(R.string.now_playing_minutes, minutes)
    }
}

/** Whether the reader has been through the whole book: its last few seconds count as the end. */
private fun BookEntity.isFinished(): Boolean = Progress.isFinished(durationMs, progressMs)

private fun Long.asClock(): String {
    if (this <= 0) return "0:00"
    val totalSeconds = this / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        "$hours:${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
    } else {
        "$minutes:${seconds.toString().padStart(2, '0')}"
    }
}
