package dev.phoneserver

/**
 * Encodes the set of modules that were running before safe mode, so leaving safe mode turns the
 * same ones back on rather than all of them. Pure and Android-free so it is unit-tested.
 */
object EmergencyCore {
    fun encode(ids: List<String>): String =
        ids.map { it.trim() }.filter { it.isNotEmpty() }.distinct().joinToString("\n")

    fun decode(text: String?): List<String> =
        text.orEmpty().lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.distinct().toList()
}
