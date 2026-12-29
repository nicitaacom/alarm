package com.nicitaacom.alarm.logic

/** Capital letters and spaces around the text do not matter. */
fun typedMatches(typed: String, wanted: String): Boolean = typed.trim().equals(wanted.trim(), ignoreCase = true)

enum class SwipeResult { STOP, SNOOZE, NONE }

/** The part of the way to 1 end that counts as a swipe. */
const val SWIPE_AT = 0.7f

/** [offset] is how far the thumb is from the middle, [reach] the farthest it goes. Right stops, left snoozes. */
fun swipeResult(offset: Float, reach: Float): SwipeResult = when {
    reach <= 0f -> SwipeResult.NONE
    offset >= reach * SWIPE_AT -> SwipeResult.STOP
    offset <= -reach * SWIPE_AT -> SwipeResult.SNOOZE
    else -> SwipeResult.NONE
}
