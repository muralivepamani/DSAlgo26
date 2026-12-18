package companies.motive

fun maxProfitBruteForce(prices: IntArray): Int {
    var max = Int.MIN_VALUE

    for ((i, element) in prices.withIndex()) {

        for (j in i + 1..<prices.size) {
            max = maxOf(max, prices[j] - element)
        }


    }
    return max

}

fun maxProfitGreedy(prices: IntArray): Int {
    var maxProfit = 0
    var minPrice = Int.MAX_VALUE
    for (price in prices) {

        if (price < minPrice) {
            minPrice = price

        } else {
            val profit = price - minPrice
            maxProfit = maxOf(maxProfit, profit)
        }
    }
    return maxProfit

}

fun maxProfitTwoPointers(prices: IntArray): Int {
    var left = 0
    var right = 1
    var maxProfit = 0

    while (right < prices.size) {
        if (prices[left] < prices[right]) {
            maxProfit = maxOf(
                maxProfit,
                prices[right] - prices[left]
            )
        } else {
            left = right
        }

        right++
    }

    return maxProfit
}

