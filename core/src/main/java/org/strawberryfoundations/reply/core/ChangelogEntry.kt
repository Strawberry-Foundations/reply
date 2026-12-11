package org.strawberryfoundations.reply.core

data class ChangelogEntry(
    val version: String,
    val date: String,
    val changes: List<String>
)
