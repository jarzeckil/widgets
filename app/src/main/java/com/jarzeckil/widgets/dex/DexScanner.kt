package com.jarzeckil.widgets.dex

import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Minimal read-only DEX reader, just enough to answer one question about another app:
 * "which string constants are loaded by the methods that also load [anchor]?".
 *
 * The Claude app reads its widget/launch mode from an intent extra and compares it with
 * string constants (enum names such as `BELL_MODE`). Every method that loads one known
 * constant usually loads its siblings too, so this recovers the full list of modes from
 * the installed APK without hard-coding guesses.
 *
 * Format reference: https://source.android.com/docs/core/runtime/dex-format
 */
class DexScanner(bytes: ByteArray) {
    init {
        require(bytes.size >= 0x70 && bytes[0] == 'd'.code.toByte() && bytes[1] == 'e'.code.toByte() &&
            bytes[2] == 'x'.code.toByte()) { "Not a DEX file" }
    }

    private val buf: ByteBuffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
    private val stringIdsSize = buf.getInt(0x38)
    private val stringIdsOff = buf.getInt(0x3C)
    private val classDefsSize = buf.getInt(0x60)
    private val classDefsOff = buf.getInt(0x64)

    /** All string constants of this file that start with [prefix]. */
    fun stringsWithPrefix(prefix: String): Set<String> {
        val prefixBytes = prefix.toByteArray(Charsets.UTF_8)
        val result = mutableSetOf<String>()
        for (index in 0 until stringIdsSize) {
            if (stringDataStartsWith(index, prefixBytes)) result += string(index)
        }
        return result
    }

    /**
     * String constants loaded by any method whose bytecode also loads [anchor].
     * Returns an empty set when the file does not contain [anchor] at all.
     */
    fun constStringsInMethodsUsing(anchor: String): Set<String> {
        val anchorIndex = indexOf(anchor) ?: return emptySet()
        val result = mutableSetOf<String>()
        forEachCodeItem { insnsStart, insnsUnits ->
            val loaded = constStringIndices(insnsStart, insnsUnits)
            if (anchorIndex in loaded) loaded.forEach { result += string(it) }
        }
        return result
    }

    private fun indexOf(value: String): Int? {
        val wanted = value.toByteArray(Charsets.UTF_8)
        for (index in 0 until stringIdsSize) {
            if (stringDataEquals(index, wanted)) return index
        }
        return null
    }

    /** Calls [block] with the start offset and length (in 16-bit units) of every method body. */
    private fun forEachCodeItem(block: (insnsStart: Int, insnsUnits: Int) -> Unit) {
        for (classIndex in 0 until classDefsSize) {
            val classDataOff = buf.getInt(classDefsOff + classIndex * 32 + 24)
            if (classDataOff == 0) continue
            val reader = Uleb(classDataOff)
            val staticFields = reader.next()
            val instanceFields = reader.next()
            val directMethods = reader.next()
            val virtualMethods = reader.next()
            repeat((staticFields + instanceFields) * 2) { reader.next() }
            repeat(directMethods + virtualMethods) {
                reader.next() // method_idx_diff
                reader.next() // access_flags
                val codeOff = reader.next()
                if (codeOff != 0) {
                    val insnsUnits = buf.getInt(codeOff + 12)
                    block(codeOff + 16, insnsUnits)
                }
            }
        }
    }

    /**
     * Indices loaded by `const-string` (0x1a, 16-bit index) and `const-string/jumbo`
     * (0x1b, 32-bit index). Instructions are walked by their real widths, so operands are
     * never mistaken for opcodes.
     */
    private fun constStringIndices(insnsStart: Int, insnsUnits: Int): Set<Int> {
        val result = mutableSetOf<Int>()
        var unit = 0
        while (unit < insnsUnits) {
            val word = buf.getShort(insnsStart + unit * 2).toInt() and 0xFFFF
            val opcode = word and 0xFF
            when (opcode) {
                0x1A -> result += buf.getShort(insnsStart + (unit + 1) * 2).toInt() and 0xFFFF
                0x1B -> result += buf.getInt(insnsStart + (unit + 1) * 2)
            }
            val width = if (opcode == 0x00) {
                payloadWidth(word, insnsStart + unit * 2) ?: 1
            } else {
                OPCODE_WIDTHS[opcode]
            }
            unit += maxOf(width, 1)
        }
        return result
    }

    /** Width in units of the data payloads that follow `nop` (switch tables, array data). */
    private fun payloadWidth(word: Int, offset: Int): Int? = when (word) {
        0x0100 -> 4 + (buf.getShort(offset + 2).toInt() and 0xFFFF) * 2 // packed-switch
        0x0200 -> 2 + (buf.getShort(offset + 2).toInt() and 0xFFFF) * 4 // sparse-switch
        0x0300 -> { // fill-array-data
            val elementWidth = buf.getShort(offset + 2).toInt() and 0xFFFF
            val size = buf.getInt(offset + 4)
            4 + ((size.toLong() * elementWidth + 1) / 2).toInt()
        }
        else -> null
    }

    private fun stringDataOffset(index: Int): Int {
        val dataOff = buf.getInt(stringIdsOff + index * 4)
        return Uleb(dataOff).let { it.next(); it.position } // skip utf16_size
    }

    private fun stringDataEquals(index: Int, wanted: ByteArray): Boolean {
        val start = stringDataOffset(index)
        for (i in wanted.indices) if (buf.get(start + i) != wanted[i]) return false
        return buf.get(start + wanted.size) == 0.toByte()
    }

    private fun stringDataStartsWith(index: Int, prefix: ByteArray): Boolean {
        val start = stringDataOffset(index)
        for (i in prefix.indices) if (buf.get(start + i) != prefix[i]) return false
        return true
    }

    /** Decodes MUTF-8; enough for the ASCII constants this app looks for. */
    private fun string(index: Int): String {
        val start = stringDataOffset(index)
        var end = start
        while (buf.get(end) != 0.toByte()) end++
        val bytes = ByteArray(end - start) { buf.get(start + it) }
        return String(bytes, Charsets.UTF_8)
    }

    private inner class Uleb(var position: Int) {
        fun next(): Int {
            var result = 0
            var shift = 0
            while (true) {
                val byte = buf.get(position++).toInt() and 0xFF
                result = result or ((byte and 0x7F) shl shift)
                if (byte and 0x80 == 0) return result
                shift += 7
            }
        }
    }

    private companion object {
        /** Instruction widths in 16-bit units, indexed by opcode (Dalvik bytecode formats). */
        val OPCODE_WIDTHS: IntArray = IntArray(256) { 1 }.also { w ->
            fun set(width: Int, vararg ops: Int) = ops.forEach { w[it] = width }
            fun range(width: Int, from: Int, to: Int) = (from..to).forEach { w[it] = width }
            set(2, 0x02, 0x05, 0x08, 0x13, 0x15, 0x16, 0x19, 0x1A, 0x1C, 0x1F, 0x20, 0x22, 0x23)
            set(3, 0x03, 0x06, 0x09, 0x14, 0x17, 0x1B, 0x24, 0x25, 0x26, 0x2A, 0x2B, 0x2C)
            set(5, 0x18)
            set(2, 0x29)
            range(2, 0x2D, 0x3D) // cmp*, if-*
            range(2, 0x44, 0x6D) // aget/aput/iget/iput/sget/sput
            range(3, 0x6E, 0x78) // invoke-*, invoke-*/range
            range(2, 0x90, 0xAF) // binop
            range(2, 0xD0, 0xE2) // binop/lit16, binop/lit8
            set(4, 0xFA, 0xFB) // invoke-polymorphic
            set(3, 0xFC, 0xFD) // invoke-custom
            set(2, 0xFE, 0xFF) // const-method-handle, const-method-type
        }
    }
}
