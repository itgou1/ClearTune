package com.cleartune.app.download

internal data class DownloadResponseSize(val endExclusive: Long?, val total: Long?)

private val byteRange = Regex("""bytes (\d+)-(\d+)/(\d+|\*)""", RegexOption.IGNORE_CASE)

internal fun downloadResponseSize(
    code: Int, offset: Long, contentLength: Long, contentRange: String?, expectedSize: Long?,
): DownloadResponseSize {
    if (code == 200) {
        require(contentRange == null && (contentLength < 0 || expectedSize == null || contentLength == expectedSize)) {
            "服务器返回的文件大小与原曲不符"
        }
        val size = expectedSize ?: contentLength.takeIf { it >= 0 }
        return DownloadResponseSize(size, size)
    }
    val range = requireNotNull(byteRange.matchEntire(contentRange.orEmpty().trim())) { "服务器未返回有效的断点范围" }
    val (first, last, length) = range.destructured
    val end = last.toLongOrNull()
    val total = if (length == "*") expectedSize else length.toLongOrNull()
    require(first.toLongOrNull() == offset && end != null && total != null && end in offset until total &&
        (expectedSize == null || expectedSize == total) && (contentLength < 0 || contentLength == end - offset + 1)) {
        "断点范围与原曲大小不符"
    }
    return DownloadResponseSize(end + 1, total)
}
