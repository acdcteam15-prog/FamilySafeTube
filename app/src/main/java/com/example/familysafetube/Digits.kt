package com.example.familysafetube

/** Digits typed on an Arabic keyboard ("\u0661\u0662") count as the same digits as "12". Pure, unit-tested. */
object Digits {
    /** Every digit of any script as 0-9; anything that is not a digit is dropped. */
    fun latin(text: String): String = buildString {
        for (c in text) {
            val d = Character.digit(c, 10)
            if (d >= 0) append(('0'.code + d).toChar())
        }
    }
}
