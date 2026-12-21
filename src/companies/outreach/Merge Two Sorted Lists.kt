package companies.outreach

import fastslowpointers.ListNode

fun mergeTwoLists(list1: ListNode?, list2: ListNode?): ListNode? {
    val dummy = ListNode(0)
    var cur = dummy
    var first = list1
    var second = list2

    while (first != null && second != null) {
        if (first.`val` <= second.`val`) {
            cur.next = first
            first = first.next
        } else {
            cur.next = second
            second = second.next
        }
        cur=cur.next!!
    }
    cur.next=first?:second
    return dummy.next

}