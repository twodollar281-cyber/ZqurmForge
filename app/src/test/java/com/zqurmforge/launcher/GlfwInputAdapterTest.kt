package com.zqurmforge.launcher

import android.view.KeyEvent
import android.view.MotionEvent
import org.junit.Assert.assertEquals
import org.junit.Test

class GlfwInputAdapterTest {
    @Test
    fun translatesKeyboardAndUnicodeIntoGlfwCallbacks() {
        val source = FakeInputSource(
            keys = ArrayDeque(listOf(longArrayOf(1, KeyEvent.KEYCODE_W.toLong(), 'w'.code.toLong(), 0, 1))),
            touches = ArrayDeque()
        )
        val sink = RecordingSink()
        val count = GlfwInputAdapter(sink, source).drain()

        assertEquals(1, count)
        assertEquals(listOf(GlfwInputAdapter.GLFW_KEY_A + ('W' - 'A')), sink.keys.map { it.first })
        assertEquals(listOf('w'.code), sink.characters)
    }

    @Test
    fun mapsPrimaryAndSecondaryTouchesToMouseButtons() {
        val source = FakeInputSource(
            keys = ArrayDeque(),
            touches = ArrayDeque(
                listOf(
                    doubleArrayOf(MotionEvent.ACTION_DOWN.toDouble(), 7.0, 20.0, 30.0, 1.0),
                    doubleArrayOf(MotionEvent.ACTION_POINTER_DOWN.toDouble(), 9.0, 40.0, 50.0, 2.0),
                    doubleArrayOf(MotionEvent.ACTION_MOVE.toDouble(), 7.0, 25.0, 35.0, 3.0),
                    doubleArrayOf(MotionEvent.ACTION_POINTER_UP.toDouble(), 9.0, 40.0, 50.0, 4.0),
                    doubleArrayOf(MotionEvent.ACTION_UP.toDouble(), 7.0, 25.0, 35.0, 5.0)
                )
            )
        )
        val sink = RecordingSink()
        val count = GlfwInputAdapter(sink, source).drain()

        assertEquals(5, count)
        assertEquals(listOf(0 to 1, 1 to 1, 1 to 0, 0 to 0), sink.buttons)
        assertEquals(listOf(20.0 to 30.0, 40.0 to 50.0, 25.0 to 35.0), sink.positions)
    }

    private class FakeInputSource(
        private val keys: ArrayDeque<LongArray>,
        private val touches: ArrayDeque<DoubleArray>
    ) : GlfwInputSource {
        override fun pollKey(output: LongArray): Boolean {
            val next = keys.removeFirstOrNull() ?: return false
            next.copyInto(output)
            return true
        }

        override fun pollTouch(output: DoubleArray): Boolean {
            val next = touches.removeFirstOrNull() ?: return false
            next.copyInto(output)
            return true
        }
    }

    private class RecordingSink : GlfwInputSink {
        val keys = mutableListOf<Triple<Int, Int, Int>>()
        val characters = mutableListOf<Int>()
        val positions = mutableListOf<Pair<Double, Double>>()
        val buttons = mutableListOf<Pair<Int, Int>>()

        override fun key(key: Int, scancode: Int, action: Int, modifiers: Int) {
            keys += Triple(key, action, modifiers)
        }

        override fun character(codePoint: Int) { characters += codePoint }
        override fun cursorPosition(x: Double, y: Double) { positions += x to y }
        override fun mouseButton(button: Int, action: Int, modifiers: Int) { buttons += button to action }
    }
}
