package practice

class `Merge Intervals` {
    fun merge(intervals: Array<IntArray>): Array<IntArray> {
        if (intervals.isEmpty()) return emptyArray()
        intervals.sortBy({ it[0] })
        var start = intervals[0][0]
        var end = intervals[0][1]
        val res = mutableListOf<IntArray>()

        for (i in 1 until intervals.size) {
            val curStart = intervals[i][0]
            val curEnd = intervals[i][1]

            if (curStart <= end) {
                end = maxOf(end, curEnd)
            } else {
                res.add(intArrayOf(start, end))
                start = curStart
                end = curEnd
            }
        }
        res.add(intArrayOf(start, end))
        return res.toTypedArray()
    }
}