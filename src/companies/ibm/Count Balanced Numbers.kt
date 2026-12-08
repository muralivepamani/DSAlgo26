package companies.ibm


fun countBalancedNumbers(p: Array<Int>): String {
    val n = p.size
    val result = CharArray(n) { '0' }
    val pos = IntArray(n + 1)

    // Store positions of numbers
    for (i in p.indices) {
        pos[p[i]] = i
    }

    var left = pos[1]
    var right = pos[1]

    result[0] = '1'

    // Check each number from 2 to n
    for (k in 2..n) {
        val index = pos[k]

        if (index < left) left = index
        if (index > right) right = index

        if (right - left + 1 == k) {
            result[k - 1] = '1'
        }
    }

    return String(result)
}


