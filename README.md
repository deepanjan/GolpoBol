# 📖 Golpo Bol

<p align="center">
  <a href="https://github.com/deepanjan/GolpoBol"><img alt="GitHub" src="https://img.shields.io/badge/github-deepanjan%2FGolpoBol-181717?style=for-the-badge&logo=github"></a>
  <a href="LICENSE"><img alt="License" src="https://img.shields.io/badge/license-MIT-blue?style=for-the-badge"></a>
  <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-2.0-purple?style=for-the-badge&logo=kotlin">
  <img alt="Android" src="https://img.shields.io/badge/Android-7.0%2B-3DDC84?style=for-the-badge&logo=android">
  <img alt="Offline" src="https://img.shields.io/badge/no%20internet%20needed-2E7D32?style=for-the-badge">
</p>

**An Android book reader that reads the book to you — in a storytelling voice,
with the sentence you are hearing highlighted on the page.**

Golpo Bol (*বলপ বল* — "the story speaks") is an offline-first Android reading
app. Drop in an EPUB, a PDF or a comic, and it will narrate the book aloud
with an emotional, human-like voice while keeping the text in sync on screen.

Everything runs **on the phone**: no account, no API key, no network request,
no cloud service. The books stay in the app's private storage and the voice
model is part of the app itself.

<p align="center">
  <img src="docs/screenshots/01-gallery.png" width="23%" alt="The gallery with the imported books" />
  <img src="docs/screenshots/02-reader-highlighting.png" width="23%" alt="The reader with the sentence and the word highlighted" />
  <img src="docs/screenshots/03-pdf-page.png" width="23%" alt="A PDF page" />
  <img src="docs/screenshots/04-comic-page.png" width="23%" alt="A comic page" />
</p>

---

## ✨ Features

### 📚 Gallery
* Import **EPUB**, **PDF** and **TXT** through the Android file picker.
* Every book gets a **cover**: the EPUB cover image, or the first page of a PDF
  rendered as a thumbnail.
* Grid and list view, search, sorting and filtering by format/author/date.
* Long-press a book to delete it (the file and the reading progress go with it).
* A storage bar shows how much space is left on the device.
* The books are copied into the app's own storage, so they keep working even if
  the original file is moved away.

### 🔊 Two voices, both on the device
| Voice | What it is | Size |
|---|---|---|
| **Phone voice** | The Android speech engine that is already on the phone (Google TTS on most devices). | 0 MB |
| **Neural voice** | **Piper** (a VITS model) running through **sherpa-onnx** — a real neural voice, bundled in the app. | ~78 MB |

The neural voice is switched on in **Settings → Narration → Voice**. If the
model cannot be loaded (for example on a device that is out of memory), the app
falls back to the phone voice instead of going silent.

### 🎭 Emotional narration
* Every sentence is analysed for its **emotional tone** — joy, sadness, anger,
  fear, tenderness, tension, mystery, excitement, melancholy, surprise, neutral.
* The tone is turned into **prosody**: a different rate, pitch, volume, pauses
  before and after the sentence, and emphasis.
* With the neural voice the pitch is emulated by the playback speed (the
  generation speed is corrected so the sentence keeps its length), so the
  storytelling actually sounds different depending on the mood of the text.

### 🖥️ The reading screen
* **Paper-like page**: warm paper colour, a subtle texture, serif fonts and
  gold accents — Light, Dark and Sepia themes.
* **Sentence highlighting**: the sentence being read is highlighted in gold,
  and the **word** that is currently being spoken is underlined.
* **Tap any sentence** to jump the narration there.
* The page **scrolls itself** to follow the narration.
* Page-turn swipe for comics and PDFs.

### 📄 PDF support
* One "chapter" per page, the real text of the page underneath the image.
* The pages are drawn with the **Pdfium renderer that ships with Android**, so
  they look exactly like they do on a computer, and they are rendered **on
  demand** — a 300 page PDF does not take minutes to import.
* A swipe or the ◀ ▶ buttons turn the page.

### 🎨 Comics and illustrated books
* The artwork of every page is shown full width.
* The rough OCR text that comes with Internet Archive comics is shown as a
  **small caption** below the picture, and the eye icon in the top bar hides it
  completely, so the comic can be read like a picture book.

### ⚙️ Settings
Theme, font size, line spacing, page margins, highlight colour, voice choice,
follow-along scrolling, background playback and lock-screen controls.

### 🔒 Privacy
* No internet permission is needed for any of the core features.
* No accounts, no analytics, no tracking.
* The books live in the app's private storage and are removed when the book is
  deleted.

---

## 📦 Getting the app

### ⬇️ Download the APK

<p align="center">
  <a href="https://github.com/deepanjan/GolpoBol/releases/download/v0.1.0/GolpoBol-v0.1.0-debug.apk">
    <img alt="Download the Golpo Bol APK" src="https://img.shields.io/badge/%E2%86%99%20Download%20APK%20(v0.1.0)-2E7D32?style=for-the-badge&logo=android">
  </a>
  <a href="https://github.com/deepanjan/GolpoBol/releases">
    <img alt="All releases" src="https://img.shields.io/badge/all%20releases-1976D2?style=for-the-badge">
  </a>
  <img alt="Android 7.0+" src="https://img.shields.io/badge/Android-7.0%2B-3DDC84?style=for-the-badge&logo=android">
</p>

**➡️ Direct download:**
[GolpoBol-v0.1.0-debug.apk](https://github.com/deepanjan/GolpoBol/releases/download/v0.1.0/GolpoBol-v0.1.0-debug.apk)
— Android 7.0 (API 24) or newer, arm64-v8a / armeabi-v7a.

* The APK is signed with the Android **debug key**, so it installs straight
  from the browser — allow *"install from unknown sources"* when Android asks.
* Verify the download against the checksum:

  ```text
  SHA-256  C7C2D30F8632B9A2A9E0DADA2634298F48CAE5C27C2E3D15665D4DFC5BC1D5F4
  ```

* Every future release is **built automatically by GitHub Actions** and
  attached to the [Releases page](https://github.com/deepanjan/GolpoBol/releases),
  so the newest APK is always there.

### 🔨 Build it yourself

```bash
git clone https://github.com/deepanjan/GolpoBol.git
cd GolpoBol
./gradlew assembleDebug
# app/build/outputs/apk/debug/app-debug.apk
```

The debug APK is ~112 MB because the neural voice (a 60 MB model plus a 37 MB
native runtime) is included. The neural voice is optional at runtime — the app
runs perfectly well with the phone's own voice.

### Requirements
* Android 7.0 (API 24) or newer — tested on Android 13 (API 33).
* JDK 17 and the Android SDK (compile SDK 34) to build from source.
* ~180 MB of free space on the phone for the app plus the voice model.

---

## 🏗️ Architecture

```
app/src/main/java/com/bookreader/app/
├── BookReaderApplication.kt
├── data/
│   ├── db/                  Room database, DAOs, converters
│   ├── repository/          BookRepository implementation
│   ├── storage/             StorageManager (private files, covers, storage info)
│   └── worker/              ParseBookWorker (WorkManager)
├── di/                      Hilt modules
├── domain/
│   ├── emotion/             EmotionAnalyzer -> EmotionProfile (prosody)
│   ├── model/               Book, Chapter, Paragraph, Sentence, TTS models
│   ├── parser/              EpubParser, PdfParser, PdfPageRenderer, TxtParser
│   ├── repository/          Repository interfaces
│   └── usecase/             ImportBook, ParseBook
└── presentation/
    ├── gallery/             Gallery screen + ViewModel
    ├── reader/              Reader screen, ViewModel, page turn, highlighting
    ├── settings/            Settings screen + ViewModel
    ├── theme/               Colours, typography, shapes
    └── tts/                 SystemTtsEngine, SherpaPiperTtsEngine, TtsManager,
                             TtsForegroundService
```

* **Kotlin 2.0**, **Jetpack Compose** (Material 3), **MVVM + Repository**,
  **Hilt** for DI, **Coroutines/Flow** for async, **Room** for storage,
  **Coil** for images, **WorkManager** for the import job.
* The EPUB parser is written from scratch (zip + XmlPullParser + jsoup) — it
  streams the archive instead of unpacking it into memory.
* The PDF text layer is read with **pdfbox-android**; the page images are
  drawn with the **system Pdfium renderer**.
* The neural voice runs through **sherpa-onnx**; the audio is streamed to an
  `AudioTrack` sentence by sentence.

---

## 🧠 How the narration works

1. The parser splits the chapter into paragraphs and sentences.
2. `EmotionAnalyzer` scores every sentence and turns it into an
   `EmotionProfile` (pitch shift, rate scale, volume scale, pauses).
3. `TtsManager` walks the sentences, asks the selected engine to speak, and
   publishes the sentence index and the current word offset.
4. The reader highlights the sentence and underlines the word.

With the phone voice the prosody is expressed with SSML; with the neural voice
it is expressed by the model speed, the playback speed (pitch) and the track
volume.

---

## ⚖️ License

The **source code of Golpo Bol** is released under the
[MIT License](LICENSE).

The project **bundles** third-party components which keep their own licenses —
the sherpa-onnx runtime, the ONNX Runtime, the Piper voice model, the
espeak-ng data and the three OFL fonts. **All of them are credited with their
authors and licenses in [CREDITS.md](CREDITS.md)** and
[THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

---

## 👥 Contributors

### App author
* **Depanjan** ([@deepanjan](https://github.com/deepanjan)) — design, code and
  testing of Golpo Bol.

### Third-party projects that Golpo Bol is built on

Golpo Bol would not exist without the people who wrote the libraries it uses.
The full list with the links and the licenses is in
**[CREDITS.md](CREDITS.md)** — it includes:

* **[sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx)** — Xiaoice Inc. and
  the sherpa-onnx contributors (Apache-2.0) — the neural voice runtime.
* **[ONNX Runtime](https://github.com/microsoft/onnxruntime)** — Microsoft
  (MIT) — the inference engine.
* **[Piper](https://github.com/rhasspy/piper)** — the Piper / Rhasspy
  contributors, NLVAs and MycroftAI (MIT) — the `en_US-amy-low` voice.
* **[espeak-ng](https://github.com/espeak-ng/espeak-ng)** — Jonathan Duddington
  and contributors (GPL-3.0) — the phoneme data.
* **[pdfbox-android](https://github.com/TomRoush/PdfBoxAndroid)** — Tom Roush
  and the Apache PDFBox contributors (Apache-2.0) — the PDF text layer.
* **[jsoup](https://github.com/jsoup/jsoup)** — Jonathan Hedley and
  contributors (MIT) — the HTML of EPUB files.
* **[Coil](https://github.com/coil-kt/coil)**, **AndroidX**, **Compose**,
  **Hilt**, **Kotlin** — Google and JetBrains (Apache-2.0).
* The **Playfair Display**, **Cormorant Garamond** and **Cinzel** typefaces —
  Claus Eggers Sørensen, Christian Thalmann and Owen Earl (SIL OFL 1.1).

Contributions are welcome — see [CONTRIBUTING.md](CONTRIBUTING.md). Every
contributor will be added to this list.

---

## 📄 License files in this repository

| File | What it covers |
|---|---|
| [`LICENSE`](LICENSE) | The source code of Golpo Bol (MIT). |
| [`CREDITS.md`](CREDITS.md) | Every third-party project, its authors and its license. |
| [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md) | The license texts of the bundled components. |

---

<p align="center"><b>Made for people who would rather listen to a story than stare at a screen.</b></p>
