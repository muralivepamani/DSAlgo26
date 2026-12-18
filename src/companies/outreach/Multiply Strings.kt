package companies.outreach

fun multiply(num1: String, num2: String): String {

    // If either number is zero, the result is zero.
    if (num1 == "0" || num2 == "0") return "0"

    val l1 = num1.length
    val l2 = num2.length

    // Maximum possible result length is l1 + l2.
    // Example: 99 * 99 = 9801 (4 digits).
    val res = IntArray(l1 + l2)

    // Traverse both numbers from right to left.
    // This is similar to manual multiplication.
    for (i in l1 - 1 downTo 0) {
        for (j in l2 - 1 downTo 0) {

            // Convert characters into integer digits.
            // Example: '7' - '0' = 7
            val product = (num1[i] - '0') * (num2[j] - '0')

            // Add the current product to the existing value
            // and any carry already stored at this position.
            val sum = product + res[i + j + 1]

            // Extract the digit to store at the current position.
            val remainder = sum % 10

            // Extract the carry for the previous position.
            val carry = sum / 10

            // Store the current digit.
            res[i + j + 1] = remainder

            // Add carry to the previous position.
            res[i + j] += carry
        }
    }

    // Convert the result array into a string.
    // Remove leading zeros and return "0" if the result is empty.
    return res.joinToString("").trimStart('0').ifEmpty { "0" }
}