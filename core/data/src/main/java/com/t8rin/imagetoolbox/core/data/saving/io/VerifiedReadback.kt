package com.t8rin.imagetoolbox.core.data.saving.io

import java.io.InputStream

/** Compares a stream with reviewed bytes without allocating another whole copy. */
internal fun InputStream.matchesReviewedBytes(expected: ByteArray): Boolean {
    val buffer = ByteArray(8192)
    var position = 0
    while (position < expected.size) {
        val count = read(buffer, 0, minOf(buffer.size, expected.size - position))
        if (count < 0) return false
        if (count == 0) {
            if (read() != (expected[position].toInt() and 0xff)) return false
            position++
        } else {
            for (i in 0 until count) if (buffer[i] != expected[position + i]) return false
            position += count
        }
    }
    return read() == -1
}
