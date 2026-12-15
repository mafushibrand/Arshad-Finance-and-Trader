package com.example.ui.screens

import org.json.JSONArray
import org.json.JSONObject

internal data class StudioEditTimeline(
  private val past: List<String> = emptyList(),
  private val future: List<String> = emptyList()
) {
  val canUndo get() = past.isNotEmpty()
  val canRedo get() = future.isNotEmpty()

  fun record(current: String) = StudioEditTimeline((past + current).takeLast(32))

  fun undo(current: String): Pair<String, StudioEditTimeline>? =
    past.lastOrNull()?.let { it to StudioEditTimeline(past.dropLast(1), future + current) }

  fun redo(current: String): Pair<String, StudioEditTimeline>? =
    future.lastOrNull()?.let { it to StudioEditTimeline(past + current, future.dropLast(1)) }
}

internal object StudioSavedRevisions {
  fun save(next: JSONObject, previous: String?, now: Long): JSONObject {
    val old = previous?.let(::JSONObject)
    val history = old?.optJSONArray("revisions") ?: JSONArray()
    if (old != null) {
      old.remove("revisions")
      history.put(old)
    }
    return next.put("revisions", history).put("savedAt", now)
  }

  fun revisions(raw: String): List<String> {
    val history = JSONObject(raw).optJSONArray("revisions") ?: return emptyList()
    return (0 until history.length()).mapNotNull { history.optJSONObject(it)?.toString() }.asReversed()
  }
}
