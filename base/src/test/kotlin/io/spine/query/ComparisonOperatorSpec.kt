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

package io.spine.query

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.spine.query.ComparisonOperator.GREATER_THAN
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`ComparisonOperator` should give source names of")
internal class ComparisonOperatorSpec {

    private class Nested

    @Test
    fun `different classes of the compared values`() {
        val exception = shouldThrow<IllegalArgumentException> {
            GREATER_THAN.eval(Nested(), "text")
        }
        exception.message shouldBe "Cannot compare an instance of" +
                " io.spine.query.ComparisonOperatorSpec.Nested" +
                " to an instance of java.lang.String."
    }

    @Test
    fun `an unsupported local class`() {
        class Local

        val exception = shouldThrow<UnsupportedOperationException> {
            GREATER_THAN.eval(Local(), Local())
        }
        exception.message shouldBe
                "Comparison operations are not supported for type ${Local::class.java.name}."
    }
}
