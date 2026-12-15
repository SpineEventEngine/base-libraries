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

package io.spine.type

import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`UnexpectedTypeException` should")
internal class UnexpectedTypeExceptionSpec {

    private val expected = TypeName.of("given.type.Expected")
    private val actual = TypeName.of("given.type.Actual")

    @Test
    fun `name the expected and the actual types`() {
        val exception = UnexpectedTypeException(expected, actual)

        exception.message shouldContain "`given.type.Expected`"
        exception.message shouldContain "`given.type.Actual`"
    }

    @Test
    @Suppress("DEPRECATION") // Tests the deprecated `TypeUrl` while it is in use.
    fun `name the types of the given type URLs`() {
        val exception = UnexpectedTypeException(
            TypeUrl.parse("type.googleapis.com/given.type.Expected"),
            TypeUrl.parse("p/given.type.Actual")
        )

        exception.message shouldBe UnexpectedTypeException(expected, actual).message
    }
}
