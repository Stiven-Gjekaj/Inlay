package io.github.stivengjekaj.inlay.weather

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.stivengjekaj.inlay.sources.weather.OpenMeteo
import io.github.stivengjekaj.inlay.sources.weather.Place
import kotlinx.coroutines.launch

/**
 * The weather settings. Weather is off by default. On, the app asks Open-Meteo for the weather of one place each
 * hour, and only while a widget reads weather.
 */
@Composable
fun WeatherScreen(store: WeatherStore, onChanged: () -> Unit, onBack: () -> Unit) {
    var enabled by remember { mutableStateOf(store.enabled) }
    var place by remember { mutableStateOf(store.place) }
    var fahrenheit by remember { mutableStateOf(store.fahrenheit) }
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf(emptyList<Place>()) }
    var message by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("Back") }
            Text("Weather", style = MaterialTheme.typography.headlineSmall)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Get the weather", style = MaterialTheme.typography.bodyLarge)
                Text(
                    "Inlay asks Open-Meteo for the weather of the place below. It sends only that place. Open-Meteo needs no account.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = enabled,
                onCheckedChange = {
                    enabled = it
                    store.enabled = it
                    onChanged()
                }
            )
        }
        if (enabled) {
            Text(place?.let { "Place: ${it.name}, ${it.label}" } ?: "Choose a place.", style = MaterialTheme.typography.bodyLarge)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = query, onValueChange = { query = it }, label = { Text("Town or city") }, modifier = Modifier.weight(1f))
                Button(
                    enabled = query.isNotBlank(),
                    onClick = {
                        message = null
                        scope.launch {
                            results = runCatching { WeatherClient.search(query) }
                                .onFailure { message = "Inlay could not reach Open-Meteo." }
                                .getOrDefault(emptyList())
                            if (results.isEmpty() && message == null) message = "No place has that name."
                        }
                    }
                ) { Text("Search") }
            }
            message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            results.forEach { p ->
                Text(
                    "${p.name}, ${p.label}",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.fillMaxWidth().clickable {
                        store.place = p
                        place = p
                        results = emptyList()
                        query = ""
                        onChanged()
                    }.padding(vertical = 8.dp)
                )
            }
            Text("Units", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !fahrenheit, onClick = {
                    fahrenheit = false
                    store.fahrenheit = false
                    onChanged()
                }, label = { Text("Celsius, km/h") })
                FilterChip(selected = fahrenheit, onClick = {
                    fahrenheit = true
                    store.fahrenheit = true
                    onChanged()
                }, label = { Text("Fahrenheit, mph") })
            }
            store.last?.let { w ->
                Text(
                    "Now in ${w.place}: ${w.temp} degrees, ${OpenMeteo.codeText(w.code)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
