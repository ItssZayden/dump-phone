# dumbphone

Two small Android apps that turn a Galaxy S4 mini (GT-I9195, Android 4.4, API 19) into a reading and
listening device. Apple-like look with three themes (Sombre, Liseuse, Crème) and a chosen accent colour.

| App | Package | What it does |
|---|---|---|
| Accueil | `ch.dumbphone.launcher` | Home screen: the user's quote (`**bold**`, `_italic_`, `*accent colour*`; three sizes), the reading line (the streak with its flame, lit once something was read today; today's minutes against the daily goal; tap it to open Onde), five pinned apps, and a "now playing" card with previous / play-pause / next for whatever Onde plays. Swipe up: all apps (tabs Apps / Masquées, Réglages). Swipe right: Onde. Swipe left: Apprendre: language lessons (new sentences, then exercises: put a translation's words in order, find the missing word) and the cards (decks of question and answer, reviewed by spaced repetition); a game around both (points and levels, a daily goal in cards, a streak with its flame, and streak freezes). Browsers and YouTube open only after a 10-second pause. On first start Onde and Markor are pinned; AntennaPod, Vinyl and KISS are hidden once (Onde and the home screen replace them), and so is KOReader, whose pin goes to Onde (`FirstRun.ondeForKoreader`); each can be shown again from Masquées. |
| Onde | `ch.dumbphone.player` | Tab **Lecture**: SumiFlow, the reader (Livres: EPUB books and PDF documents, filed by state, author or collection; Manga: CBZ or folders of images), and the reading journal from SumiFlow's log and KOReader's statistics (books read under a minute and the KOReader guide left out), with a daily goal ring (tap it to choose 10–60 min). Tab **Écoute**: audiobooks (`Music/Livres audio/<Author - Title>/`, filed like the books; a folder of book folders is a collection), podcasts (subscribe by RSS link, refresh, download, listen; refreshed every night at 03:00 on Wi-Fi; episodes heard to the end are marked "Écouté" and, if chosen, deleted 7 days later) and music (songs A–Z, albums, artists, shuffle, repeat). The player shows the file's embedded cover, and books and podcasts play at 0.75× to 2× (Sonic). Swipe left to go home. |

Back gestures mirror the way in: pull down from the top of Apps, swipe right from Apprendre, swipe left from Onde.

## Modules

- `core` — plain Java, no Android. All decisions live here and are unit-tested (JUnit 4, JaCoCo, mutation tests).
- `ui` — shared look: `Palette` (from the shared theme), `ThemeStore`, `ThemedActivity` (theme, swipes, exit slides), `Tabs`, `Font` (Inter, SIL Open Font License), `Ui`, `ProgressLine`, `Async`, `Slides`.
- `player/src/main/java/sonic/Sonic.java` — Bill Cox's Sonic library (Apache 2.0), copied as is: it changes speed without changing pitch. Left out of the quality tools.
- `sumiflow` — Android library: SumiFlow, the reader shown in Onde. `ReaderActivity` holds what the book, manga and PDF screens share (page turning, reading time, closing the file). EPUB chapters are served from the archive to the system browser engine, which lays them out in screen-wide columns (one column per page); `assets/sumiflow/pager.js` counts and turns the pages. Manga pages are decoded at screen size in 16-bit colour. PDF pages are drawn by MuPDF 1.19.0 (`com.artifex.mupdf:fitz`, AGPL; the last version for Android 4.4), armeabi-v7a only. Noto Serif (SIL OFL 1.1) is bundled, taken from KOReader.
- `learn` — Android library: Apprendre, the lessons and the cards, shown by the launcher (`LearnActivity`, `LessonActivity`, `DeckActivity`, `ReviewActivity`; files in `LearnStore`).
- `journal` — Android library: the reading journal page shown in Onde, and `JournalData`, the journal's numbers, which the home screen reads too.
- `launcher`, `player` — the two apps; thin screens over `core`. No AndroidX: its current versions need Android 5.

## Files on the SD card

- `.dumbphone/theme.txt` — the theme, written by Accueil, read by both apps.
- `Apprendre/Cartes/*.tsv` (or `.csv`, `.txt`) — the decks of cards, one card per line: question, separator (tab, else semicolon, else comma; double quotes keep a separator inside a field), answer. The app writes them with tabs.
- `Apprendre/Langues/*.tsv` — the language courses: sentences in learning order, one per line: French, tab, the language learnt. Made on the PC by `core/learn/CourseBuilder` from Tatoeba sentence pairs (CC BY 2.0 FR, via OPUS): Anglais and Espagnol (2,000 sentences each), Roumain (266).
- `Apprendre/.suivi/` — how many lessons of each course are done (`cours-<course file name>`), what each deck's cards remember (`<deck file name>`: question, interval, ease, due day), the game's progress (`progres.tsv`) and the daily goal (`objectif`).
- `Books/*.epub`, `Books/*.pdf` — SumiFlow's books (a subfolder is a collection; KOReader's `*.sdr` folders are skipped); KOReader's `*.sdr/metadata.epub.lua` (`metadata.pdf.lua` for a PDF) gives the starting point of a book SumiFlow has not opened yet.
- `Dictionnaires/<name>/` — one StarDict dictionary per folder (`.ifo`, `.idx`, optional `.syn`, `.dict.dz` or `.dict`).
- `Manga/<series>/` — one folder per series, its chapters as CBZ files or folders of images; a lone CBZ is a one-chapter series.
- `Books/Notes/*.md` — the highlights and notes of each book, written by SumiFlow, to read elsewhere.
- `.dumbphone/lecture.log` — SumiFlow's reading time: "book" and "read" lines, read by the journal.
- `.dumbphone/objectif` — the daily reading goal in minutes, read by Onde's journal and by the home screen.
- `Podcasts/.abonnements.txt` — subscriptions, one "url TAB title" per line; first filled from `Download/podcasts.opml`.
- `Podcasts/<show>/.feed.xml` and the downloaded episodes (`*.part` while downloading).

## Between the two apps

Onde defines the signature permission `ch.dumbphone.permission.PLAYER`. Its `PlaybackService` and
`PlayerActivity` are exported under it; it broadcasts `ch.dumbphone.player.STATE` to the launcher under it.
The launcher holds it to send TOGGLE / NEXT / PREVIOUS / REPORT (see `core/NowPlaying`). Install Onde
before the launcher, so the permission exists when the launcher asks for it.

## Network on Android 4.4

`player/Net` uses Conscrypt 2.5.3 (modern TLS on Android 4.4; later versions need Android 5), trusts the
Mozilla root certificates bundled in `res/raw/ca_roots.pem` in addition to the system's own, follows
http/https redirects, and falls back to plain http when a server refuses the secure connection (podcasts
are public files).

## Playback speed

At 1× and for music, Onde uses `MediaPlayer`. At any other speed a book or podcast goes through
`SonicEngine`: `MediaExtractor` and `MediaCodec` decode the file, Sonic stretches the sound, and an
`AudioTrack` plays it, on one worker thread. Open, seek and release wait for that thread to stop first.

## SumiFlow reading tools

- **Hyphenation** — French books only (from the book's language). `BookServer` inserts soft hyphens in words
  of six letters or more before the page reaches the browser engine. Patterns:
  `sumiflow/src/main/assets/sumiflow/hyph/French.pattern`, KOReader's adaptation of TeX's hyph-fr; at least
  two letters before a break and three after it (`core/reader/Hyphenator`, `HtmlHyphenation`).
- **Table of contents** — the EPUB 2 NCX file first; if it gives nothing, the EPUB 3 navigation page
  (`core/reader/TableOfContents`).
- **Text size, line spacing, margins, font** — the chapter is laid out again and opens at the first character
  that was on the page (`sumiFirstChar` in `pager.js`, address `#sumi-char-N`), not at a share of the chapter:
  pictures and titles do not grow with the text. Changes made in a row keep that same character until a page
  is turned (`core/reader/LayoutAnchor`), so going up three sizes and back gives the same page.
- **Bookmarks** — kept in SumiFlow's preferences under `marks:<file>` (`core/reader/Bookmarks`).
- **Search** — ignores accents and capitals (`BookSearch.fold` keeps one character for one, so places match
  the original text); up to 100 places, every chapter in order. Opening a place loads its chapter and gives
  the page its rank among the matches in that chapter; `pager.js` highlights the words and turns to that
  match's page.
- **Highlights and notes** — long press on the first word, then on the last; a dialog offers "Surligner" or
  "Noter…". Menu → Notes lists them; each opens on "Y aller", "Note…" or "Supprimer". Stored under
  `notes:<file>`, one per line: position, rank, words, note (`core/reader/Highlights`). A highlight is found
  again by its words and their rank among the same words in the chapter, so it survives a change of text size.
- **Highlights as a file** — each book's highlights and notes are also written to `Books/Notes/<book file name>.md`
  (title, author, then under each chapter's name its passages as quotes, each followed by its note;
  `core/reader/HighlightsExport`), when the book opens and each time one changes. It is a copy: a book left
  without highlights loses its file.
- **KOReader's highlights** — taken over once, the first time SumiFlow opens the book (flag
  `koreader-notes:<file>`), from `annotations` in `Books/<name>.sdr/metadata.epub.lua`; entries without `pos0`
  (bookmarks) are left out. Passages SumiFlow already has keep their own note (`core/reader/KoreaderSidecar`).
- **Dictionary** — a long press on a word shows its definitions from every dictionary in `Dictionnaires/`:
  those from a language into itself (`lang=fr-fr`) first, then by title. The word is looked up as printed,
  then without capitals, then without an elided article or pronoun (l’, qu’…); `.syn` leads inflected forms
  to their entry. "Surligner…" keeps the word as the start of a highlight. HTML lists become numbered lines
  (Android 4.4 shows none). Every 32nd record of `.idx` and `.syn` is indexed once, in the background when a
  book opens, and kept in the app's cache (`core/dict`); a lookup then takes about 0.1 s on the phone.
- **PDF** — one page at a time, left to right (tap the sides, swipe, volume keys); the menu offers "Sommaire"
  (the PDF's own outline, the current entry ticked) and "Aller à la page…". A double tap zooms; the page is
  then drawn again twice as large, so the text stays sharp. "Ouverture…" shows while the file opens. The white margins are left off: on first opening, seven pages spread over the
  document are drawn 135 px wide and the union of their ink is kept for every page (`core/reader/PageCrop`),
  so the text keeps its size and a page with a lone title is not blown up. The crop is kept under
  `crop:<path>|<date>` (about 2 s to find on a scan). The page shown, the one before and the next, drawn
  ahead, stay in memory: a text page takes about 0.1 s, a scanned one 0.3 to 1 s.

## Licence

GNU Affero General Public License, version 3 (`LICENSE`), the licence of MuPDF, which draws the PDF pages.
Bundled: Noto Serif and Inter (SIL OFL 1.1), Sonic (Apache 2.0).

## Apprendre

- **Review** — a deck's session holds the cards due (the longest overdue first), then up to ten new ones. The
  question shows alone; a tap shows the answer and four buttons, each with the wait it gives: "À revoir" (the
  card comes back at the end of the session), "Difficile", "Bien", "Facile". Waits follow SM-2
  (`core/learn/Schedule`): a known card waits 1 day, 3 days, then its wait times its ease (2.5 at first).
- **Lessons** (`core/learn/Lesson`, `Exercise`) — a lesson takes the next five sentences of its course. It shows
  them first, each with its French; then one "build" exercise per sentence (the French is shown; the words of
  the translation, with two others, are to be put in order), one "gap" exercise per sentence of three words or
  more (its longest word is hidden; four words to choose from), and up to three "build" exercises about
  earlier sentences. Answers are compared by their words (`Words`): capitals and punctuation do not count,
  accents do. A right answer counts like a card known (10 points, one more towards the day's goal); a wrong
  one shows the answer, comes back at the end of the lesson, and its sentence joins the deck
  "Langues - <course>". The same lesson is always the same (its random choices are seeded by its number).
- **Course files** — `CourseBuilder.build` keeps pairs whose translation has 2 to 6 words (French 1 to 8, 60
  characters at most a side, no digit, tab or double quote), drops repeated sentences, then orders them so that
  each brings at most one new word, sentences of common words first. Run it with
  `java -cp core/build/classes/java/main ch.dumbphone.core.learn.CourseBuilder <target lines> <French lines> <out.tsv> 2000`.
- **Game** (`core/learn/LearnProgress`, `Levels`) — a known card earns 10 points (5 when hard, none when
  forgotten). Level n starts at 50·n·(n−1) points. The day's goal is 10, 20, 30 or 50 cards; a day whose goal
  was reached counts for the streak and lights the flame. Every 500 points earn a streak freeze (two at most);
  when the app opens after missed days, freezes cover them if there are enough to save the streak.

## Build and install

Needs JDK 17 and the Android SDK (platform 36.1, build-tools 36.1.0).

```powershell
$env:JAVA_HOME = "$env:USERPROFILE\.jdks\temurin-17.0.17"
.\gradlew.bat :core:test assembleDebug
adb install -r launcher\build\outputs\apk\debug\launcher-debug.apk
adb install -r player\build\outputs\apk\debug\player-debug.apk
```

After installing the launcher, choose "Accueil" in Settings → Home screen type.

## Known limits on Android 4.4

- No lock-screen or headset-button controls; the notification has a Pause button.
- The status bar is translucent: its icons stay white on the light themes (dark icons need Android 6).

## Glossary

- **Pinned app** — one of at most five apps listed on the home screen, in the user's order.
- **Hidden app** — listed only under the "Masquées" tab.
- **Slowed app** — opens only after a countdown (browsers, YouTube, Play Store).
- **Page read** — one row of KOReader's `page_stat_data`: a page, when, for how long.
- **Streak** — consecutive days with reading, ending today or yesterday.
- **Position** — chapter index and offset in milliseconds; stored as `chapter:offset`.
- **Current book** — the audiobook or episode played last; shown first in its tab.
- **Highlight** — words of a book the reader marked, with an optional note; found again by text and rank.
- **Definition** — one dictionary's entry for a word: its headword and its HTML text.
- **Subscription** — a followed show, identified by its feed address.
- **Chapter position** — in a book, a chapter and the share of it already read (0 to 1), so a font change keeps the place.
- **Crop** — the part of a PDF page kept on screen, as shares of its width and height; the same for every page.
- **Shelf** — the books, or the audiobooks, filed: up to three being read on top (the last opened as a large card), the rest in folded groups by state, author or collection (`core/shelf`, `ui/ShelfView`).
- **Collection** — the folder a book sits in under `Books/` or `Music/Livres audio/`; "Sans collection" at the root.
- **Manga mode** — Pages (right to left, one page at a time) or Défilement (one vertical strip); kept per series.
- **Listened** — an episode or book played to its last 30 seconds; marked once, with the date.
- **Course** — sentence pairs in learning order; **lesson** — five new sentences and the exercises about them.
- **Deck** — a file of cards; **card state** — a card's wait in days, its ease and the day it is due.
- **Streak freeze** — covers one missed day so the cards' streak goes on; it does not add a day to it.
- **Reading goal** — minutes of reading a day; the ring fills with today's time.
- **Flame** — the streak's sign: accent colour once today has reading, grey while the day is still to do.
- **Episode state** — Télécharger (remote), Téléchargement… (pending `.part`), Écouter (downloaded).
