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

package io.spine.protobuf

import com.google.protobuf.DescriptorProtos.FieldOptions
import com.google.protobuf.Message
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.string.shouldContain
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`PrimitiveConverter` should give the source name of")
internal class PrimitiveConverterSpec {

    private class Nested

    private val converter = PrimitiveConverter<Message, Any>()

    @Test
    fun `a message class which is not a wrapper of a primitive`() {
        val exception = shouldThrow<IllegalArgumentException> {
            converter.convert(FieldOptions.getDefaultInstance())
        }
        exception.message shouldContain "`com.google.protobuf.DescriptorProtos.FieldOptions`"
    }

    @Test
    fun `a class which is not a primitive`() {
        val exception = shouldThrow<IllegalArgumentException> {
            converter.reverse().convert(Nested())
        }
        exception.message shouldContain "`io.spine.protobuf.PrimitiveConverterSpec.Nested`"
    }
}
