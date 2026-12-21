package companies.outreach


fun shiftingLetters(s: String, shifts: IntArray): String {
    val chars = s.toCharArray()
    var cumulativeShift = 0

    for (i in shifts.lastIndex downTo 0) {
        cumulativeShift = (cumulativeShift + shifts[i]) % 26

        val currentPosition = chars[i] - 'a'
        val newPosition = (currentPosition + cumulativeShift) % 26

        chars[i] = ('a'.code + newPosition).toChar()
    }

    return String(chars)
}