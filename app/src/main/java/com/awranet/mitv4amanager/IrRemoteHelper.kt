package com.awranet.mitv4amanager

import android.content.Context
import android.hardware.ConsumerIrManager

enum class IrButton(
    val label: String,
    val device: Int,
    val function: Int,
    val adbKeyCode: Int,
    val altDevice: Int? = null,
    val altFunction: Int? = null
) {
    POWER("Power", 0x3C, 0xCC, 26, altDevice = 0x86, altFunction = 0xEA),
    INPUT("Input", 0x86, 0x01, 178),
    MUTE("Mute", 0x86, 0xA1, 164),
    UP("Atas", 0x86, 0x05, 19),
    DOWN("Bawah", 0x86, 0x06, 20),
    LEFT("Kiri", 0x86, 0x0B, 21),
    RIGHT("Kanan", 0x86, 0x0C, 22),
    OK("OK", 0x86, 0x0D, 23),
    BACK("Back", 0x86, 0x07, 4),
    HOME("Home", 0x86, 0x08, 3),
    MENU("Menu", 0x86, 0x04, 82),
    VOL_UP("Vol +", 0x86, 0x0E, 24),
    VOL_DOWN("Vol -", 0x86, 0x0F, 25),
    CH_UP("CH +", 0x86, 0x30, 166),
    CH_DOWN("CH -", 0x86, 0x33, 167),
    REW("Rewind", 0x86, 0xA8, 89),
    PLAY_PAUSE("Play/Pause", 0x86, 0x0D, 85),
    FWD("Forward", 0x86, 0xA7, 90),
    NUM_1("1", 0x86, 0xC1, 8),
    NUM_2("2", 0x86, 0xC2, 9),
    NUM_3("3", 0x86, 0xC3, 10),
    NUM_4("4", 0x86, 0xC4, 11),
    NUM_5("5", 0x86, 0xC5, 12),
    NUM_6("6", 0x86, 0xC6, 13),
    NUM_7("7", 0x86, 0xC7, 14),
    NUM_8("8", 0x86, 0xC8, 15),
    NUM_9("9", 0x86, 0xC9, 16),
    NUM_0("0", 0x86, 0xCA, 7)
}

class IrRemoteHelper(context: Context) {
    private val irManager: ConsumerIrManager? =
        context.getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager

    fun hasIrEmitter(): Boolean {
        return try {
            irManager?.hasIrEmitter() == true
        } catch (_: Throwable) {
            false
        }
    }

    /**
     * Protokol Xiaomi IR (varian RC-MM, 36 kHz):
     * {36k,290,msb}<2,-2|2,-3|2,-4|2,-5>(1000u,-2,D:8,F:8,C:4,2,^30m)
     * C = (D>>4) ^ (D&0xF) ^ (F>>4) ^ (F&0xF)
     */
    private fun encodeXiaomiIr(device: Int, function: Int): IntArray {
        val d = device and 0xFF
        val f = function and 0xFF
        val checksum = ((d shr 4) xor (d and 0xF) xor (f shr 4) xor (f and 0xF)) and 0xF
        val payload20 = (d shl 12) or (f shl 4) or checksum

        val unit = 290
        val pattern = ArrayList<Int>(24)
        // Header: 1000us mark, 580us space
        pattern.add(1000)
        pattern.add(2 * unit)

        // 20 bit dikirim 2 bit per simbol (MSB first, 10 simbol)
        for (shift in 18 downTo 0 step 2) {
            val dibit = (payload20 shr shift) and 0x3
            val spaceUnits = 2 + dibit // 00->2, 01->3, 10->4, 11->5
            pattern.add(2 * unit)
            pattern.add(spaceUnits * unit)
        }

        // Trailer
        pattern.add(2 * unit)
        pattern.add(10000)
        return pattern.toIntArray()
    }

    fun sendButton(button: IrButton): String {
        val mgr = irManager ?: throw IllegalStateException("Layanan Infrared tidak tersedia di HP ini.")
        if (!hasIrEmitter()) {
            throw IllegalStateException("HP ini tidak memiliki hardware IR Blaster.")
        }
        val pattern = encodeXiaomiIr(button.device, button.function)
        mgr.transmit(36000, pattern)
        if (button.altDevice != null && button.altFunction != null) {
            val altPattern = encodeXiaomiIr(button.altDevice, button.altFunction)
            mgr.transmit(36000, altPattern)
        }
        return "Sinyal IR '${button.label}' terkirim (36 kHz Xiaomi IR)."
    }
}
