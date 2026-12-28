package com.chattriggers.ctjs.internal.utils

import com.mojang.blaze3d.platform.InputConstants
import com.chattriggers.ctjs.api.client.Keyboard

object InputCompat {
    private val scriptToNative = /*? if >=26.3 {*//*buildMap {
        for (key in Keyboard.KEY_A..Keyboard.KEY_Z) put(key, InputConstants.KEY_A + key - Keyboard.KEY_A)
        for (key in Keyboard.KEY_1..Keyboard.KEY_9) put(key, InputConstants.KEY_1 + key - Keyboard.KEY_1)
        for (key in Keyboard.KEY_F1..Keyboard.KEY_F12) put(key, InputConstants.KEY_F1 + key - Keyboard.KEY_F1)
        for (key in Keyboard.KEY_F13..Keyboard.KEY_F24) put(key, InputConstants.KEY_F13 + key - Keyboard.KEY_F13)
        for (key in Keyboard.KEY_NUMPAD1..Keyboard.KEY_NUMPAD9) put(key, InputConstants.KEY_NUMPAD1 + key - Keyboard.KEY_NUMPAD1)
        put(Keyboard.KEY_0, InputConstants.KEY_0)
        put(Keyboard.KEY_NUMPAD0, InputConstants.KEY_NUMPAD0)
        put(Keyboard.KEY_ESCAPE, InputConstants.KEY_ESCAPE)
        put(Keyboard.KEY_ENTER, InputConstants.KEY_RETURN)
        put(Keyboard.KEY_TAB, InputConstants.KEY_TAB)
        put(Keyboard.KEY_BACKSPACE, InputConstants.KEY_BACKSPACE)
        put(Keyboard.KEY_INSERT, InputConstants.KEY_INSERT)
        put(Keyboard.KEY_DELETE, InputConstants.KEY_DELETE)
        put(Keyboard.KEY_RIGHT, InputConstants.KEY_RIGHT)
        put(Keyboard.KEY_LEFT, InputConstants.KEY_LEFT)
        put(Keyboard.KEY_DOWN, InputConstants.KEY_DOWN)
        put(Keyboard.KEY_UP, InputConstants.KEY_UP)
        put(Keyboard.KEY_PAGE_UP, InputConstants.KEY_PAGEUP)
        put(Keyboard.KEY_PAGE_DOWN, InputConstants.KEY_PAGEDOWN)
        put(Keyboard.KEY_HOME, InputConstants.KEY_HOME)
        put(Keyboard.KEY_END, InputConstants.KEY_END)
        put(Keyboard.KEY_CAPITAL, InputConstants.KEY_CAPSLOCK)
        put(Keyboard.KEY_SCROLL, InputConstants.KEY_SCROLLLOCK)
        put(Keyboard.KEY_NUMLOCK, InputConstants.KEY_NUMLOCK)
        put(Keyboard.KEY_PRINT_SCREEN, InputConstants.KEY_PRINTSCREEN)
        put(Keyboard.KEY_PAUSE, InputConstants.KEY_PAUSE)
        put(Keyboard.KEY_SPACE, InputConstants.KEY_SPACE)
        put(Keyboard.KEY_APOSTROPHE, InputConstants.KEY_APOSTROPHE)
        put(Keyboard.KEY_COMMA, InputConstants.KEY_COMMA)
        put(Keyboard.KEY_MINUS, InputConstants.KEY_MINUS)
        put(Keyboard.KEY_PERIOD, InputConstants.KEY_PERIOD)
        put(Keyboard.KEY_SLASH, InputConstants.KEY_SLASH)
        put(Keyboard.KEY_SEMICOLON, InputConstants.KEY_SEMICOLON)
        put(Keyboard.KEY_EQUALS, InputConstants.KEY_EQUALS)
        put(Keyboard.KEY_LBRACKET, InputConstants.KEY_LBRACKET)
        put(Keyboard.KEY_BACKSLASH, InputConstants.KEY_BACKSLASH)
        put(Keyboard.KEY_RBRACKET, InputConstants.KEY_RBRACKET)
        put(Keyboard.KEY_GRAVE, InputConstants.KEY_GRAVE)
        put(Keyboard.KEY_DECIMAL, 99)
        put(Keyboard.KEY_DIVIDE, 84)
        put(Keyboard.KEY_MULTIPLY, InputConstants.KEY_MULTIPLY)
        put(Keyboard.KEY_SUBTRACT, 86)
        put(Keyboard.KEY_ADD, InputConstants.KEY_ADD)
        put(Keyboard.KEY_NUMPADENTER, InputConstants.KEY_NUMPADENTER)
        put(Keyboard.KEY_NUMPADEQUALS, InputConstants.KEY_NUMPADEQUALS)
        put(Keyboard.KEY_LSHIFT, InputConstants.KEY_LSHIFT)
        put(Keyboard.KEY_LCONTROL, InputConstants.KEY_LCONTROL)
        put(Keyboard.KEY_LMENU, InputConstants.KEY_LALT)
        put(Keyboard.KEY_LMETA, InputConstants.KEY_LGUI)
        put(Keyboard.KEY_RSHIFT, InputConstants.KEY_RSHIFT)
        put(Keyboard.KEY_RCONTROL, InputConstants.KEY_RCONTROL)
        put(Keyboard.KEY_RMENU, InputConstants.KEY_RALT)
        put(Keyboard.KEY_RMETA, InputConstants.KEY_RGUI)
        put(Keyboard.KEY_MENU, 101)
    }*//*?} else {*/ emptyMap<Int, Int>() /*?}*/

    private val nativeToScript = scriptToNative.entries.associate { (script, native) -> native to script }

    // Existing 26.3 bindings can contain SDL keycodes as well as the script's GLFW keycodes.
    @JvmStatic
    fun normalizeKeyCode(keyCode: Int): Int = /*? if >=26.3 {*//*when (keyCode) {
        in 'a'.code..'z'.code -> keyCode - 'a'.code + Keyboard.KEY_A
        0 -> Keyboard.KEY_NONE
        8 -> Keyboard.KEY_BACKSPACE
        9 -> Keyboard.KEY_TAB
        13 -> Keyboard.KEY_ENTER
        27 -> Keyboard.KEY_ESCAPE
        127 -> Keyboard.KEY_DELETE
        else -> if (keyCode and 0x40000000 != 0) fromNativeKeyCode(keyCode xor 0x40000000) else keyCode
    }*//*?} else {*/ keyCode /*?}*/

    @JvmStatic
    fun toNativeKeyCode(keyCode: Int): Int = /*? if >=26.3 {*//*
        scriptToNative[normalizeKeyCode(keyCode)] ?: InputConstants.UNKNOWN.value
    *//*?} else {*/ keyCode /*?}*/

    @JvmStatic
    fun fromNativeKeyCode(keyCode: Int): Int = /*? if >=26.3 {*//*
        nativeToScript[keyCode] ?: Keyboard.KEY_NONE
    *//*?} else {*/ keyCode /*?}*/

    @JvmStatic
    fun key(keyCode: Int): InputConstants.Key =
        /*? if >=26.3 {*//*InputConstants.Type.KEYBOARD*//*?} else {*/ InputConstants.Type.KEYSYM /*?}*/
            .getOrCreate(toNativeKeyCode(keyCode))

    @JvmStatic
    fun fromNativeMouseButton(button: Int): Int = /*? if >=26.3 {*//*when (button) {
        InputConstants.MOUSE_BUTTON_LEFT -> 0
        InputConstants.MOUSE_BUTTON_RIGHT -> 1
        InputConstants.MOUSE_BUTTON_MIDDLE -> 2
        else -> if (button < 0) button else button - 1
    }*//*?} else {*/ button /*?}*/
}
