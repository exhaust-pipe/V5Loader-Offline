package com.chattriggers.ctjs.api.client

import com.chattriggers.ctjs.internal.utils.InputCompat
import com.mojang.blaze3d.platform.InputConstants
import net.minecraft.client.KeyMapping

/** Script key codes stay stable when Minecraft switches between GLFW and SDL. */
object Keyboard {
    const val KEY_NONE = -1
    const val KEY_SPACE = 32
    const val KEY_APOSTROPHE = 39
    const val KEY_COMMA = 44
    const val KEY_MINUS = 45
    const val KEY_PERIOD = 46
    const val KEY_SLASH = 47
    const val KEY_0 = 48
    const val KEY_1 = 49
    const val KEY_2 = 50
    const val KEY_3 = 51
    const val KEY_4 = 52
    const val KEY_5 = 53
    const val KEY_6 = 54
    const val KEY_7 = 55
    const val KEY_8 = 56
    const val KEY_9 = 57
    const val KEY_SEMICOLON = 59
    const val KEY_EQUALS = 61
    const val KEY_A = 65
    const val KEY_B = 66
    const val KEY_C = 67
    const val KEY_D = 68
    const val KEY_E = 69
    const val KEY_F = 70
    const val KEY_G = 71
    const val KEY_H = 72
    const val KEY_I = 73
    const val KEY_J = 74
    const val KEY_K = 75
    const val KEY_L = 76
    const val KEY_M = 77
    const val KEY_N = 78
    const val KEY_O = 79
    const val KEY_P = 80
    const val KEY_Q = 81
    const val KEY_R = 82
    const val KEY_S = 83
    const val KEY_T = 84
    const val KEY_U = 85
    const val KEY_V = 86
    const val KEY_W = 87
    const val KEY_X = 88
    const val KEY_Y = 89
    const val KEY_Z = 90
    const val KEY_LBRACKET = 91
    const val KEY_BACKSLASH = 92
    const val KEY_RBRACKET = 93
    const val KEY_GRAVE = 96
    const val KEY_ESCAPE = 256
    const val KEY_ENTER = 257
    const val KEY_TAB = 258
    const val KEY_BACKSPACE = 259
    const val KEY_INSERT = 260
    const val KEY_DELETE = 261
    const val KEY_RIGHT = 262
    const val KEY_LEFT = 263
    const val KEY_DOWN = 264
    const val KEY_UP = 265
    const val KEY_PAGE_UP = 266
    const val KEY_PAGE_DOWN = 267
    const val KEY_HOME = 268
    const val KEY_END = 269
    const val KEY_CAPITAL = 280
    const val KEY_SCROLL = 281
    const val KEY_NUMLOCK = 282
    const val KEY_PRINT_SCREEN = 283
    const val KEY_PAUSE = 284
    const val KEY_F1 = 290
    const val KEY_F2 = 291
    const val KEY_F3 = 292
    const val KEY_F4 = 293
    const val KEY_F5 = 294
    const val KEY_F6 = 295
    const val KEY_F7 = 296
    const val KEY_F8 = 297
    const val KEY_F9 = 298
    const val KEY_F10 = 299
    const val KEY_F11 = 300
    const val KEY_F12 = 301
    const val KEY_F13 = 302
    const val KEY_F14 = 303
    const val KEY_F15 = 304
    const val KEY_F16 = 305
    const val KEY_F17 = 306
    const val KEY_F18 = 307
    const val KEY_F19 = 308
    const val KEY_F20 = 309
    const val KEY_F21 = 310
    const val KEY_F22 = 311
    const val KEY_F23 = 312
    const val KEY_F24 = 313
    const val KEY_F25 = 314
    const val KEY_NUMPAD0 = 320
    const val KEY_NUMPAD1 = 321
    const val KEY_NUMPAD2 = 322
    const val KEY_NUMPAD3 = 323
    const val KEY_NUMPAD4 = 324
    const val KEY_NUMPAD5 = 325
    const val KEY_NUMPAD6 = 326
    const val KEY_NUMPAD7 = 327
    const val KEY_NUMPAD8 = 328
    const val KEY_NUMPAD9 = 329
    const val KEY_DECIMAL = 330
    const val KEY_DIVIDE = 331
    const val KEY_MULTIPLY = 332
    const val KEY_SUBTRACT = 333
    const val KEY_ADD = 334
    const val KEY_NUMPADENTER = 335
    const val KEY_NUMPADEQUALS = 336
    const val KEY_LSHIFT = 340
    const val KEY_LCONTROL = 341
    const val KEY_LMENU = 342
    const val KEY_LMETA = 343
    const val KEY_RSHIFT = 344
    const val KEY_RCONTROL = 345
    const val KEY_RMENU = 346
    const val KEY_RMETA = 347
    const val KEY_MENU = 348

    data class Modifiers(val isCtrl: Boolean, val isShift: Boolean, val isAlt: Boolean)

    @JvmStatic fun isCtrlKeyDown() = Client.getMinecraft().hasControlDown()
    @JvmStatic fun isShiftKeyDown() = Client.getMinecraft().hasShiftDown()
    @JvmStatic fun isAltKeyDown() = Client.getMinecraft().hasAltDown()
    @JvmStatic fun getModifiers() = Modifiers(isCtrlKeyDown(), isShiftKeyDown(), isAltKeyDown())

    @JvmStatic
    fun isKeyDown(key: Int): Boolean {
        val code = InputCompat.toNativeKeyCode(key)
        if (code == InputConstants.UNKNOWN.value) return false
        return /*? if >=26.3 {*//*InputConstants.isKeyDown(code)*//*?} else {*/ InputConstants.isKeyDown(Client.getMinecraft().window, code) /*?}*/
    }

    private fun shortcut(key: Int, expected: Int, shift: Boolean = false) =
        InputCompat.normalizeKeyCode(key) == expected && isCtrlKeyDown() && isShiftKeyDown() == shift && !isAltKeyDown()

    @JvmStatic fun isKeyComboCtrlA(key: Int) = shortcut(key, KEY_A)
    @JvmStatic fun isKeyComboCtrlC(key: Int) = shortcut(key, KEY_C)
    @JvmStatic fun isKeyComboCtrlV(key: Int) = shortcut(key, KEY_V)
    @JvmStatic fun isKeyComboCtrlX(key: Int) = shortcut(key, KEY_X)
    @JvmStatic fun isKeyComboCtrlY(key: Int) = shortcut(key, KEY_Y)
    @JvmStatic fun isKeyComboCtrlZ(key: Int) = shortcut(key, KEY_Z)
    @JvmStatic fun isKeyComboCtrlShiftZ(key: Int) = shortcut(key, KEY_Z, true)
    @JvmStatic fun isEnterKey(key: Int) = InputCompat.normalizeKeyCode(key) in intArrayOf(KEY_ENTER, KEY_NUMPADENTER)

    @JvmStatic fun getKeyName(key: KeyMapping): String = key.translatedKeyMessage.string
    @JvmStatic fun getKeyName(key: Int): String = InputCompat.key(key).displayName.string
    @JvmStatic fun getKeyName(key: Int, scanCode: Int): String =
        if (key == KEY_NONE) getKeyName(InputCompat.fromNativeKeyCode(scanCode)) else getKeyName(key)

    @JvmStatic fun allowRepeatEvents(enabled: Boolean) = Unit

    fun setTextInputArea(left: Int, top: Int, right: Int, bottom: Int) =
        Client.getMinecraft().textInputManager().setTextInputArea(left, top, right, bottom)

    fun startTextInput(owner: Any) =
        Client.getMinecraft().textInputManager().startTextInput(/*? if >=26.3 {*//*owner*//*?}*/)

    fun stopTextInput(owner: Any) =
        Client.getMinecraft().textInputManager().stopTextInput(/*? if >=26.3 {*//*owner*//*?}*/)

    fun stopTextInput() = Client.getMinecraft().textInputManager().stopTextInput()
}
