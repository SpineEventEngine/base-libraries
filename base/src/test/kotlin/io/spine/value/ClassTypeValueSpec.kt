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

package io.spine.value

import io.kotest.matchers.shouldBe
import java.io.Serial
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`ClassTypeValue` should")
internal class ClassTypeValueSpec {

    @Test
    fun `give the name of a top-level class in 'toString()'`() {
        StubClassValue(String::class.java).toString() shouldBe "java.lang.String"
    }

    @Test
    fun `give the name of a nested class in 'toString()' as in the source code`() {
        StubClassValue(Map.Entry::class.java).toString() shouldBe "java.util.Map.Entry"
    }
}

private class StubClassValue(value: Class<*>) : ClassTypeValue<Any>(value) {

    private companion object {
        @Serial
        private const val serialVersionUID: Long = 0L
    }
}
