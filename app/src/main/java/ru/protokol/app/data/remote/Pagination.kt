package ru.protokol.app.data.remote

internal data class Page<T>(val items: List<T>, val nextCursor: String?)

internal suspend fun <T> loadAllPages(fetch: suspend (String?) -> Page<T>): List<T> {
    val result = mutableListOf<T>()
    val seen = mutableSetOf<String>()
    var cursor: String? = null
    do {
        val page = fetch(cursor)
        result.addAll(page.items)
        cursor = page.nextCursor
        check(cursor == null || seen.add(cursor)) { "Сервер вернул повторный курсор страницы" }
    } while (cursor != null)
    return result
}
