package dev.amber.control.core

import android.content.Context

/**
 * 用户自定义标签。用于给应用分组，比如「工作」「游戏」「待清理」。
 * 一个应用可以属于多个标签。
 */
object Tags {

    private const val PREF = "amber_tags"

    fun all(ctx: Context): Map<String, Set<String>> {
        val raw = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString("map", "") ?: ""
        if (raw.isEmpty()) return emptyMap()
        return raw.lineSequence()
            .mapNotNull { line ->
                val parts = line.split('|')
                if (parts.size != 2 || parts[0].isEmpty()) null
                else parts[0] to parts[1].split(',').filter { it.isNotEmpty() }.toSet()
            }
            .toMap()
    }

    fun saveAll(ctx: Context, map: Map<String, Set<String>>) {
        val raw = map.entries
            .filter { it.value.isNotEmpty() }
            .joinToString("\n") { (tag, pkgs) -> "$tag|${pkgs.joinToString(",")}" }
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString("map", raw).apply()
    }

    fun tagNames(map: Map<String, Set<String>>): List<String> = map.keys.sorted()

    fun of(map: Map<String, Set<String>>, pkg: String): List<String> =
        map.entries.filter { pkg in it.value }.map { it.key }.sorted()

    fun toggle(ctx: Context, map: Map<String, Set<String>>, tag: String, pkg: String): Map<String, Set<String>> {
        val cur = map[tag] ?: emptySet()
        val next = if (pkg in cur) cur - pkg else cur + pkg
        val out = map.toMutableMap()
        if (next.isEmpty()) out.remove(tag) else out[tag] = next
        saveAll(ctx, out)
        return out
    }

    fun create(ctx: Context, map: Map<String, Set<String>>, tag: String): Map<String, Set<String>> {
        if (tag.isBlank()) return map
        val out = map.toMutableMap()
        out.putIfAbsent(tag.trim(), emptySet())
        saveAll(ctx, out)
        return out
    }

    fun remove(ctx: Context, map: Map<String, Set<String>>, tag: String): Map<String, Set<String>> {
        val out = map.toMutableMap()
        out.remove(tag)
        saveAll(ctx, out)
        return out
    }
}
