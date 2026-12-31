package com.maktabi.app

import android.content.Context
import java.io.InputStream

internal object ThemeAssetStore {
    @Volatile
    private var aliases: Map<String, String>? = null

    fun resolve(context: Context, assetPath: String): String =
        aliases(context)[assetPath] ?: assetPath

    fun open(context: Context, assetPath: String): InputStream =
        context.assets.open(resolve(context, assetPath))

    private fun aliases(context: Context): Map<String, String> {
        aliases?.let { return it }
        return synchronized(this) {
            aliases ?: loadAliases(context).also { aliases = it }
        }
    }

    private fun loadAliases(context: Context): Map<String, String> {
        val aliases = mutableMapOf<String, String>()
        context.assets.open("theme_asset_aliases.tsv").bufferedReader(Charsets.UTF_8).useLines { lines ->
            lines.forEach { line ->
                if (line.isEmpty()) return@forEach
                val separator = line.indexOf('\t')
                check(separator > 0 && separator < line.lastIndex) {
                    "Malformed theme asset alias entry"
                }
                aliases[line.substring(0, separator)] = line.substring(separator + 1)
            }
        }
        return aliases
    }
}
