package companies.motive

import kotlin.math.min

fun restoreIpAddresses(s: String): List<String> {
    val res = mutableListOf<String>()
    if (s.length > 12) return res
    if (s.length < 4) return res

    fun backTrack(i: Int, dots: Int, curIP: String) {

        if (dots == 4 && i == s.length) {
            res.add(curIP.dropLast(1))
            return
        }

        if (dots >= 4) return

        for (j in i..min(i + 3, s.length)) {

            val part = s.substring(i, j + 1)

            if (part.toInt() < 256 && (i == j || s[i] != '0')) {
                backTrack(j + 1, dots + 1, "$curIP$part.")
            }
        }
    }

    backTrack(0, 0, "")

    return res


}



