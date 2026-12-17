package com.moejs.zephyr.feature.artifact.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.moejs.zephyr.core.datastore.preferencesCorruptionHandler
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.artifactWatchDataStore by preferencesDataStore(
    name = "artifact_watch_prefs", corruptionHandler = preferencesCorruptionHandler
)

data class ArtifactWatchSettings(
    val path: String = "~/workspace",
    val suffixes: List<String> = listOf(".apk")
)

private val suffixSeparatorRegex = Regex("[,，;；\\s]+")

/** 后缀按字面匹配，支持 apk、.apk、*.apk 及多个逗号/空白分隔的后缀。 */
fun parseArtifactSuffixes(raw: String): List<String> =
    raw.split(suffixSeparatorRegex)
        .filter { it.isNotBlank() }
        .map { "." + it.trim().removePrefix("*").removePrefix(".").lowercase(java.util.Locale.ROOT) }
        .distinct()
        .takeIf { suffixes -> suffixes.isNotEmpty() && suffixes.all {
            it.length > 1 && it.drop(1).all { c -> c.isLetterOrDigit() || c in "._-" }
        } } ?: emptyList()

@Singleton
class ArtifactWatchSettingsRepository @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private val pathKey = stringPreferencesKey("path")
    private val suffixKey = stringPreferencesKey("suffixes")
    val settings = context.artifactWatchDataStore.data.map {
        ArtifactWatchSettings(
            path = it[pathKey] ?: "~/workspace",
            suffixes = parseArtifactSuffixes(it[suffixKey] ?: ".apk").ifEmpty { listOf(".apk") }
        )
    }

    suspend fun save(settings: ArtifactWatchSettings) {
        context.artifactWatchDataStore.edit {
            it[pathKey] = settings.path
            it[suffixKey] = settings.suffixes.joinToString(",")
        }
    }
}
