package companies.outreach

fun firstUniqChar(s: String): Int {
    val arr = IntArray(26)

    for (char in s) {
        arr[char - 'a']++
    }
    for (i in s.indices) {
        if (arr[s[i] - 'a'] == 1)
            return i
    }
    return -1

}
