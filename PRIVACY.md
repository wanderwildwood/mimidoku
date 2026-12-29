# Privacy

Last updated 29 December 2026.

Audio Reader plays audiobooks that are on your phone. It talks to nothing on the internet
and to no one at all, unless you give it the address of your own audiobook server or your
Nextcloud, or turn on LibriVox — and then it talks only to those.

This file describes what is true of the code in this repository *today*. When that changes,
this file changes in the same commit as the code that changed it.

## The library

You choose a folder. The app reads it through Android's storage access framework, which
means it is given a handle to that one folder and nothing else — not your photos, not your
downloads, not the rest of the card. The library needs no "read all files" permission, and the
app does not look outside what you handed it. (The one exception is a book another app hands
over by its file path; see the permissions below.)

What it keeps from that folder is a list: book names, author names, chapter names, file
sizes, durations, where you are in each one, and
your bookmarks with the names and notes you give them. That list lives in a database that is
app-private, which means other apps cannot read it and uninstalling takes it away.

Nothing is copied. The audio stays where you put it. The app asks to read the folder, not to
write to it, and it never changes, moves or deletes anything in it. It writes two kinds of file, only
when you ask and where you choose: a copy of your places and bookmarks (below), and with **Save notes
as Markdown**, on a book's bookmarks page, that book's title, author, bookmarks and notes as plain
text. Once saved, such a file is yours, and other apps that can read that folder can read it.

The app has no microphone. If you speak a note, your keyboard does the listening, under its own
privacy policy; the app receives the words as if they were typed.

A book opened from another app ("Open with" in a file manager) comes with that app's permission
to read that one file. Only a file handed over by its path rather than shared needs more: then
the app asks for access to audio files, at that moment and for that reason, and you can say no.
The book is remembered by that address, with your place in it, like any other.

## The lock screen

With Glance installed, the title of the book playing or paused, its chapter or time left, and
whether it is paused, are handed to Glance - and only to Glance - to draw on the lock screen,
where anyone holding the phone can read them. This is off until you switch it on, under
Settings → **Show the book being read in Glance**, and that switch turns it off again.

## Android backup

Nothing of this app goes into Android's own backup (to your Google account) or a phone-to-phone
transfer (`allowBackup="false"`, and data-extraction rules that leave out everything). The app's
own file, below, is the way to move your places and bookmarks.

**Save places and bookmarks** (Settings) writes where you are in each book you have started,
when you last listened, and your bookmarks and notes, with each book's title, author and chapter names so
they can be found again, to one JSON file you choose through the phone's own file picker, and
only when you ask. **Restore places and bookmarks** reads such a file the same way, checks all of
it first, and only then replaces the places and bookmarks of the books it names; a wrong file
changes nothing.

## Shelf

Shelf (com.wanderwildwood.shoka), a companion app by the same developer, when installed, may read
from the book list through the `com.wanderwildwood.mimidoku.books` provider, so that its book page
can offer **Listen**. It asks about one book by its title and author, and is told the matching
entries or nothing: each one's title and the address Audio Reader knows it by, which for a book in
your folder can include folder and file names. No other app is answered, and the whole list is
never handed over.

## Other apps on the phone

Besides Glance and Shelf above, the app can see whether these are on the phone. None of this
is a permission, and the app sends none of them anything:

- **Home** (`com.wanderwildwood.iori`): when it is installed, the app asks it whether its dark
  mode switch is on, a yes or no. If Home is signed in to a Nextcloud, the app also asks it
  whether it may use that account (see Your Nextcloud below). It asks only after checking that
  the app answering really is Home, by its signing certificate.
- **Cabinet** (`com.wanderwildwood.tana`): when it is installed, choosing a folder, opening a
  file and saving one go through its screens instead of Android's.
- **A browser**, so a link in About opens in a real one.

## What leaves the phone

Nothing, until you add a server or a Nextcloud folder, or turn on LibriVox. Then: requests to
those, and nowhere else. Not for
cover art, not for metadata, not for a catalog lookup, not for crash reports. There is no
analytics code here and no third party to send anything to. A book you are reading is not
something anyone else needs to know about.

"Feed the llamas" in About opens a donation page (square.link) in your browser, only when you
press it. The app sends nothing there; if you give, the payment is handled on that page by
Square, not by this app.

## Your own server

The app can fetch books from an Audiobookshelf server you run. It is off until you fill it
in, and what it does is narrow on purpose:

- It asks that server what books it has, and downloads the ones you ask it to. Nothing else.
- **It never tells the server where you are in a book.** Your place is yours and stays on the
  phone. The server's own record of your listening is left exactly as it was — if you also use
  the web player, the two will not agree, and that is deliberate rather than a missing feature.
- It authenticates with an API key you make on the server and paste in. Not your password. You
  can revoke that key on the server at any time and the app simply stops working, which is the
  point of a key.
- The key is kept in the app's private settings, which other apps cannot read, and it is sealed
  with a key held in the phone's Android keystore that cannot be exported. If that key is gone (a
  reinstall, or the file reaching another phone) the app asks for the server again.
- **A server on your home network is plain http, and this app permits that** — otherwise
  Android would refuse to talk to it at all. Over plain http, the key and the audio are
  readable by anyone else on that network. On a home wifi that is a fair trade. If your server
  is reachable from outside your house, give it an https address and use that one.

## Your Nextcloud

The app can also list the audiobooks in a folder of your Nextcloud (Settings, Nextcloud folder).
It is off until you fill it in, and it works the same narrow way as the server above: it reads
the folder's listing, downloads only the books you ask for (each one whole, before it plays), and
never tells Nextcloud where you are in a book. It signs in with your login name and an app
password you make in Nextcloud (Personal settings, Security), which you can take back there at
any time. The app password is sealed the same way as the server key, in the app's private
settings. The same http rule applies: plain http only on your home network, https otherwise.

If Home is signed in to your Nextcloud, the Nextcloud screen offers "Use the phone's Nextcloud
account" instead of typing it in. Then the app keeps only which account and server you chose; the
app password stays with Home, and the app asks Home for it when it reads the folder or downloads a
book, holding it in memory only. When Home signs out, this app is signed out too, and the books
already downloaded stay on the phone. "Stop using it" goes back to the app's own sign-in.

Books you download are kept in the app's own folder — on the phone, or on a memory card if
you choose that in Settings — which means uninstalling the app takes them with it. On Android 11 and later (the Kompakt
runs 12) no other app on the phone can read them; on older Android an app with storage access
could. A memory card can always be taken out and read in a computer.

## LibriVox

LibriVox (librivox.org) is a catalog of public-domain books read aloud by volunteers. It is off
until you turn it on (Settings → LibriVox), and turning it off stops it again. While it is on:

- **Search** sends what you type, once you stop typing for a moment and only when it is at least two
  letters, to LibriVox's catalog (librivox.org), which answers with the books whose title starts
  with it or whose author has it as a surname.
- **Tapping a book** asks the catalog for that book's chapters and adds it to your library.
- **Playing it** fetches the recording from the Internet Archive (archive.org), where LibriVox keeps
  its audio, chapter by chapter as you listen. **Download** fetches the whole book once, to the
  app's own folder, so it plays with no internet at all.

Every one of these requests says it comes from Audio Reader (its version and this repository's
address), and carries nothing else about you: no account, no identifier, no place in a book.
LibriVox and the Internet Archive see your phone's internet address, as any website does; what
they keep is up to them (librivox.org and archive.org each have a privacy policy). Where you are
in a book stays on the phone.

## What is stored

| Where | What |
|---|---|
| App database | Your books, chapters, bookmarks and notes, and your place in each. App-private. |
| Shared preferences | Your settings, the folder you granted, your server's address and key, and for Nextcloud its address, your login name and the app password (sealed, as the key is), or, with "Use the phone's Nextcloud account", only which account and server you chose: the password then stays with Home. App-private. |
| App files folder | Books you downloaded from your server, Nextcloud or LibriVox, on the phone or the memory card. Goes away when the app does. |

App-private means other apps cannot read it and it goes away when you uninstall.

## The permissions it does declare

| Permission | Why |
|---|---|
| `INTERNET` | Talking to your own audiobook server or Nextcloud, if you have given it one, and to LibriVox and the Internet Archive, if you turned LibriVox on. Nothing else in this app uses the network. |
| `ACCESS_NETWORK_STATE` | Added by the player library (Media3). The app's own code does not use it. |
| `FOREGROUND_SERVICE` | Playback, and a download, continue with the screen off. |
| `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | The kind of foreground service the player is, which Android requires it to name. |
| `FOREGROUND_SERVICE_DATA_SYNC` | The kind the downloader is. It runs only while a book you asked for is arriving, and stops when it is done. |
| `POST_NOTIFICATIONS` | The player notification — the thing with the pause button in it — and the one that shows a download and its Stop button. On Android 13 and later it is asked for once, the first time a book is kept. You may refuse it and the app still plays and downloads. |
| `WAKE_LOCK` | The processor stays awake while audio is playing or a book is downloading, and not otherwise. |
| `READ_EXTERNAL_STORAGE` (Android 12 and older) and `READ_MEDIA_AUDIO` | Only when another app hands over an audiobook by its file path rather than sharing it. Asked for at that moment, and you can say no. Your library folders need neither. |

No microphone, no location, no contacts, and no storage-wide read except the one above, asked
for only when another app hands over a book by its path.

## One optional service

**Lock-screen controls** are an accessibility service, off until you turn them on in Android's
Accessibility settings (Settings → Lock-screen controls goes there). On MuditaOS 1.x the Kompakt's own lock-screen
music widget is wired to Mudita's player and shows nothing else, and only an accessibility service
may draw above the lock screen, so that is what this has to be. It draws Audio Reader's controls
at the foot of the lock screen while a book plays, listens only to the system lock screen, and
reads one thing there: whether the PIN field is showing, so the controls can make way for it. So
that they also make way for a call or an alarm, it checks two more things: whether another app's
window, such as the call screen or an alarm, is up over the lock screen (only that such a window
is there, not what is in it), and whether a call is ringing or in progress. It reads no text from
any app, and nothing it sees leaves the phone. Where the phone's own lock screen shows a player for
every app (MuditaOS 2.0, KompaktOS and other Androids), these controls never show, and neither the
row nor the service is offered unless it is already on.

<!-- shared-about privacy section -->
## Who we are

Audio Reader is made by wander wildwood, an independent developer: one person, not a company. wander wildwood is the data controller for anything the app itself handles, and that is very little. What you put in Audio Reader stays on your phone. The only things that go out are the requests to your own Audiobookshelf server or Nextcloud, if you add one, and to LibriVox and the Internet Archive, if you turn LibriVox on, described above: requests for lists of books and their chapters, what you type in Search (to LibriVox only), and each book you choose. Requests to your own server carry your API key or app password. None carries your place in a book. Nothing goes to the developer, so the developer holds no data about you.

## How to contact us

Write to email@wanderthe.dev about your data, this policy or anything else. The same address is in the app, under About.

## Your rights

If you are in the EU, the EEA or the UK, the GDPR gives you the right to:

- see the personal data held about you (access)
- have it corrected (rectification) or deleted (erasure)
- limit how it is used (restriction)
- object to its use (objection)
- get a copy to take elsewhere (portability)
- withdraw your consent at any time, where something rests on it
- complain to a data protection supervisory authority, for example the one where you live

Similar laws elsewhere, such as the CCPA in California, give you the right to know, delete and correct, and to opt out of the sale or sharing of your data. Nothing from Audio Reader is sold or shared.

Since Audio Reader keeps what it stores only on your phone, you can exercise most of these rights yourself: remove a downloaded book from the phone, save your places and bookmarks to a file with Save places and bookmarks, forget a server in Settings, clear the app's data in Android's settings, or uninstall the app, which deletes all of it. For anything you cannot do yourself, write to the address above.

If you point Audio Reader at a server of your own, what that server keeps is yours to manage.
<!-- /shared-about privacy section -->

<!-- shared-about legal section -->
## Legal basis (EU / EEA and UK)

The app gives the developer no personal data, so the developer needs no legal basis for it under the GDPR. What the app does on this phone, it does for you and for your own use. When it contacts a service or a server, it does so to provide a feature you use (Article 6(1)(b) GDPR).

## How long data is kept

What the app keeps on this phone stays until you delete it, clear the app's data in Android's settings or uninstall the app. Anything saved, shared or synced outside the app stays there until it is removed there. How long a service or a server keeps a request is set by whoever runs it.

## Dark mode

When Home, the author's launcher, is on the phone, the app follows its dark mode switch. It asks Home only whether dark mode is on, and the answer stays on the phone.
<!-- /shared-about legal section -->
