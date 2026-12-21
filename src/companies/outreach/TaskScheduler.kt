package companies.outreach

import java.util.PriorityQueue

data class Task(val id: Int, val executedAT: Long)

class TaskScheduler {
    private val queue = PriorityQueue<Task>(compareBy { it.executedAT })

    fun addTask(task: Task) {
        queue.add(task)
    }

    fun getNextTask(): Task {
        return queue.poll()
    }

    fun getPeekNextTask(): Task {
        return queue.poll()
    }


}