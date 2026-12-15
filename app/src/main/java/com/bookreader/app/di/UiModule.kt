package com.bookreader.app.di

import com.bookreader.app.data.storage.StorageManager
import com.bookreader.app.domain.emotion.EmotionAnalyzer
import com.bookreader.app.domain.parser.BookParserFactory
import com.bookreader.app.domain.parser.EpubParser
import com.bookreader.app.domain.parser.PdfParser
import com.bookreader.app.domain.parser.TxtParser
import com.bookreader.app.domain.usecase.ImportBookUseCase
import com.bookreader.app.domain.usecase.ParseBookUseCase
import com.bookreader.app.presentation.tts.SherpaPiperTtsEngine
import com.bookreader.app.presentation.tts.SystemTtsEngine
import com.bookreader.app.presentation.tts.TtsManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
object DomainModule {

    @Provides
    fun provideEpubParser(@dagger.hilt.android.qualifiers.ApplicationContext context: android.content.Context): EpubParser {
        return EpubParser(context)
    }

    @Provides
    fun providePdfParser(@dagger.hilt.android.qualifiers.ApplicationContext context: android.content.Context): PdfParser {
        return PdfParser(context)
    }

    @Provides
    fun provideTxtParser(@dagger.hilt.android.qualifiers.ApplicationContext context: android.content.Context): TxtParser {
        return TxtParser(context)
    }

    @Provides
    fun provideBookParserFactory(
        epubParser: EpubParser,
        pdfParser: PdfParser,
        txtParser: TxtParser,
    ): BookParserFactory {
        return BookParserFactory(epubParser, pdfParser, txtParser)
    }

    @Provides
    fun provideEmotionAnalyzer(): EmotionAnalyzer {
        return EmotionAnalyzer()
    }

    @Provides
    fun provideStorageManager(@dagger.hilt.android.qualifiers.ApplicationContext context: android.content.Context): StorageManager {
        return StorageManager(context)
    }

    @Provides
    fun provideParseBookUseCase(
        parserFactory: BookParserFactory,
        bookRepository: com.bookreader.app.domain.repository.BookRepository,
    ): ParseBookUseCase {
        return ParseBookUseCase(parserFactory, bookRepository)
    }

    @Provides
    fun provideImportBookUseCase(
        parseBookUseCase: ParseBookUseCase,
        bookRepository: com.bookreader.app.domain.repository.BookRepository,
    ): ImportBookUseCase {
        return ImportBookUseCase(bookRepository, parseBookUseCase)
    }
}

@Module
@InstallIn(SingletonComponent::class)
object TtsModule {

    @Provides
    fun provideSystemTtsEngine(@dagger.hilt.android.qualifiers.ApplicationContext context: android.content.Context): SystemTtsEngine {
        return SystemTtsEngine(context)
    }

    @Provides
    fun provideSherpaPiperTtsEngine(@dagger.hilt.android.qualifiers.ApplicationContext context: android.content.Context): SherpaPiperTtsEngine {
        return SherpaPiperTtsEngine(context)
    }

    @Provides
    fun provideTtsEngine(
        systemTtsEngine: SystemTtsEngine,
        sherpaPiperTtsEngine: SherpaPiperTtsEngine,
    ): com.bookreader.app.domain.model.TtsEngine {
        // The manager talks to both voices itself; this binding only exists
        // for the places that ask for a single engine.
        return systemTtsEngine
    }

    @Provides
    fun provideTtsManager(
        systemTtsEngine: SystemTtsEngine,
        sherpaPiperTtsEngine: SherpaPiperTtsEngine,
        emotionAnalyzer: EmotionAnalyzer,
        bookRepository: com.bookreader.app.domain.repository.BookRepository,
        @dagger.hilt.android.qualifiers.ApplicationContext context: android.content.Context,
    ): TtsManager {
        return TtsManager(systemTtsEngine, sherpaPiperTtsEngine, emotionAnalyzer, bookRepository, context)
    }
}

@Module
@InstallIn(SingletonComponent::class)
object ViewModelModule {
    // ViewModels are provided by Hilt automatically via @HiltViewModel
}