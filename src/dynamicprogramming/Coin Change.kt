package dynamicprogramming

/**
You are given an integer array coins representing coins of different denominations
and an integer amount representing a total amount of money.
Return the fewest number of coins that you need to make up that amount.
If that amount of money cannot be made up by any combination of the coins, return -1.
You may assume that you have an infinite number of each kind of coin.

Example 1:

Input:
val coins = intArrayOf(1, 2, 5)
val amount = 11

Output: 3
Explanation: 11 = 5 + 5 + 1
Example 2:

Input:
val coins = intArrayOf(2)
val amount = 3

Output: -1
Example 3:

Input:
val coins = intArrayOf(1)
val amount = 0

Output: 0
 */

fun minCoins(coins: IntArray, amount: Int): Int {
    val dp = IntArray(amount + 1) {
        Int.MAX_VALUE
    }
    // Base case: 0 coins are needed to make amount 0
    dp[0] = 0

    for (i in 1..amount) {
        for (coin in coins) {
            // Check if the coin can be used
            // and the remaining amount is reachable
            if (coin <= i && dp[i - coin] != Int.MAX_VALUE) {
                dp[i] = minOf(
                    dp[i],
                    1 + dp[i - coin]
                )
            }
        }
    }
    return if (dp[amount] == Int.MAX_VALUE) -1 else dp[amount]

}