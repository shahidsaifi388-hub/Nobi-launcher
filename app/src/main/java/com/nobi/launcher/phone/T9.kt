package com.nobi.launcher.phone

data class Contact(val id: Long, val lookup: String, val name: String, val number: String, val starred: Boolean)

/** Typing 2-9 on the dialpad finds names, like on old phones. */
object T9 {
    private val keys = listOf("abc", "def", "ghi", "jkl", "mno", "pqrs", "tuv", "wxyz")

    fun digits(name: String): String = name.lowercase().map { c ->
        val i = keys.indexOfFirst { c in it }
        if (i >= 0) '2' + i else if (c == ' ') ' ' else '0'
    }.joinToString("")

    fun matches(contacts: List<Contact>, typed: String): List<Contact> {
        if (typed.isEmpty()) return emptyList()
        return contacts.filter { c ->
            c.number.filter { it.isDigit() }.contains(typed) ||
                digits(c.name).split(" ").any { it.startsWith(typed) }
        }
    }

    fun duration(seconds: Long): String {
        val s = seconds.coerceAtLeast(0)
        val tail = "%02d:%02d".format(s / 60 % 60, s % 60)
        return if (s >= 3600) "${s / 3600}:$tail" else tail
    }
}
