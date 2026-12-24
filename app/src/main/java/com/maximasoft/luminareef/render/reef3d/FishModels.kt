package com.maximasoft.luminareef.render.reef3d

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/** Skin recipe handed to the bake shader. Colours are sRGB. */
class Skin(
    val pat: Int, val back: Int, val base: Int, val belly: Int, val p1: Int, val p2: Int,
    val fin: Int, val finEdge: Int, val tail: Int = fin,
    /** Scale rows along the body; 0 = smooth skin. */
    val scales: Float = 34f, val shine: Float = 0.6f, val finPat: Int = 0, val finAlpha: Float = 0.62f,
    val eye: Int = 0xC9A24A,
)

/** [h] = fin height (or length) at even steps from front to back, in body-total-length units. */
class FinSpec(val kind: Int, val s0: Float, val s1: Float, val h: FloatArray, val sweep: Float = 0.5f, val rag: Float = 0f)

class TailSpec(val len: Float, val spread: Float, val shape: Int)

class FishSpec(
    val body: Float, val hT: Float, val hB: Float, val ped: Float, val wid: Float, val skin: Skin,
    val dorsal: FinSpec?, val anal: FinSpec?, val tail: TailSpec,
    val smT: Float = 0.38f, val smB: Float = 0.38f, val blT: Float = 0.62f, val blB: Float = 0.62f,
    val eT: Float = 1f, val eB: Float = 1f,
    val eyeS: Float = 0.13f, val eyeV: Float = 0.4f, val eyeR: Float = 0.022f,
    val pect: Float = 0.12f, val pelv: Float = 0.09f, val pectW: Float = 0.6f, val dorsal2: FinSpec? = null,
)

/** Every species as a real 3D body: lofted cross-sections, membranous fins and separate eyes. */
object FishModels {
    const val PART_BODY = 0f; const val PART_FIN = 1f; const val PART_EYE = 2f; const val PART_PECT = 3f
    const val PART_BELL = 4f; const val PART_TENT = 5f; const val PART_TAIL = 6f

    private const val F_FORK = 0; private const val F_FAN = 1; private const val F_ROUND = 2
    private const val F_VEIL = 3; private const val F_LYRE = 4; private const val F_DELTA = 5

    private fun d(s0: Float, s1: Float, sweep: Float, vararg h: Float) = FinSpec(0, s0, s1, h, sweep)
    private fun a(s0: Float, s1: Float, sweep: Float, vararg h: Float) = FinSpec(1, s0, s1, h, sweep)

    fun spec(id: String, v: Int): FishSpec? = when (id) {
        "goldfish" -> {
            val c = arrayOf(intArrayOf(0xC2480A, 0xF07C14, 0xFFC26A), intArrayOf(0xA82410, 0xE24A1C, 0xF7A070), intArrayOf(0xC98A1C, 0xF2B93A, 0xFFE9B0), intArrayOf(0xE4562A, 0xF6EDE4, 0xFFF8F0))[v % 4]
            FishSpec(0.66f, 0.150f, 0.158f, 0.036f, 0.62f, Skin(if (v == 3) 10 else 1, c[0], c[1], c[2], 0xD63A12, 0xFFD08A, c[1], 0xFFE0B0, scales = 26f, shine = 0.85f, finAlpha = 0.5f),
                d(0.36f, 0.82f, 0.55f, 0.02f, 0.12f, 0.115f, 0.09f, 0.06f, 0.035f), a(0.74f, 0.9f, 0.9f, 0.02f, 0.075f, 0.06f, 0.03f), TailSpec(0.34f, 0.17f, F_FAN),
                smT = 0.42f, smB = 0.45f, blT = 0.66f, blB = 0.6f, eyeS = 0.13f, eyeR = 0.024f)
        }
        "neon" -> FishSpec(0.79f, 0.092f, 0.098f, 0.032f, 0.48f, Skin(2, 0x4A5238, 0x9BA89A, 0xDDE6E4, 0x18B8FF, 0xE8182E, 0xC8D4D8, 0xE8F0F4, scales = 34f, shine = 1f, finAlpha = 0.22f),
            d(0.44f, 0.6f, 0.75f, 0.02f, 0.11f, 0.08f, 0.04f), a(0.6f, 0.88f, 0.6f, 0.02f, 0.075f, 0.05f, 0.03f, 0.02f), TailSpec(0.21f, 0.115f, F_FORK),
            eyeS = 0.115f, eyeR = 0.0285f, pect = 0.09f, pelv = 0.06f)
        "guppy" -> {
            val t = intArrayOf(0xE0203E, 0x1C62E8, 0xF07C10, 0x8A34DC)[v % 4]; val t2 = intArrayOf(0x1C62E8, 0xF0B010, 0xE0203E, 0x20C8D0)[v % 4]
            FishSpec(0.52f, 0.058f, 0.068f, 0.032f, 0.62f, Skin(3, 0x5E665C, 0xA8B2A4, 0xE6E8DC, t, t2, 0xD8DCD4, t, tail = t, scales = 26f, shine = 0.9f, finPat = 2, finAlpha = 0.72f),
                d(0.5f, 0.66f, 1.1f, 0.02f, 0.1f, 0.12f, 0.09f), a(0.62f, 0.76f, 0.9f, 0.01f, 0.05f, 0.04f), TailSpec(0.48f, 0.23f, F_DELTA),
                eyeS = 0.12f, eyeR = 0.021f, pect = 0.07f, pelv = 0.04f)
        }
        "danio" -> FishSpec(0.8f, 0.07f, 0.085f, 0.03f, 0.55f, Skin(4, 0x5C6654, 0xE0D3A0, 0xF4F0E2, 0x1C3A8C, 0xD8C070, 0xD8DCC8, 0xF0F0E0, scales = 40f, shine = 0.95f, finPat = 7, finAlpha = 0.3f),
            d(0.56f, 0.7f, 0.8f, 0.015f, 0.085f, 0.07f, 0.04f), a(0.62f, 0.88f, 0.5f, 0.02f, 0.085f, 0.07f, 0.04f), TailSpec(0.2f, 0.09f, F_FORK), smT = 0.45f, smB = 0.42f,
            eyeS = 0.1f, eyeR = 0.021f, pect = 0.1f, pelv = 0.05f)
        "clown" -> FishSpec(0.78f, 0.158f, 0.155f, 0.062f, 0.42f, Skin(5, 0xC8420A, 0xF36A10, 0xFF9238, 0xFDFCF8, 0x0C0A0A, 0xF06A12, 0x0A0A0C, scales = 44f, shine = 0.35f, finPat = 1, finAlpha = 0.93f, eye = 0xE07A20),
            d(0.26f, 0.88f, 0.35f, 0.03f, 0.075f, 0.07f, 0.055f, 0.075f, 0.09f, 0.05f), a(0.62f, 0.9f, 0.5f, 0.03f, 0.085f, 0.09f, 0.05f), TailSpec(0.22f, 0.12f, F_ROUND),
            blT = 0.55f, blB = 0.55f, eyeS = 0.14f, eyeR = 0.026f, pect = 0.15f, pelv = 0.11f, pectW = 0.95f)
        "angel" -> {
            val m = arrayOf(intArrayOf(0x8A8F86, 0xCDD2CC, 0xF0F2EE), intArrayOf(0xB07818, 0xE4BE68, 0xF6EBCB), intArrayOf(0x121216, 0x26262C, 0x3A3A42), intArrayOf(0x9AA0A0, 0xE4E8E8, 0xFFFFFF))[v % 4]
            FishSpec(0.6f, 0.215f, 0.215f, 0.045f, 0.2f, Skin(if (v == 2) 0 else 6, m[0], m[1], m[2], 0x15151A, 0xC87028, m[1], m[0], scales = 48f, shine = 0.9f, finPat = 5, finAlpha = 0.5f, eye = 0xC8402A),
                d(0.36f, 0.86f, 1.15f, 0.02f, 0.1f, 0.28f, 0.2f, 0.09f, 0.04f), a(0.4f, 0.86f, 1.15f, 0.02f, 0.12f, 0.3f, 0.2f, 0.09f, 0.04f), TailSpec(0.38f, 0.17f, F_LYRE),
                smT = 0.55f, smB = 0.52f, blT = 0.95f, blB = 0.85f, eT = 0.8f, eB = 0.8f, eyeS = 0.17f, eyeV = 0.42f, eyeR = 0.027f, pect = 0.13f, pelv = 0.34f, pectW = 0.5f)
        }
        "betta" -> {
            val m = arrayOf(intArrayOf(0x6A0614, 0xB80E22, 0xD83A3A), intArrayOf(0x0A1660, 0x1A3AC0, 0x3A78E0), intArrayOf(0x34106A, 0x6420B4, 0x9A50D8), intArrayOf(0xD8C8CC, 0xF2ECEE, 0xFFFFFF))[v % 4]
            val f = intArrayOf(0xC01024, 0x1C40D8, 0x7428CC, 0xF05A84)[v % 4]
            FishSpec(0.47f, 0.066f, 0.07f, 0.045f, 0.62f, Skin(7, m[0], m[1], m[2], intArrayOf(0xFF7060, 0x30D0FF, 0xE080FF, 0xFFC0D0)[v % 4], 0, f, intArrayOf(0xF05050, 0x50C8FF, 0xC870FF, 0xFFD8E4)[v % 4], scales = 32f, shine = 1f, finPat = 4, finAlpha = 0.74f),
                d(0.42f, 0.86f, 1.3f, 0.03f, 0.16f, 0.24f, 0.25f, 0.2f, 0.12f), a(0.32f, 0.98f, 0.95f, 0.03f, 0.12f, 0.19f, 0.25f, 0.28f, 0.24f), TailSpec(0.52f, 0.32f, F_VEIL),
                blT = 0.75f, blB = 0.68f, eyeS = 0.12f, eyeR = 0.0175f, pect = 0.07f, pelv = 0.15f, pectW = 0.7f)
        }
        "corydoras" -> FishSpec(0.76f, 0.135f, 0.085f, 0.038f, 0.72f, Skin(8, 0x4A4234, 0xA8967A, 0xEBDCC6, 0x2C261C, 0x6A8A6A, 0xC8B89C, 0xE8DCC4, scales = 0f, shine = 0.7f, finPat = 5, finAlpha = 0.5f),
            d(0.34f, 0.54f, 0.7f, 0.03f, 0.14f, 0.13f, 0.08f, 0.04f), a(0.72f, 0.84f, 0.8f, 0.02f, 0.06f, 0.04f), TailSpec(0.24f, 0.125f, F_FORK),
            smT = 0.34f, smB = 0.28f, blT = 0.8f, blB = 0.45f, eyeS = 0.17f, eyeV = 0.3f, eyeR = 0.022f, pect = 0.13f, pelv = 0.08f)
        "tang" -> FishSpec(0.77f, 0.205f, 0.2f, 0.035f, 0.26f, Skin(9, 0x0A2C9C, 0x1450E0, 0x2E74F0, 0x060818, 0xFFD012, 0x1246D0, 0x05060F, tail = 0xFFD012, scales = 0f, shine = 0.35f, finPat = 3, finAlpha = 0.95f, eye = 0x20202A),
            d(0.24f, 0.97f, 0.3f, 0.02f, 0.06f, 0.068f, 0.068f, 0.066f, 0.055f, 0.03f), a(0.42f, 0.97f, 0.3f, 0.02f, 0.055f, 0.06f, 0.055f, 0.03f), TailSpec(0.23f, 0.17f, F_FORK),
            smT = 0.46f, smB = 0.46f, blT = 0.82f, blB = 0.75f, eT = 0.75f, eB = 0.75f, eyeS = 0.18f, eyeV = 0.3f, eyeR = 0.021f, pect = 0.15f, pelv = 0.1f)
        "rainbow" -> FishSpec(0.79f, 0.15f, 0.155f, 0.04f, 0.32f, Skin(11, 0x28508C, 0x4A90C8, 0xBCC8B8, 0x2468C8, 0xF07414, 0xF08020, 0xFFB050, tail = 0xF07818, scales = 34f, shine = 1f, finPat = 0, finAlpha = 0.55f),
            d(0.56f, 0.92f, 0.5f, 0.02f, 0.07f, 0.06f, 0.05f, 0.035f), a(0.46f, 0.93f, 0.4f, 0.02f, 0.065f, 0.06f, 0.05f, 0.03f), TailSpec(0.21f, 0.12f, F_FORK),
            smT = 0.5f, smB = 0.48f, blT = 0.9f, blB = 0.8f, eyeS = 0.11f, eyeR = 0.024f, pect = 0.12f, dorsal2 = d(0.42f, 0.52f, 0.8f, 0.02f, 0.06f, 0.04f))
        "koi" -> FishSpec(0.8f, 0.098f, 0.095f, 0.04f, 0.86f, Skin(10, 0xE8DCD0, 0xF6F0E8, 0xFFFFFF, intArrayOf(0xD8330E, 0xE8680C, 0xC41C1C, 0xE89410)[v % 4], 0x15120F, 0xF4EAE0, 0xFFFFFF, scales = 40f, shine = 0.55f, finAlpha = 0.55f),
            d(0.36f, 0.72f, 0.6f, 0.02f, 0.085f, 0.075f, 0.055f, 0.045f, 0.035f), a(0.76f, 0.87f, 0.9f, 0.02f, 0.06f, 0.04f), TailSpec(0.22f, 0.115f, F_FORK),
            smT = 0.36f, smB = 0.36f, blT = 0.68f, blB = 0.5f, eyeS = 0.105f, eyeV = 0.38f, eyeR = 0.0125f, pect = 0.14f, pelv = 0.09f, pectW = 0.9f)
        "discus" -> {
            val m = arrayOf(intArrayOf(0x9A1E10, 0xD23A1C, 0xF07040), intArrayOf(0x0E4A70, 0x1A78A8, 0x50B0C8), intArrayOf(0xA06008, 0xDC9414, 0xF4C860), intArrayOf(0x125238, 0x1E8456, 0x70C090))[v % 4]
            FishSpec(0.76f, 0.3f, 0.3f, 0.055f, 0.17f, Skin(12, m[0], m[1], m[2], 0x36C8F0, 0x101014, m[1], 0x30B0E0, scales = 56f, shine = 0.7f, finPat = 6, finAlpha = 0.85f, eye = 0xD02818),
                d(0.3f, 0.95f, 0.45f, 0.02f, 0.06f, 0.075f, 0.09f, 0.1f, 0.05f), a(0.38f, 0.95f, 0.45f, 0.02f, 0.06f, 0.075f, 0.09f, 0.1f, 0.05f), TailSpec(0.24f, 0.14f, F_FAN),
                smT = 0.52f, smB = 0.52f, blT = 0.68f, blB = 0.7f, eT = 0.6f, eB = 0.6f, eyeS = 0.17f, eyeV = 0.4f, eyeR = 0.029f, pect = 0.15f, pelv = 0.2f, pectW = 0.7f)
        }
        "butterfly" -> FishSpec(0.8f, 0.255f, 0.245f, 0.05f, 0.18f, Skin(13, 0xD8A000, 0xFFD21C, 0xFFF0A0, 0x0E0E10, 0xFFFFFF, 0xFFCE18, 0xFFF4C0, scales = 40f, shine = 0.3f, finPat = 0, finAlpha = 0.92f),
            d(0.36f, 0.97f, 0.35f, 0.04f, 0.075f, 0.08f, 0.085f, 0.09f, 0.045f), a(0.5f, 0.97f, 0.35f, 0.03f, 0.08f, 0.09f, 0.08f, 0.04f), TailSpec(0.2f, 0.12f, F_FAN),
            smT = 0.56f, smB = 0.54f, blT = 1.25f, blB = 1.15f, eT = 0.6f, eB = 0.6f, eyeS = 0.21f, eyeV = 0.42f, eyeR = 0.024f, pect = 0.13f, pelv = 0.13f)
        "gramma" -> FishSpec(0.78f, 0.118f, 0.12f, 0.05f, 0.48f, Skin(14, 0x4A128C, 0x8A28D8, 0xB468F0, 0x8A28D8, 0xFFC810, 0xA850E0, 0xFFE060, tail = 0xFFC814, scales = 42f, shine = 0.5f, finPat = 0, finAlpha = 0.8f),
            d(0.26f, 0.93f, 0.6f, 0.03f, 0.06f, 0.055f, 0.06f, 0.09f, 0.05f), a(0.56f, 0.93f, 0.6f, 0.02f, 0.06f, 0.08f, 0.05f), TailSpec(0.24f, 0.13f, F_LYRE),
            eyeS = 0.13f, eyeR = 0.026f, pect = 0.12f, pelv = 0.15f)
        "lion" -> FishSpec(0.76f, 0.125f, 0.12f, 0.05f, 0.55f, Skin(15, 0x5A1C10, 0x9A3A20, 0xE8CDB8, 0xF4E8DC, 0x6A1A10, 0xE8C8B0, 0x7A2A18, scales = 46f, shine = 0.25f, finPat = 8, finAlpha = 0.6f),
            FinSpec(0, 0.2f, 0.68f, floatArrayOf(0.12f, 0.24f, 0.29f, 0.3f, 0.29f, 0.24f, 0.16f, 0.08f), 0.4f, 1f), a(0.66f, 0.86f, 0.7f, 0.03f, 0.1f, 0.11f, 0.06f), TailSpec(0.24f, 0.13f, F_ROUND),
            smT = 0.34f, smB = 0.36f, blT = 0.7f, blB = 0.55f, eyeS = 0.17f, eyeV = 0.28f, eyeR = 0.02f, pect = 0.42f, pelv = 0.2f, pectW = 1.9f, dorsal2 = d(0.7f, 0.92f, 0.7f, 0.03f, 0.11f, 0.12f, 0.06f))
        "mandarin" -> FishSpec(0.79f, 0.108f, 0.095f, 0.05f, 0.85f, Skin(16, 0x0A3C9C, 0x1264C8, 0x30B0B8, 0xF46A08, 0x0A9C80, 0x1470D0, 0xF07010, tail = 0xF06A10, scales = 0f, shine = 0.3f, finPat = 6, finAlpha = 0.92f, eye = 0xE05010),
            FinSpec(0, 0.24f, 0.42f, floatArrayOf(0.1f, 0.2f, 0.15f, 0.08f, 0.04f), 0.5f, 0.3f), a(0.56f, 0.94f, 0.5f, 0.03f, 0.08f, 0.085f, 0.08f, 0.05f), TailSpec(0.24f, 0.12f, F_ROUND),
            smT = 0.26f, smB = 0.28f, blT = 0.55f, blB = 0.45f, eyeS = 0.14f, eyeV = 0.2f, eyeR = 0.024f, pect = 0.17f, pelv = 0.16f, pectW = 1.3f, dorsal2 = d(0.48f, 0.94f, 0.5f, 0.03f, 0.11f, 0.12f, 0.12f, 0.07f))
        "lantern" -> FishSpec(0.8f, 0.095f, 0.09f, 0.032f, 0.5f, Skin(17, 0x080E1C, 0x18263E, 0x3A5070, 0x50FFE8, 0x0A1426, 0x3A506C, 0x5078A0, scales = 30f, shine = 1f, finAlpha = 0.3f, eye = 0x406080),
            d(0.42f, 0.6f, 0.7f, 0.02f, 0.09f, 0.07f, 0.03f), a(0.6f, 0.85f, 0.6f, 0.02f, 0.07f, 0.05f, 0.03f), TailSpec(0.2f, 0.11f, F_FORK),
            smT = 0.28f, smB = 0.3f, blT = 0.5f, blB = 0.5f, eyeS = 0.12f, eyeR = 0.04f, pect = 0.13f, pelv = 0.07f)
        "spirit_koi" -> FishSpec(0.72f, 0.09f, 0.088f, 0.038f, 0.84f, Skin(18, 0x8CC8E0, 0xD8F0FA, 0xFFFFFF, 0x50E8FF, 0xA878FF, 0xB8ECFF, 0xE8FAFF, scales = 38f, shine = 1f, finPat = 4, finAlpha = 0.45f, eye = 0x60D8FF),
            d(0.34f, 0.76f, 0.9f, 0.03f, 0.1f, 0.11f, 0.09f, 0.07f), a(0.74f, 0.9f, 1.1f, 0.02f, 0.09f, 0.07f), TailSpec(0.3f, 0.17f, F_VEIL),
            smT = 0.36f, smB = 0.36f, blT = 0.68f, blB = 0.5f, eyeS = 0.105f, eyeR = 0.0135f, pect = 0.17f, pelv = 0.12f, pectW = 0.9f)
        "puffer" -> FishSpec(0.8f, 0.2f, 0.225f, 0.045f, 0.92f, Skin(19, 0x5C7A1C, 0xC8C83C, 0xFBF8EC, 0x1E2410, 0xE8E070, 0xD8D070, 0xF0ECC0, scales = 0f, shine = 0.35f, finAlpha = 0.45f, eye = 0x38C0A8),
            d(0.76f, 0.88f, 0.9f, 0.02f, 0.1f, 0.09f, 0.04f), a(0.78f, 0.88f, 0.9f, 0.02f, 0.085f, 0.07f), TailSpec(0.2f, 0.09f, F_ROUND),
            smT = 0.4f, smB = 0.46f, blT = 0.6f, blB = 0.7f, eT = 1.3f, eB = 1.5f, eyeS = 0.2f, eyeV = 0.27f, eyeR = 0.036f, pect = 0.1f, pelv = 0f, pectW = 1.3f)
        "axolotl" -> {
            val m = arrayOf(intArrayOf(0xE8A8AC, 0xF6CCCC, 0xFFE8E4), intArrayOf(0x3A3C2C, 0x5C5C44, 0x8A8468), intArrayOf(0xD8B040, 0xF0D47C, 0xFFF0C8), intArrayOf(0x202028, 0x363640, 0x50505C))[v % 4]
            FishSpec(0.6f, 0.062f, 0.06f, 0.036f, 1.05f, Skin(20, m[0], m[1], m[2], 0xC03850, m[0], m[1], m[2], scales = 0f, shine = 0.5f, finPat = 9, finAlpha = 0.8f, eye = 0x2A2A30),
                d(0.55f, 1f, 0.25f, 0.01f, 0.03f, 0.045f, 0.055f), a(0.8f, 1f, 0.25f, 0.01f, 0.03f, 0.045f), TailSpec(0.42f, 0.09f, 6),
                smT = 0.24f, smB = 0.3f, blT = 0.4f, blB = 0.4f, eT = 0.8f, eB = 0.8f, eyeS = 0.09f, eyeV = 0.27f, eyeR = 0.0085f, pect = 0f, pelv = 0f)
        }
        else -> null
    }

    private fun profile(s: Float, h: Float, sm: Float, bl: Float, e: Float, ped: Float): Float =
        if (s < sm) h * sin(PIF / 2f * s / sm).coerceAtLeast(0f).pow(if (bl > 1f) bl else bl * 0.8f)
        else { val t = (s - sm) / (1f - sm); ped + (h - ped) * cos(PIF / 2f * t).coerceAtLeast(0f).pow(e) }

    private class Shape(val f: FishSpec) {
        val xT = 0.5f - f.body
        val halfW = max(f.hT, f.hB) * f.wid
        fun x(s: Float) = 0.5f - s * f.body
        fun top(s: Float) = profile(s, f.hT, f.smT, f.blT, f.eT, f.ped)
        fun bot(s: Float) = profile(s, f.hB, f.smB, f.blB, f.eB, f.ped)
        fun wid(s: Float) = min(profile(s, halfW, 0.3f, 0.5f, 1.05f, f.ped * 0.42f), (top(s) + bot(s)) * 0.62f)
        /** Skin point: v 0 = back, 1 = belly; side = +-1. */
        fun at(s: Float, v: Float, side: Float, o: V3 = V3()): V3 {
            val a = v * PIF
            val c = cos(a); val sn = sin(a)
            val y = (if (c > 0) top(s) else bot(s)) * c
            return o.set(x(s), y, wid(s) * sn.coerceAtLeast(0f).pow(0.92f) * side)
        }
    }

    private val cache = HashMap<String, Mesh>()

    /** Geometry only depends on the species; colour variants differ in the baked skin. */
    fun build(id: String): Mesh = when (id) {
        "jelly" -> jelly()
        "seahorse" -> seahorse()
        else -> fish(id, spec(id, 0) ?: spec("goldfish", 0)!!)
    }

    fun skin(id: String, v: Int): Skin = when (id) {
        "seahorse" -> {
            val m = arrayOf(intArrayOf(0xB07818, 0xE8B038, 0xFFE49A), intArrayOf(0x7A2C18, 0xC4582C, 0xF0A870), intArrayOf(0x4C5A28, 0x8A9A4C, 0xD0D898), intArrayOf(0x6A5A50, 0xB4A494, 0xF0E6D8))[v % 4]
            Skin(21, m[0], m[1], m[2], 0x4A2A10, 0xFFF2C8, m[1], m[2], scales = 0f, shine = 0.3f, finAlpha = 0.5f)
        }
        "jelly" -> {
            val m = arrayOf(intArrayOf(0xB8A0F0, 0xE070C8), intArrayOf(0x90D0F8, 0x6090F0), intArrayOf(0xF8B0C8, 0xF06878), intArrayOf(0xF8D8A8, 0xE89040))[v % 4]
            Skin(22, m[0], m[0], 0xFFFFFF, m[1], m[1], m[0], m[1], scales = 0f)
        }
        else -> spec(id, v)?.skin ?: spec("goldfish", 0)!!.skin
    }

    private fun fish(id: String, f: FishSpec): Mesh {
        val m = MeshBuilder()
        val sh = Shape(f)
        // body -------------------------------------------------------------
        m.a0 = PART_BODY; m.a1 = 0f; m.a2 = 0f
        m.surface(44, 32, true, attr = { _, w, _ ->
            m.r = 1f; m.g = 1f; m.b = 1f
            m.a2 = if (w < 0.5f) 1f else -1f
        }) { u, w, o ->
            val s = u.pow(1.35f)
            val v = if (w <= 0.5f) w * 2f else 2f - w * 2f
            sh.at(s, v, if (w <= 0.5f) 1f else -1f, o)
        }
        // tail peduncle continues under the tail fin as a small fleshy wedge
        fixBodyUv(m)
        eyes(m, sh, f)
        f.dorsal?.let { median(m, sh, it, true) }
        f.dorsal2?.let { median(m, sh, it, true) }
        f.anal?.let { median(m, sh, it, false) }
        tail(m, sh, f)
        for (side in intArrayOf(1, -1)) {
            if (f.pect > 0f) paired(m, sh, 0.27f, if (id == "tang" || id == "discus" || id == "angel" || id == "butterfly") 0.56f else 0.64f, side.toFloat(), f.pect, f.pect * f.pectW, if (id == "lion") 0.95f else 0.55f, 0.25f, f.pectW > 1.5f)
            if (f.pelv > 0f) paired(m, sh, 0.4f, 0.93f, side.toFloat(), f.pelv, f.pelv * (if (f.pelv > 0.18f) 0.22f else 0.6f), 0.16f, 0.75f, false)
        }
        if (id == "corydoras") barbels(m, sh)
        if (id == "axolotl") axolotl(m, sh)
        return m.build()
    }

    /** The loft stores uv.y over the full girth; skins are mirrored, so fold it in the shader via aux.z. */
    private fun fixBodyUv(@Suppress("UNUSED_PARAMETER") m: MeshBuilder) = Unit

    private fun eyes(m: MeshBuilder, sh: Shape, f: FishSpec) {
        for (side in floatArrayOf(1f, -1f)) {
            val c = sh.at(f.eyeS, f.eyeV, side)
            val e = 0.012f
            val n = (sh.at(f.eyeS + e, f.eyeV, side) - sh.at(f.eyeS - e, f.eyeV, side)).cross(sh.at(f.eyeS, f.eyeV + e, side) - sh.at(f.eyeS, f.eyeV - e, side)).norm()
            val nn = if (n.z * side < 0) n * -1f else n
            val t = V3(0f, 1f, 0f).cross(nn).norm(); val bt = nn.cross(t)
            m.a0 = PART_EYE; m.a1 = 0f; m.a2 = side
            val r = f.eyeR
            m.surface(10, 20, true) { u, w, o ->
                val th = u * PIF * 0.5f; val ph = w * 2 * PIF
                val rr = sin(th) * r; val h = cos(th) * r * 0.62f - r * 0.12f
                o.set(c.x + nn.x * h + (t.x * cos(ph) + bt.x * sin(ph)) * rr, c.y + nn.y * h + (t.y * cos(ph) + bt.y * sin(ph)) * rr, c.z + nn.z * h + (t.z * cos(ph) + bt.z * sin(ph)) * rr)
            }
        }
    }

    private fun sample(h: FloatArray, t: Float): Float {
        val p = t.coerceIn(0f, 1f) * (h.size - 1)
        val i = min(p.toInt(), h.size - 2); val fr = p - i
        val a = h[max(i - 1, 0)]; val b = h[i]; val c = h[i + 1]; val d = h[min(i + 2, h.size - 1)]
        return max(0f, b + 0.5f * fr * (c - a + fr * (2 * a - 5 * b + 4 * c - d + fr * (3 * (b - c) + d - a))))
    }

    /** Dorsal (top) or anal fin. uv.x = base to tip, uv.y = front to back in the lower half of the fin atlas. */
    private fun median(m: MeshBuilder, sh: Shape, fs: FinSpec, top: Boolean) {
        val sgn = if (top) 1f else -1f
        m.a0 = PART_FIN; m.a2 = 0f
        m.surface(12, 30, false, attr = { u, w, _ ->
            m.a1 = u * sample(fs.h, w) * 1.6f
            m.r = 1f; m.g = 1f; m.b = 1f
        }) { u, w, o ->
            val s = fs.s0 + (fs.s1 - fs.s0) * w
            val edge = (if (top) sh.top(s) else sh.bot(s)) * 0.93f
            var h = sample(fs.h, w)
            if (fs.rag > 0f) { val k = (w * 10f) % 1f; h *= 1f - fs.rag * 0.5f * sin(k * PIF) * u }
            val curl = sin(w * 5f + u * 2f) * 0.012f * u
            o.set(sh.x(s) - fs.sweep * h * u.pow(1.15f), sgn * (edge + h * u), curl)
        }
    }

    private fun tail(m: MeshBuilder, sh: Shape, f: FishSpec) {
        val t = f.tail
        m.a0 = PART_TAIL; m.a2 = 0f
        m.surface(16, 32, false, attr = { u, _, _ -> m.a1 = u * t.len * 0.9f; m.r = 1f; m.g = 1f; m.b = 1f }) { u, w, o ->
            val q = w * 2f - 1f            // -1 top .. 1 bottom
            val aq = kotlin.math.abs(q)
            val reach: Float; val spread: Float
            when (t.shape) {
                F_FORK -> { reach = 0.5f + 0.5f * aq.pow(1.5f); spread = q }
                F_LYRE -> { reach = 0.45f + 0.55f * aq.pow(3.2f); spread = q * (0.75f + 0.25f * aq) }
                F_FAN -> { reach = 0.82f + 0.18f * sin(aq * PIF * 0.9f); spread = q }
                F_ROUND -> { reach = (1f - 0.32f * aq * aq); spread = q }
                F_VEIL -> { reach = 0.9f + 0.1f * sin(q * 9f) - 0.24f * aq * aq + 0.12f * q; spread = q + 0.22f }
                F_DELTA -> { reach = 1f - 0.05f * q * q + 0.012f * sin(q * 21f); spread = q }
                else -> { reach = 1f - 0.86f * aq.pow(1.6f); spread = q }
            }
            val k = u.pow(0.82f)
            val y0 = -q * f.ped * 0.9f
            val y1 = -spread * t.spread
            val pleat = sin(q * 13f) * 0.006f * u + sin(q * 4f + 1f) * 0.02f * u * u * (if (t.shape == F_VEIL || t.shape == F_DELTA || t.shape == F_FAN) 1f else 0.35f)
            o.set(sh.xT + 0.018f - u * t.len * reach, if (t.shape == 6) y0 * (1f - u) + y1 * sin(min(1f, u * 1.7f) * PIF / 2f) * (1f - u * u * 0.75f) else y0 + (y1 - y0) * k, pleat)
        }
        if (t.shape == F_VEIL || t.shape == F_FAN) {
            // second, slightly open tail lobe gives fancy tails their depth
            m.surface(12, 24, false, attr = { u, _, _ -> m.a1 = u * t.len }) { u, w, o ->
                val q = w * 2f - 1f
                val reach = 0.78f + 0.1f * sin(q * 7f + 1f) - 0.18f * q * q
                o.set(sh.xT + 0.015f - u * t.len * reach, -q * f.ped * 0.7f + (-q * t.spread * 0.82f + q * f.ped * 0.7f) * u.pow(0.8f), 0.05f * u * u + sin(q * 9f) * 0.012f * u)
            }
        }
    }

    private fun paired(m: MeshBuilder, sh: Shape, s: Float, v: Float, side: Float, len: Float, width: Float, out: Float, down: Float, fan: Boolean) {
        val root = sh.at(s, v, side * 0.96f)
        m.a0 = PART_PECT; m.a2 = side
        m.surface(8, 14, false, attr = { u, _, _ -> m.a1 = u * len; m.r = 1f; m.g = 1f; m.b = 1f }) { u, w, o ->
            val q = w * 2f - 1f
            val reach = if (fan) 1f - 0.12f * kotlin.math.abs(sin(w * 11f * PIF)) else 1f - 0.45f * q * q * (if (q > 0) 1.25f else 0.7f)
            val sp = q * width * 0.5f * u.pow(0.75f) + q * 0.008f
            val l = len * u * reach
            // axis goes back, out and a little down; spread is mostly vertical
            o.set(root.x - l * (1f - out * 0.35f) - sp * down * 0.5f, root.y - l * down * 0.75f - sp * (1f - down * 0.4f), root.z + side * (l * out + 0.01f * sin(q * 3f) * u))
        }
    }

    private fun barbels(m: MeshBuilder, sh: Shape) {
        m.a0 = PART_BODY; m.a1 = 0f
        for (side in floatArrayOf(1f, -1f)) for (k in 0..1) {
            m.a2 = side
            val c = sh.at(0.035f, 0.75f, side)
            m.tube(List(5) { i -> val t = i / 4f; V3(c.x + t * (0.03f - k * 0.02f), c.y - t * 0.05f, c.z + side * t * (0.01f + 0.03f * k)) }, 5) { t -> 0.0045f * (1f - t * 0.7f) }
        }
    }

    private fun axolotl(m: MeshBuilder, sh: Shape) {
        for (side in floatArrayOf(1f, -1f)) {
            m.a2 = side; m.a1 = 0f; m.a0 = PART_BODY
            // legs with little fingers
            for ((s, rear) in listOf(0.38f to 0f, 0.82f to 1f)) {
                val c = sh.at(s, 0.72f, side * 0.9f)
                val knee = V3(c.x - 0.02f + rear * 0.01f, c.y - 0.025f, c.z + side * 0.045f)
                val foot = V3(knee.x + 0.03f, -sh.f.hB - 0.028f, knee.z + side * 0.02f)
                m.tube(listOf(c, (c + knee) * 0.5f, knee, (knee + foot) * 0.5f, foot), 8) { t -> 0.0145f * (1f - 0.35f * t) }
                for (k in -1..2) m.tube(listOf(foot, V3(foot.x + 0.014f, foot.y - 0.002f, foot.z + side * k * 0.007f), V3(foot.x + 0.028f, foot.y - 0.004f, foot.z + side * k * 0.012f)), 5) { t -> 0.0048f * (1f - 0.6f * t) }
            }
            // feathery external gills: stalk + filaments
            for (k in 0..2) {
                val c = sh.at(0.24f, 0.2f + k * 0.13f, side * 0.95f)
                val dir = V3(-0.75f, 0.75f - k * 0.5f, side * 0.8f).norm()
                val path = List(6) { i -> val t = i / 5f; V3(c.x + dir.x * t * 0.12f, c.y + dir.y * t * 0.12f + t * t * 0.015f, c.z + dir.z * t * 0.12f) }
                m.a0 = PART_PECT
                m.a1 = 0f
                m.tube(path, 6, { t -> m.a1 = t * 0.05f; m.r = 0.99f }) { t -> 0.0065f * (1f - t * 0.6f) }
                for (i in 0..26) {
                    val t = 0.15f + 0.85f * (i / 26f)
                    val p = path[(t * 5).toInt().coerceAtMost(4)]; val q = path[(t * 5).toInt().coerceAtMost(4) + 1]
                    val fr = t * 5 - (t * 5).toInt().coerceAtMost(4)
                    val b = p + (q - p) * fr
                    val sg = if (i % 2 == 0) 1f else -1f
                    val o = V3(-0.3f, -0.55f * sg - 0.35f, 0.25f * side).norm()
                    m.a1 = 0.03f
                    m.tube(listOf(b, b + o * 0.015f, b + o * 0.032f), 3, { m.a1 = 0.05f; m.r = 0.99f }) { x -> 0.0022f * (1f - x * 0.5f) }
                }
            }
        }
        m.r = 1f
    }

    // ------------------------------------------------------------------ odd bodies

    private fun seahorse(): Mesh {
        val m = MeshBuilder()
        // centre line from the coronet down to the curled tail tip; total height ~1
        val key = arrayOf(floatArrayOf(0.02f, 0.40f, 0.045f), floatArrayOf(-0.045f, 0.345f, 0.052f), floatArrayOf(-0.075f, 0.27f, 0.05f), floatArrayOf(-0.055f, 0.19f, 0.066f),
            floatArrayOf(-0.005f, 0.1f, 0.092f), floatArrayOf(0.02f, 0f, 0.098f), floatArrayOf(0.005f, -0.1f, 0.075f), floatArrayOf(-0.04f, -0.19f, 0.047f), floatArrayOf(-0.075f, -0.27f, 0.036f),
            floatArrayOf(-0.075f, -0.35f, 0.029f), floatArrayOf(-0.03f, -0.42f, 0.024f), floatArrayOf(0.035f, -0.435f, 0.02f), floatArrayOf(0.078f, -0.39f, 0.016f), floatArrayOf(0.07f, -0.335f, 0.012f), floatArrayOf(0.03f, -0.325f, 0.009f), floatArrayOf(0.02f, -0.355f, 0.006f))
        fun cr(k: Int, t: Float): Float {
            val p = t * (key.size - 1); val i = min(p.toInt(), key.size - 2); val f = p - i
            val a = key[max(i - 1, 0)][k]; val b = key[i][k]; val c = key[i + 1][k]; val d = key[min(i + 2, key.size - 1)][k]
            return b + 0.5f * f * (c - a + f * (2 * a - 5 * b + 4 * c - d + f * (3 * (b - c) + d - a)))
        }
        m.a0 = PART_BODY; m.a1 = 0f
        m.surface(150, 28, true, attr = { _, w, _ -> m.a2 = if (w < 0.5f) 1f else -1f }) { u, w, o ->
            val c = V3(cr(0, u), cr(1, u), 0f)
            val e = 0.01f
            val tx = cr(0, min(1f, u + e)) - cr(0, max(0f, u - e)); val ty = cr(1, min(1f, u + e)) - cr(1, max(0f, u - e))
            val l = kotlin.math.sqrt(tx * tx + ty * ty); val nx = -ty / l; val ny = tx / l
            val rings = 30f
            val ph = (u * rings) % 1f
            val a = w * 2 * PIF
            // bony plates: raised rings and seven soft keels
            var r = cr(2, u) * (if (u < 0.005f || u > 0.995f) 0f else 1f)
            r *= 1f + 0.10f * (1f - kotlin.math.abs(ph * 2 - 1)).pow(3f) * (if (u > 0.13f) 1f else 0.2f) + 0.05f * cos(a * 7f) * (if (u > 0.13f) 1f else 0f)
            o.set(c.x + nx * cos(a) * r, c.y + ny * cos(a) * r, sin(a) * r * 0.72f)
        }
        // snout
        m.a2 = 1f
        m.tube(List(8) { i -> val t = i / 7f; V3(0.03f + t * 0.145f, 0.375f - t * 0.045f, 0f) }, 12) { t -> 0.03f - 0.0165f * sin(t * PIF * 0.75f) + (if (t > 0.9f) 0.004f else 0f) }
        // coronet spikes
        for (i in 0..4) { val a = -0.5f + i * 0.35f; m.tube(listOf(V3(-0.01f, 0.43f, 0f), V3(-0.01f + sin(a) * 0.03f, 0.465f, (i % 2 - 0.5f) * 0.012f), V3(-0.012f + sin(a) * 0.055f, 0.495f + (i % 2) * 0.01f, (i % 2 - 0.5f) * 0.02f)), 6) { t -> 0.011f * (1f - 0.8f * t) } }
        // eyes
        for (side in floatArrayOf(1f, -1f)) {
            m.a0 = PART_EYE; m.a2 = side
            m.surface(8, 16, true) { u, w, o -> val th = u * PIF / 2; val ph = w * 2 * PIF; o.set(0.028f + sin(th) * cos(ph) * 0.0155f, 0.385f + sin(th) * sin(ph) * 0.0155f, side * (0.026f + cos(th) * 0.012f)) }
        }
        // fluttering back fin and tiny ear fins
        m.a0 = PART_FIN; m.a2 = 0f
        m.surface(6, 20, false, attr = { u, _, _ -> m.a1 = u * 0.12f }) { u, w, o ->
            val c = 0.06f - w * 0.17f
            o.set(-0.055f + 0.02f * sin(w * PIF) - u * 0.1f * sin(PIF * (0.12f + 0.8f * w)), c + u * 0.02f, sin(w * 14f) * 0.006f * u)
        }
        for (side in floatArrayOf(1f, -1f)) {
            m.a0 = PART_PECT; m.a2 = side
            m.surface(5, 8, false, attr = { u, _, _ -> m.a1 = u * 0.05f }) { u, w, o -> val q = w - 0.5f; o.set(-0.055f - u * 0.045f, 0.33f + q * 0.06f * (0.4f + u), side * (0.04f + u * 0.03f)) }
        }
        return m.build()
    }

    private fun jelly(): Mesh {
        val m = MeshBuilder()
        m.a0 = PART_BELL; m.a2 = 0f
        val R = 0.265f
        // outer bell
        m.surface(26, 56, true, attr = { u, _, _ -> m.a1 = u }) { u, w, o ->
            val th = u * PIF * 0.56f; val a = w * 2 * PIF
            val lap = if (u > 0.86f) 1f + (u - 0.86f) * 0.5f * cos(a * 16f) else 1f
            val r = R * sin(th).pow(0.92f) * lap
            o.set(cos(a) * r, 0.5f - R * 1.02f * (1f - cos(th)) - 0.004f, sin(a) * r)
        }
        // horseshoe gonads inside the bell
        m.a0 = PART_BELL
        for (k in 0..3) {
            val c0 = k * PIF / 2 + 0.4f
            m.a2 = 1f
            m.tube(List(15) { i -> val t = i / 14f * 2 * PIF * 0.82f + 0.55f; val rr = 0.05f; val cx = cos(c0) * 0.095f; val cz = sin(c0) * 0.095f; V3(cx + cos(t + c0) * rr, 0.395f, cz + sin(t + c0) * rr) }, 7, { m.a1 = 0.4f; m.a2 = 1f }) { 0.0115f }
        }
        m.a2 = 0f
        // oral arms: ruffled ribbons
        m.a0 = PART_TENT
        for (k in 0..3) {
            val a = k * PIF / 2 + 0.2f
            m.surface(34, 6, false, attr = { u, _, _ -> m.a1 = u; m.a2 = 0.9f }) { u, w, o ->
                val q = w - 0.5f
                val wd = 0.075f * (1f - u * 0.75f)
                val ruf = sin(u * 46f + k) * 0.016f * kotlin.math.abs(q) * 2f
                val cx = cos(a) * (0.03f + 0.03f * u); val cz = sin(a) * (0.03f + 0.03f * u)
                o.set(cx + q * wd * cos(a + 1.2f) + ruf, 0.36f - u * 0.62f, cz + q * wd * sin(a + 1.2f) + ruf)
            }
        }
        // marginal tentacles
        val rnd = java.util.Random(5)
        for (k in 0 until 44) {
            val a = k / 44f * 2 * PIF
            val l = 0.42f + rnd.nextFloat() * 0.4f
            m.a2 = 0.45f
            m.tube(List(18) { i -> val t = i / 17f; V3(cos(a) * R * (0.99f - 0.18f * t) + sin(t * 9f + k) * 0.008f, 0.245f - l * t, sin(a) * R * (0.99f - 0.18f * t) + cos(t * 8f + k) * 0.008f) }, 4, { t -> m.a1 = t * l / 0.62f; m.a2 = 0.45f }) { t -> 0.0026f * (1f - 0.6f * t) }
        }
        return m.build()
    }
}
