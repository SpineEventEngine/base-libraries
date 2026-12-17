/*
 * Copyright 2026 CodeMatters, Lda.
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software distributed under
 * the License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND,
 * either express or implied. See the License for the specific language governing permissions
 * and limitations under the License.
 */

package io.spine.base

import com.google.protobuf.copy
import io.kotest.matchers.collections.shouldBeStrictlyIncreasing
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.ints.shouldBeInRange
import io.kotest.matchers.ints.shouldBeLessThan
import io.kotest.matchers.shouldBe
import io.spine.base.Time.IncrementalNanos
import io.spine.base.Time.IncrementalNanos.NANOS_PER_MICROSECOND
import io.spine.testing.UtilityClassTest
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

/**
 * Supplements [TimeTest] with tests of random nanoseconds in the emulated time values.
 */
@DisplayName("`Time` should")
internal class TimeSpec : UtilityClassTest<Time>(Time::class.java) {

    companion object {
        private const val NANOS_PER_MILLI = 1_000_000
        private const val CALLS_PER_MILLI = 1_000
    }

    @Test
    fun `provide random nanoseconds in system time`() {
        val nanos = List(CALLS_PER_MILLI) { Time.systemTime().nanos % NANOS_PER_MICROSECOND }

        nanos.distinct().size shouldBeGreaterThan 1
    }

    @Nested internal inner class
    `emulate values within a millisecond which` {

        /**
         * The point in time one second ahead of the current one.
         *
         * It differs from the point last used by [Time.systemTime], so the emulator starts
         * over from zero microseconds.
         */
        private val pointInTime = Time.systemTime().copy { seconds += 1 }

        /**
         * The values obtained before the microseconds are reset, in the order of their creation.
         */
        private val values = List(CALLS_PER_MILLI) { nextValue() }

        private fun nextValue(): Int =
            IncrementalNanos.valueForTime(pointInTime.seconds, pointInTime.nanos)

        @Test
        fun `have random nanoseconds`() {
            val nanos = values.map { it % NANOS_PER_MICROSECOND }

            nanos.distinct().size shouldBeGreaterThan 1
            // The chance of having no value in the upper half of the range is negligible.
            nanos.max() shouldBeGreaterThan NANOS_PER_MICROSECOND / 2
        }

        @Test
        fun `are strictly increasing`() {
            values.shouldBeStrictlyIncreasing()
        }

        @Test
        fun `keep milliseconds intact`() {
            values.forEach {
                it.shouldBeInRange(0 until NANOS_PER_MILLI)
            }
        }

        @Test
        fun `have microseconds incremented by one`() {
            values.forEachIndexed { index, value ->
                value / NANOS_PER_MICROSECOND shouldBe index
            }
        }

        @Test
        fun `restart microseconds when there are too many calls`() {
            nextValue() shouldBeLessThan NANOS_PER_MICROSECOND
        }
    }
}
