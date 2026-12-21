package companies.outreach

fun shiftingLetters(s: String, shifts: Array<IntArray>): String {
    val n = s.length
    val diff = IntArray(n + 1)

    // Step 1: Record range updates
    for (shift in shifts) {
        val start = shift[0]
        val end = shift[1]
        val direction = if (shift[2] == 1) 1 else -1

        diff[start] += direction
        diff[end + 1] -= direction
    }

    // Step 2: Calculate cumulative shifts and build result
    val result = CharArray(n)
    var cumulativeShift = 0

    for (i in 0 until n) {
        cumulativeShift += diff[i]

        val originalPosition = s[i] - 'a'
        val shift = cumulativeShift % 26
        val newPosition = (originalPosition + shift + 26) % 26

        result[i] = ('a'.code + newPosition).toChar()
    }

    return String(result)
}
