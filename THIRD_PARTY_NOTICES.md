# Third-party notices

Golpo Bol itself is licensed under the MIT License (see [`LICENSE`](LICENSE)).
It redistributes the components listed below, which stay under their own
licenses. The full list with the authors is in [`CREDITS.md`](CREDITS.md).

---

## 1. sherpa-onnx

* **Used for:** the Android runtime that executes the neural text-to-speech
  model.
* **Where:** `app/libs/sherpa-onnx-1.13.8.aar`
* **Project:** https://github.com/k2-fsa/sherpa-onnx
* **Copyright:** Copyright (c) 2023-2026 Xiaomi Corporation
* **License:** Apache License, Version 2.0

```
                                 Apache License
                           Version 2.0, January 2004
                        http://www.apache.org/licenses/

   Licensed under the Apache License, Version 2.0 (the "License");
   you may not use this file except in compliance with the License.
   You may obtain a copy of the License at

       http://www.apache.org/licenses/LICENSE-2.0

   Unless required by applicable law or agreed to in writing, software
   distributed under the License is distributed on an "AS IS" BASIS,
   WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
   See the License for the specific language governing permissions and
   limitations under the License.
```

## 2. ONNX Runtime

* **Used for:** the inference engine that is statically linked into the
  sherpa-onnx AAR.
* **Project:** https://github.com/microsoft/onnxruntime
* **Copyright:** Copyright (c) Microsoft Corporation
* **License:** MIT License

```
MIT License

Copyright (c) Microsoft Corporation

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```

## 3. Piper voice model `en_US-amy-low`

* **Used for:** the neural voice that narrates the books.
* **Where:** `app/src/main/assets/tts-models/vits-piper-en_US-amy-low/`
* **Projects:** https://github.com/rhasspy/piper and
  https://github.com/k2-fsa/sherpa-onnx
* **Copyright:** the Piper / Rhasspy contributors, NLVAs, MycroftAI
  (`mimic3-voices`) and the sherpa-onnx contributors
* **License:** MIT License for the model weights. The training data has its own
  terms - see `MODEL_CARD` in the model folder.

```
MIT License

Copyright (c) 2021 Michael Hansen
Copyright (c) 2021 NLVAs

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```

## 4. espeak-ng data

* **Used for:** the phoneme tables and pronunciation dictionaries that turn
  written text into the phonemes the Piper model understands.
* **Where:** `app/src/main/assets/tts-models/vits-piper-en_US-amy-low/espeak-ng-data/`
* **Project:** https://github.com/espeak-ng/espeak-ng
* **Copyright:** Copyright (c) 2005-2015 Jonathan Duddington and the espeak-ng
  contributors; Copyright (c) 2005-2007 Jonathan Duddington; Copyright (c)
  2007-2019 Reece H. Dunn; Copyright (c) 2017-2019 Google Inc.
* **License:** GNU General Public License, version 3 or later

The files are redistributed unmodified. The full text of the GPL-3.0 is
available at <https://www.gnu.org/licenses/gpl-3.0.txt> and in the COPYING
file of the espeak-ng project:
<https://github.com/espeak-ng/espeak-ng/blob/master/COPYING>.

## 5. pdfbox-android / Apache PDFBox

* **Used for:** reading the text layer of a PDF.
* **Projects:** https://github.com/TomRoush/PdfBoxAndroid and
  https://pdfbox.apache.org/
* **Copyright:** Copyright (c) 2023-2024 Thomas Roush; the Apache PDFBox
  contributors (The Apache Software Foundation)
* **License:** Apache License, Version 2.0 (see section 1 for the text)

## 6. jsoup

* **Used for:** parsing the XHTML files inside an EPUB.
* **Project:** https://github.com/jsoup/jsoup
* **Copyright:** Copyright (c) 2008-2024 Jonathan Hedley and the jsoup
  contributors
* **License:** MIT License

```
The MIT License

Copyright (c) 2008-2024 Jonathan Hedley

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```

## 7. Fonts — Playfair Display, Cormorant Garamond, Cinzel

* **Used for:** the typography of the reading screen.
* **Where:** `app/src/main/res/font/`
* **Copyright:**
  * Playfair Display — Copyright (c) 2018 The Playfair Display Project Authors
    (https://github.com/clauseggers/Playfair-Display)
  * Cormorant Garamond — Copyright (c) 2014 Catharsis Fonts
    (https://github.com/catharsisfonts/cormorant-garamond)
  * Cinzel — Copyright (c) The Cinzel Project Authors
    (https://github.com/googlefonts/cinzel)
* **License:** SIL Open Font License, Version 1.1
  (<https://scripts.sil.org/OFL>)

```
SIL OPEN FONT LICENSE Version 1.1 - 26 February 2007

PREAMBLE
The goals of the Open Font License (OFL) are to stimulate worldwide
development of collaborative font projects, to support the font creation
efforts of academic and linguistic communities, and to provide a free and
open framework in which fonts may be shared and improved in partnership
with others.

The OFL allows the licensed fonts to be used, studied, modified and
redistributed freely as long as they are not sold by themselves. The
fonts, including any derivative works, can be bundled, embedded,
redistributed and/or sold with any software provided that any reserved
names are not used by derivative works. The fonts and derivatives,
however, cannot be released under any other type of license. The
requirement for fonts to remain under this license does not apply
to any document created using the fonts or their derivatives.

PERMISSION & CONDITIONS
Permission is hereby granted, free of charge, to any person obtaining a copy
of the Font Software, to use, study, copy, merge, embed, modify,
redistribute, and sell modified and unmodified copies of the Font Software,
subject to the following conditions:

1) Neither the Font Software nor any of its individual components, in Original
or Modified Versions, may be sold by itself.
2) Original or Modified Versions of the Font Software may be bundled,
redistributed and/or sold with any software, provided that each copy contains
the above copyright notice and this license. These can be included either as
stand-alone text files, human-readable headers or in the appropriate machine-
readable metadata fields within text or binary files as long as those fields
can be easily viewed by the user.
3) No Modified Version of the Font Software may use the Reserved Font Name(s)
unless explicit written permission is granted by the corresponding Copyright
Holder. This restriction only applies to the primary font name as presented to
the users.

TERMINATION
This license becomes null and void if any of the above conditions are not met.

DISCLAIMER
THE FONT SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS
OR IMPLIED, INCLUDING BUT NOT LIMITED TO ANY WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT OF COPYRIGHT, PATENT,
TRADEMARK, OR OTHER RIGHT. IN NO EVENT SHALL THE COPYRIGHT HOLDER BE LIABLE
FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, INCLUDING ANY GENERAL, SPECIAL,
INDIRECT, INCIDENTAL, OR CONSEQUENTIAL DAMAGES, WHETHER IN AN ACTION OF
CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF THE USE OR INABILITY TO USE
THE FONT SOFTWARE OR FROM OTHER DEALINGS IN THE FONT SOFTWARE.
```

## 8. Android platform components

* **`android.graphics.pdf.PdfRenderer`** (Pdfium) — used to draw the pages of a
  PDF. Copyright (c) The Android Open Source Project. Apache-2.0.
* **`android.speech.tts.TextToSpeech`** — used for the fallback voice.
  Copyright (c) The Android Open Source Project. Apache-2.0.

## 9. Build-time dependencies

Resolved from Maven Central by Gradle and **not** redistributed in this
repository: AndroidX / Jetpack Compose / Material 3 (Apache-2.0, Google),
Hilt / Dagger (Apache-2.0, Google), Kotlin and kotlinx (Apache-2.0, JetBrains),
Coil (Apache-2.0), kotlinx-serialization (Apache-2.0).
