package com.zqurmforge.launcher

import android.view.KeyEvent
import android.view.MotionEvent

/**
 * Converts Android events into the GLFW callback contract.
 *
 * The patched LWJGL GLFW platform layer supplies [GlfwInputSink]. Call [drain]
 * on the game/render thread before glfwPollEvents(). No Pojav/Amethyst classes
 * or Activity hand-off are involved.
 */
interface GlfwInputSink {
    fun key(key: Int, scancode: Int, action: Int, modifiers: Int)
    fun character(codePoint: Int)
    fun cursorPosition(x: Double, y: Double)
    fun mouseButton(button: Int, action: Int, modifiers: Int)
}

interface GlfwInputSource {
    fun pollKey(output: LongArray): Boolean
    fun pollTouch(output: DoubleArray): Boolean
}

object NativeGlfwInputSource : GlfwInputSource {
    private val touchEvent = DoubleArray(5)
    private val keyEvent = LongArray(5)

    override fun pollKey(output: LongArray): Boolean {
        if (!NativeGameSurface.nativePollKeyEvent(keyEvent)) return false
        keyEvent.copyInto(output)
        return true
    }

    override fun pollTouch(output: DoubleArray): Boolean {
        if (!NativeGameSurface.nativePollTouchEvent(touchEvent)) return false
        touchEvent.copyInto(output)
        return true
    }
}

/**
 * Sends translated Android input into callback addresses registered by the
 * patched LWJGL GLFW backend. Registration must use GLFW callback addresses
 * belonging to the current window and be cleared before that window is freed.
 */
class NativeGlfwCallbackSink : GlfwInputSink {
    fun register(
        glfwWindow: Long,
        keyCallback: Long,
        charCallback: Long,
        cursorCallback: Long,
        mouseButtonCallback: Long
    ) {
        require(glfwWindow != 0L) { "GLFW window pointer is null." }
        NativeGlfwCallbacks.nativeRegisterCallbacks(
            glfwWindow, keyCallback, charCallback, cursorCallback, mouseButtonCallback
        )
    }

    fun clear() = NativeGlfwCallbacks.nativeClearCallbacks()

    override fun key(key: Int, scancode: Int, action: Int, modifiers: Int) =
        NativeGlfwCallbacks.nativeDispatchKey(key, scancode, action, modifiers)

    override fun character(codePoint: Int) =
        NativeGlfwCallbacks.nativeDispatchChar(codePoint)

    override fun cursorPosition(x: Double, y: Double) =
        NativeGlfwCallbacks.nativeDispatchCursor(x, y)

    override fun mouseButton(button: Int, action: Int, modifiers: Int) =
        NativeGlfwCallbacks.nativeDispatchMouseButton(button, action, modifiers)
}

class GlfwInputAdapter(
    private val sink: GlfwInputSink,
    private val source: GlfwInputSource = NativeGlfwInputSource
) {
    private val touchEvent = DoubleArray(5)
    private val keyEvent = LongArray(5)
    private var primaryPointerId: Int? = null
    private val pressedTouchButtons = linkedSetOf<Int>()

    /** Drains queued Android input; returns the number of translated events. */
    fun drain(maxEvents: Int = 512): Int {
        require(maxEvents > 0)
        var count = 0
        while (count < maxEvents && source.pollKey(keyEvent)) {
            dispatchKey()
            count++
        }
        while (count < maxEvents && source.pollTouch(touchEvent)) {
            dispatchTouch()
            count++
        }
        return count
    }

    private fun dispatchKey() {
        val action = keyEvent[0].toInt()
        val androidCode = keyEvent[1].toInt()
        val unicode = keyEvent[2].toInt()
        val meta = keyEvent[3].toInt()
        val glfwKey = androidKeyToGlfw(androidCode)
        val modifiers = metaToGlfwModifiers(meta)
        if (glfwKey != GLFW_KEY_UNKNOWN) {
            sink.key(glfwKey, androidCode, action.coerceIn(0, 2), modifiers)
        }
        if (action != 0 && unicode > 0 && Character.isValidCodePoint(unicode)) {
            sink.character(unicode)
        }
    }

    private fun dispatchTouch() {
        val action = touchEvent[0].toInt()
        val pointerId = touchEvent[1].toInt()
        val x = touchEvent[2]
        val y = touchEvent[3]
        when (action) {
            MotionEvent.ACTION_DOWN -> {
                primaryPointerId = pointerId
                sink.cursorPosition(x, y)
                pressTouchButton(0)
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                if (primaryPointerId == null) primaryPointerId = pointerId
                if (pointerId != primaryPointerId) {
                    sink.cursorPosition(x, y)
                    pressTouchButton(1)
                }
            }
            MotionEvent.ACTION_MOVE -> {
                if (pointerId == primaryPointerId) sink.cursorPosition(x, y)
            }
            MotionEvent.ACTION_POINTER_UP -> {
                if (pointerId != primaryPointerId) releaseTouchButton(1)
                else {
                    releaseTouchButton(0)
                    primaryPointerId = null
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                pressedTouchButtons.toList().forEach(::releaseTouchButton)
                primaryPointerId = null
            }
        }
    }

    private fun pressTouchButton(button: Int) {
        if (pressedTouchButtons.add(button)) sink.mouseButton(button, GLFW_PRESS, 0)
    }

    private fun releaseTouchButton(button: Int) {
        if (pressedTouchButtons.remove(button)) sink.mouseButton(button, GLFW_RELEASE, 0)
    }

    private fun androidKeyToGlfw(code: Int): Int = when (code) {
        in KeyEvent.KEYCODE_A..KeyEvent.KEYCODE_Z -> GLFW_KEY_A + (code - KeyEvent.KEYCODE_A)
        in KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9 -> {
            val digit = (code - KeyEvent.KEYCODE_0 + 0) % 10
            if (digit == 0) GLFW_KEY_0 else GLFW_KEY_1 + (digit - 1)
        }
        KeyEvent.KEYCODE_ESCAPE -> GLFW_KEY_ESCAPE
        KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> GLFW_KEY_ENTER
        KeyEvent.KEYCODE_TAB -> GLFW_KEY_TAB
        KeyEvent.KEYCODE_SPACE -> GLFW_KEY_SPACE
        KeyEvent.KEYCODE_DEL -> GLFW_KEY_BACKSPACE
        KeyEvent.KEYCODE_FORWARD_DEL -> GLFW_KEY_DELETE
        KeyEvent.KEYCODE_INSERT -> GLFW_KEY_INSERT
        KeyEvent.KEYCODE_MOVE_HOME -> GLFW_KEY_HOME
        KeyEvent.KEYCODE_MOVE_END -> GLFW_KEY_END
        KeyEvent.KEYCODE_PAGE_UP -> GLFW_KEY_PAGE_UP
        KeyEvent.KEYCODE_PAGE_DOWN -> GLFW_KEY_PAGE_DOWN
        KeyEvent.KEYCODE_DPAD_UP -> GLFW_KEY_UP
        KeyEvent.KEYCODE_DPAD_DOWN -> GLFW_KEY_DOWN
        KeyEvent.KEYCODE_DPAD_LEFT -> GLFW_KEY_LEFT
        KeyEvent.KEYCODE_DPAD_RIGHT -> GLFW_KEY_RIGHT
        KeyEvent.KEYCODE_SHIFT_LEFT, KeyEvent.KEYCODE_SHIFT_RIGHT -> GLFW_KEY_LEFT_SHIFT
        KeyEvent.KEYCODE_CTRL_LEFT, KeyEvent.KEYCODE_CTRL_RIGHT -> GLFW_KEY_LEFT_CONTROL
        KeyEvent.KEYCODE_ALT_LEFT, KeyEvent.KEYCODE_ALT_RIGHT -> GLFW_KEY_LEFT_ALT
        KeyEvent.KEYCODE_META_LEFT, KeyEvent.KEYCODE_META_RIGHT -> GLFW_KEY_LEFT_SUPER
        KeyEvent.KEYCODE_F1 -> GLFW_KEY_F1
        KeyEvent.KEYCODE_F2 -> GLFW_KEY_F1 + 1
        KeyEvent.KEYCODE_F3 -> GLFW_KEY_F1 + 2
        KeyEvent.KEYCODE_F4 -> GLFW_KEY_F1 + 3
        KeyEvent.KEYCODE_F5 -> GLFW_KEY_F1 + 4
        KeyEvent.KEYCODE_F6 -> GLFW_KEY_F1 + 5
        KeyEvent.KEYCODE_F7 -> GLFW_KEY_F1 + 6
        KeyEvent.KEYCODE_F8 -> GLFW_KEY_F1 + 7
        KeyEvent.KEYCODE_F9 -> GLFW_KEY_F1 + 8
        KeyEvent.KEYCODE_F10 -> GLFW_KEY_F1 + 9
        KeyEvent.KEYCODE_F11 -> GLFW_KEY_F1 + 10
        KeyEvent.KEYCODE_F12 -> GLFW_KEY_F1 + 11
        else -> GLFW_KEY_UNKNOWN
    }

    private fun metaToGlfwModifiers(meta: Int): Int {
        var result = 0
        if (meta and KeyEvent.META_SHIFT_ON != 0) result = result or GLFW_MOD_SHIFT
        if (meta and KeyEvent.META_CTRL_ON != 0) result = result or GLFW_MOD_CONTROL
        if (meta and KeyEvent.META_ALT_ON != 0) result = result or GLFW_MOD_ALT
        if (meta and KeyEvent.META_META_ON != 0) result = result or GLFW_MOD_SUPER
        return result
    }

    companion object {
        const val GLFW_KEY_UNKNOWN = -1
        const val GLFW_KEY_SPACE = 32
        const val GLFW_KEY_0 = 48
        const val GLFW_KEY_1 = 49
        const val GLFW_KEY_A = 65
        const val GLFW_KEY_ESCAPE = 256
        const val GLFW_KEY_ENTER = 257
        const val GLFW_KEY_TAB = 258
        const val GLFW_KEY_BACKSPACE = 259
        const val GLFW_KEY_INSERT = 260
        const val GLFW_KEY_DELETE = 261
        const val GLFW_KEY_RIGHT = 262
        const val GLFW_KEY_LEFT = 263
        const val GLFW_KEY_DOWN = 264
        const val GLFW_KEY_UP = 265
        const val GLFW_KEY_PAGE_UP = 266
        const val GLFW_KEY_PAGE_DOWN = 267
        const val GLFW_KEY_HOME = 268
        const val GLFW_KEY_END = 269
        const val GLFW_KEY_F1 = 290
        const val GLFW_KEY_LEFT_SHIFT = 340
        const val GLFW_KEY_LEFT_CONTROL = 341
        const val GLFW_KEY_LEFT_ALT = 342
        const val GLFW_KEY_LEFT_SUPER = 343
        const val GLFW_PRESS = 1
        const val GLFW_RELEASE = 0
        const val GLFW_MOD_SHIFT = 0x0001
        const val GLFW_MOD_CONTROL = 0x0002
        const val GLFW_MOD_ALT = 0x0004
        const val GLFW_MOD_SUPER = 0x0008
    }
}
