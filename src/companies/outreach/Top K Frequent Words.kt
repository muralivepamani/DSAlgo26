package companies.outreach

fun topKFrequent(words: Array<String>, k: Int): List<String> {
    val map = HashMap<String, Int>()

    for (word in words) {
        map[word] = map.getOrPut(word) { 0 } + 1

    }
    return map.toList().sortedWith(
        compareByDescending<Pair<String, Int>> {
            it.second
        }.thenBy { it.first }

    ).take(k).map { it.first }

}
