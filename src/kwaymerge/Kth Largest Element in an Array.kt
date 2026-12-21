package kwaymerge

import java.util.PriorityQueue


fun findKthLargest(nums: IntArray, k: Int): Int {
    val minHeap = PriorityQueue<Int>()
    for (num in nums) {
        minHeap.add(num)
        if (minHeap.size > k) {
            minHeap.poll()
        }
    }
    return minHeap.peek()

}

//Time Complexity: O(n log k)
//Space Complexity: O(k)
