package io.github.deskezz_exe.videostudio.ui.devmode

/** Keeps the last [capacity] lines. Safe to fill from any thread. */
class LogBuffer(private val capacity: Int) {
    private val lines = ArrayDeque<String>()

    @Synchronized
    fun add(line: String) {
        if (lines.size == capacity) lines.removeFirst()
        // Colours and cursor movement are of no use in a plain text view.
        lines.addLast(line.replace(ESCAPE_SEQUENCE, ""))
    }

    @Synchronized
    fun clear() = lines.clear()

    @Synchronized
    fun snapshot(): List<String> = lines.toList()

    private companion object {
        val ESCAPE_SEQUENCE = Regex("\u001B\\[[0-9;?]*[A-Za-z]")
    }
}
