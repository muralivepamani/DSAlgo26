package companies.motive

fun groupAnagrams(strs: Array<String>): List<List<String>> {
    val map = HashMap<String, MutableList<String>>()
    for (word in strs) {
        val key = word.toCharArray().sorted().joinToString()
        if (map.containsKey(key)) {
            map[key]!!.add(word)
        } else {
            map[key] = mutableListOf(word)
        }
    }
    return map.values.toList()

}