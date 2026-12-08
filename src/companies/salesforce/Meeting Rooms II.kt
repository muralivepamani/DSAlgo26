package companies.salesforce

import java.util.PriorityQueue

/**
Given an array of meeting time interval objects consisting of start and end times
[[start_1,end_1],[start_2,end_2],...] (start_i < end_i), find the minimum number of rooms
required to schedule all meetings without any conflicts.
Note: (0,8),(8,10) is NOT considered a conflict at 8.

Example 1:

Input: intervals = [(0,40),(5,10),(15,20)]

Output: 2
Explanation:
room1: (0,40)
room2: (5,10),(15,20)

Example 2:

Input: intervals = [(4,9)]

Output: 1

 */
class Interval(var start: Int, var end: Int) {}

fun minMeetingRooms(intervals: List<Interval>): Int {
    if (intervals.isEmpty()) return 0

    val sorted = intervals.sortedBy { it.start }

    val minHeap = PriorityQueue<Int>()

    for (meet in sorted) {

        if (minHeap.isNotEmpty() && meet.start >= minHeap.peek()) {
            minHeap.poll()
        }
        minHeap.offer(meet.end)

    }

    return minHeap.size

}