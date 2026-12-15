# Contributing to Golpo Bol

Thanks for wanting to help! Golpo Bol is a small, friendly Android app and
every kind of contribution is welcome.

## Before you start

* Please read the [`README.md`](README.md) and the
  [`CREDITS.md`](CREDITS.md) first.
* By contributing you agree that your work is published under the
  [MIT License](LICENSE) of this project.

## Getting the code

```bash
git clone https://github.com/deepanjan/GolpoBol.git
cd GolpoBol
```

You need **JDK 17** and the **Android SDK** (compile SDK 34). Open the project
in Android Studio (Koala 2024.1.2 or newer) or build it from the command line:

```bash
./gradlew assembleDebug
```

> The repository contains the neural voice model (60 MB) and the sherpa-onnx
> runtime (37 MB), so the first clone is large. The debug APK is therefore
> ~112 MB as well.

## Reporting a bug

Open an issue and describe:

1. What you did, what you expected and what happened instead.
2. The phone model, the Android version and the build of the app.
3. A screenshot or a logcat excerpt if it helps.

## Suggesting a feature

Open an issue (or a discussion) and describe the use case. Features that keep
the app **offline** and **private** are preferred — that is the core promise of
Golpo Bol.

## Making a change

1. Fork the repository and create a branch:
   `git checkout -b feature/my-change`
2. Make the change, keeping the code style of the surrounding files.
3. Build it and try it on a phone if you can:
   `./gradlew assembleDebug && adb install -r app/build/outputs/apk/debug/app-debug.apk`
4. Commit with a clear message and open a pull request.

### Please keep in mind

* **The app must work offline.** Do not add code that needs a network
  connection for a core feature.
* **Do not commit copyrighted books.** Test files belong in your own device, not
  in the repository (the `.gitignore` already blocks the common formats).
* **Do not commit large binaries** other than the voice model and the
  sherpa-onnx AAR, which are already there. If you need to swap the voice
  model, please say so in the pull request — it is a ~60 MB change.
* If you touch the licence headers or add a dependency, update
  [`CREDITS.md`](CREDITS.md) and [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md)
  in the same pull request.

## Code of conduct

Be kind. Assume good intent. Discussion happens in the issue tracker, so keep
it focused on the code.

---

Thank you for helping to make Golpo Bol better! 📖
