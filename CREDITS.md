# Third-party credits

Golpo Bol is built on top of a number of open-source projects. The authors of
those projects deserve the credit - thank you all!

## Bundled in this repository

### sherpa-onnx
- **Project:** https://github.com/k2-fsa/sherpa-onnx
- **Authors / organisation:** Xiaoice Inc. (k2-fsa / Feng Wang, csukuangfj and
  the sherpa-onnx contributors)
- **What we use:** the Android runtime (`sherpa-onnx-static-link-onnxruntime-1.13.8.aar`
  in `app/libs/`) that executes the neural text-to-speech model.
- **License:** Apache License 2.0
- **Copyright:** Copyright (c) 2023-2026 Xiaomi Corporation

### ONNX Runtime
- **Project:** https://github.com/microsoft/onnxruntime
- **Authors:** Microsoft Corporation and the ONNX Runtime contributors
- **What we use:** the inference engine that is statically linked into the
  sherpa-onnx AAR and runs the Piper model.
- **License:** MIT License
- **Copyright:** Copyright (c) Microsoft Corporation

### Piper voice model - `en_US-amy-low`
- **Project:** https://github.com/rhasspy/piper (original) and
  https://github.com/k2-fsa/sherpa-onnx (packaged release used here)
- **Authors:** The Piper / Rhasspy contributors, NLVAs, MycroftAI (the `mimic3-voices`
  dataset the voice was trained on) and the sherpa-onnx contributors
- **What we use:** the neural voice model
  (`app/src/main/assets/tts-models/vits-piper-en_US-amy-low/en_US-amy-low.onnx`,
  `tokens.txt` and the model card).
- **License:** MIT License (model weights); the training data has its own terms,
  see the `MODEL_CARD` in the model folder.

### espeak-ng data
- **Project:** https://github.com/espeak-ng/espeak-ng
- **Authors:** Jonathan Duddington and the espeak-ng contributors, and the
  eSpeak Company / Speech Ltd.
- **What we use:** the phoneme tables and pronunciation dictionaries in
  `app/src/main/assets/tts-models/vits-piper-en_US-amy-low/espeak-ng-data/`.
  sherpa-onnx needs them to turn written text into the phonemes the Piper
  model was trained on.
- **License:** GNU General Public License v3.0 or later (the espeak-ng data is
  part of the GPL-3.0 espeak-ng project). The data files are redistributed
  unmodified; see <https://github.com/espeak-ng/espeak-ng/blob/master/COPYING>.

## Fonts

All three families are licensed under the SIL Open Font License 1.1 and are
redistributed unmodified in `app/src/main/res/font/`:

| Font | Authors / foundry | Project |
|---|---|---|
| **Playfair Display** | Claus Eggers Sørensen, Indian Type Foundry | https://github.com/clauseggers/Playfair-Display |
| **Cormorant Garamond** | Christian Thalmann, Catharsis Fonts | https://github.com/catharsisfonts/cormorant-garamond |
| **Cinzel** | Owen Earl, Natanael Gama | https://github.com/googlefonts/cinzel |

## Build-time dependencies

These are pulled from Maven Central by Gradle and are **not** committed to this
repository:

| Library | Author / organisation | License |
|---|---|---|
| [Jetpack Compose](https://developer.android.com/jetpack/compose) (incl. Material 3, material-icons-extended) | Google / AndroidX | Apache-2.0 |
| [AndroidX Core, Activity, Lifecycle, Navigation, Room, WorkManager, Hilt Navigation Compose](https://developer.android.com/jetpack/androidx) | Google / AndroidX | Apache-2.0 |
| [Hilt / Dagger](https://github.com/google/dagger) | Google | Apache-2.0 |
| [Kotlin](https://github.com/JetBrains/kotlin) and kotlinx.coroutines / kotlinx-serialization | JetBrains | Apache-2.0 |
| [Coil](https://github.com/coil-kt/coil) | Coil Contributors | Apache-2.0 |
| [jsoup](https://github.com/jsoup/jsoup) | Jonathan Hedley and the jsoup contributors | MIT |
| [pdfbox-android](https://github.com/TomRoush/PdfBoxAndroid) - the Android port of [Apache PDFBox](https://pdfbox.apache.org/) | Tom Roush and the Apache PDFBox contributors | Apache-2.0 |

## Android platform APIs used without a third-party library

* `android.graphics.pdf.PdfRenderer` - the system PDF renderer (Pdfium) that
  draws the pages of a PDF book. Part of the Android Open Source Project
  (Apache-2.0).
* `android.speech.tts.TextToSpeech` - the phone's own speech engine, used as
  the fallback voice. Part of the Android Open Source Project (Apache-2.0).

---

If you own one of these projects and would like the wording adjusted, please
open an issue or a pull request - it will be changed.
