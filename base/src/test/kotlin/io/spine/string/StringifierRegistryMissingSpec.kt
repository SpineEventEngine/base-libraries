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

import com.google.common.reflect.TypeToken
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`StringifierRegistry` should")
internal class StringifierRegistryMissingSpec {

    @Test
    fun `throw when no stringifier is registered for a non-enum, non-message type`() {
        shouldThrow<MissingStringifierException> {
            StringifierRegistry.getFor<Any>(Any::class.java)
        }
    }

    @Test
    fun `give the source name of a class without a stringifier`() {
        val exception = shouldThrow<MissingStringifierException> {
            StringifierRegistry.getFor<Any>(Map.Entry::class.java)
        }
        exception.message shouldBe
                "No stringifier registered for the type: java.util.Map.Entry"
    }

    @Test
    fun `give the name of a generic type without a stringifier`() {
        val listOfStrings = object : TypeToken<List<String>>() {}.type
        val exception = shouldThrow<MissingStringifierException> {
            StringifierRegistry.getFor<Any>(listOfStrings)
        }
        exception.message shouldContain listOfStrings.typeName
    }
}
