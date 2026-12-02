
package companies.salesforce

import java.util.PriorityQueue

/**
 * Input:
 * heights = [4, 2, 7, 6, 9, 14, 12]
 * bricks = 5
 * ladders = 1
 *
 * Output: 4
 */

fun furthestBuilding(heights: IntArray, bricks: Int, ladders: Int): Int {

    val minHeap = PriorityQueue<Int>()
    var brks = bricks

    for (i in 0 until heights.size - 1) {

        // Calculate the height difference between current and next building.
        val diff = heights[i + 1] - heights[i]

        // Positive difference means we need bricks or a ladder to climb.
        if (diff > 0) {

            // Initially consider using a ladder for this climb.
            minHeap.offer(diff)

            // If climbs exceed available ladders, use bricks for the smallest climb.
            if (minHeap.size > ladders) {
                brks -= minHeap.poll()
            }

            // If bricks become negative, we cannot reach the next building.
            if (brks < 0) {
                return i
            }
        }
    }

    // If all transitions are possible, return the last building index.
    return heights.size - 1
}

fun furthestBuildingGreedy(heights: IntArray, bricks: Int, ladders: Int): Int {

    var ldr = ladders
    var brks = bricks

    for (i in 0 until heights.size - 1) {

        // Calculate the height difference between current and next building.
        val diff = heights[i + 1] - heights[i]

        // Positive difference means we need bricks or a ladder to climb.
        if (diff > 0) {

            // If enough bricks are available, use them for the current climb.
            if (brks >= diff) {
                brks -= diff

                // Otherwise, use one available ladder.
            } else if (ldr > 0) {
                ldr--

                // If neither bricks nor ladders are available, stop here.
            } else {
                return i
            }
        }
    }

    // If all transitions are possible, return the last building index.
    return heights.size - 1
}
