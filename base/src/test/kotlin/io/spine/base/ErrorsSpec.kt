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

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`Errors` should set the type of an error from")
internal class ErrorsSpec {

    private class NestedException : RuntimeException("nested")

    @Test
    fun `a nested class of a throwable`() {
        val error = Errors.fromThrowable(NestedException())

        error.type shouldBe "io.spine.base.ErrorsSpec.NestedException"
    }

    @Test
    fun `a local class of a throwable`() {
        class LocalException : RuntimeException("local")

        assertType(LocalException())
    }

    @Test
    fun `an anonymous class of a throwable`() {
        assertType(object : RuntimeException("anonymous") {})
    }

    @Test
    fun `an anonymous class of a root cause`() {
        val cause = object : RuntimeException("anonymous") {}

        val error = Errors.causeOf(IllegalStateException(cause))

        error.type shouldBe cause.javaClass.name
    }

    private fun assertType(throwable: Throwable) {
        val error = Errors.fromThrowable(throwable)

        error.type shouldBe throwable.javaClass.name
    }
}
