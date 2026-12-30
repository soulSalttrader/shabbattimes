package il.soulSalttrader.shabbattimes.core.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import il.soulSalttrader.shabbattimes.core.domain.calendar.ForwardShabbatCalendar
import il.soulSalttrader.shabbattimes.core.domain.calendar.ShabbatCalendar
import jakarta.inject.Singleton
import kotlin.time.Clock

@Module
@InstallIn(SingletonComponent::class)
object CalendarModule {

    @Provides
    @Singleton
    fun provideCalendar(clock: Clock): ShabbatCalendar = ForwardShabbatCalendar(clock)
}
