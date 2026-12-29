package com.nicitaacom.alarm.logic

fun twoDigits(value: Int): String = value.toString().padStart(2, '0')

/**
 * A 2-digit time box after [digit] is typed into [old]: it always holds the last 2 digits typed, so
 * typing over a filled box needs no delete first. Above [max], only the new digit stays.
 */
fun typeDigit(old: String, digit: Char, max: Int): String {
    val rolled = (old + digit).takeLast(2)
    return if (rolled.toInt() > max) digit.toString() else rolled
}
