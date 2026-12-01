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

package io.spine.string

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`FloatStringifier` should")
internal class FloatStringifierSpec :
    AbstractStringifierTest<Float>(Stringifiers.forFloat(), Float::class.javaObjectType) {

    override fun createObject(): Float = 0.5f

    @Test
    fun `parse a string by the boxed 'Float' type`() {
        Stringifiers.fromString("0.5", Float::class.javaObjectType) shouldBe 0.5f
    }

    @Test
    fun `convert extreme values forward and backward`() {
        listOf(Float.MAX_VALUE, -Float.MAX_VALUE, Float.MIN_VALUE).forEach {
            parser().convert(stringifier().convert(it)) shouldBe it
        }
    }

    @Test
    fun `convert infinities forward and backward`() {
        listOf(Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY).forEach {
            parser().convert(stringifier().convert(it)) shouldBe it
        }
    }

    @Test
    fun `convert 'NaN' forward and backward`() {
        val str = stringifier().convert(Float.NaN)
        str shouldBe "NaN"
        parser().convert(str)!!.isNaN() shouldBe true
    }

    @Test
    fun `reject a malformed string`() {
        shouldThrow<NumberFormatException> {
            parser().convert("half")
        }
    }
}
