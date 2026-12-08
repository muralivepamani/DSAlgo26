package companies.ibm

fun getStaleServerCount(
    n: Int,
    log_data: Array<Array<Int>>,
    query: Array<Int>,
    X: Int
): Array<Int> {

    val result = ArrayList<Int>()

    for (q in query) {
        val activeServers = HashSet<Int>()

        val startTime = q - X

        for (log in log_data) {
            val serverId = log[0]
            val time = log[1]

            if (time in startTime..q) {
                activeServers.add(serverId)
            }
        }

        result.add(n - activeServers.size)
    }

    return result.toTypedArray()
}