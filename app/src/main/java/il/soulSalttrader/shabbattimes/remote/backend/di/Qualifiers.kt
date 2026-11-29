package il.soulSalttrader.shabbattimes.remote.backend.di

import jakarta.inject.Qualifier

@Qualifier
@Retention(AnnotationRetention.BINARY)
internal annotation class BackendRetrofit

@Qualifier
@Retention(AnnotationRetention.BINARY)
internal annotation class BackendOkHttp
