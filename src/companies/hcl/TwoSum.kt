package companies.hcl

class TwoSum {
    fun getSumElements(arr: Array<Int>, sum: Int): IntArray {

        var left = 0
        var right = arr.lastIndex
        val mid = (left + right) / 2

        if (arr[left] + arr[right] == sum) {
            return intArrayOf(arr[left], arr[right])
        } else if (arr[left] + arr[right] > sum) {
            right = mid
        } else {
            left = mid
        }

        if (arr[left] + arr[right] == sum) {
            return intArrayOf(arr[left], arr[right])
        }

        return intArrayOf()

    }
}