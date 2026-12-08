package io.github.stivengjekaj.inlay.widget

import android.content.Context
import io.github.stivengjekaj.inlay.nowplaying.NowPlaying
import io.github.stivengjekaj.inlay.plugins.Plugins
import io.github.stivengjekaj.inlay.sources.BatterySource
import io.github.stivengjekaj.inlay.sources.CalendarSource
import io.github.stivengjekaj.inlay.sources.DataSource
import io.github.stivengjekaj.inlay.sources.DeviceSource
import io.github.stivengjekaj.inlay.sources.Snapshot
import io.github.stivengjekaj.inlay.sources.ThemeSource
import io.github.stivengjekaj.inlay.sources.TimeSource
import io.github.stivengjekaj.inlay.sources.weather.WeatherSource
import io.github.stivengjekaj.inlay.theme.ThemeStore
import io.github.stivengjekaj.inlay.weather.WeatherStore

/** One read of the built-in sources. The calendar is a query, so a caller can leave it out. */
object Sources {
    fun snapshot(context: Context, calendar: Boolean = true): Snapshot {
        val app = context.applicationContext
        val list = mutableListOf<DataSource>(
            TimeSource(),
            BatterySource.of(app),
            ThemeSource({ ThemeStore.of(app).load() }, { ThemeSource.wallpaperColors(app) })
        )
        if (calendar) list += CalendarSource.of(app)
        list += Plugins.source(app)
        list += NowPlaying.source(app)
        list += DeviceSource.of(app)
        val weather = WeatherStore.of(app)
        list += WeatherSource({ weather.enabled }, { weather.last })
        return Snapshot(list)
    }
}
