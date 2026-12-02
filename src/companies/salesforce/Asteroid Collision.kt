package companies.salesforce

import java.util.Stack


fun asteroidCollision(asteroids: IntArray): IntArray {

    val stack = Stack<Int>()

    for (aster in asteroids) {

        var alive = true // Tracks whether the current asteroid survives collisions.

        while (alive && aster < 0 && stack.isNotEmpty() && stack.peek() > 0) {
            // Collision happens only when a positive asteroid moves right and a negative asteroid moves left.

            if (stack.peek() < -aster) {
                stack.pop() // Stack asteroid is smaller, so destroy it and check for another collision.

            } else if (stack.peek() == -aster) {
                stack.pop() // Both asteroids have equal size, so destroy both.
                alive = false // Current asteroid is also destroyed.

            } else {
                alive = false // Stack asteroid is larger, so destroy the current asteroid.
            }
        }

        if (alive) {
            stack.push(aster) // Add the current asteroid if it survives all possible collisions.
        }
    }

    return stack.toIntArray() // Convert the surviving asteroids into an IntArray.
}