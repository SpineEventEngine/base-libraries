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

import com.google.protobuf.StringValue
import com.google.protobuf.any
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.spine.protobuf.AnyPacker
import io.spine.test.type.Uri
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@DisplayName("`TypeName` should")
internal class TypeNameSpec {

    private val stringValue = TypeName.of(StringValue.getDescriptor().fullName)

    @Nested inner class
    `obtain the name of a packed message from its type URL` {

        private fun nameIn(url: String) = TypeName.ofEnclosed(any { typeUrl = url })

        @Test
        fun `ignoring its prefix`() {
            nameIn("type.googleapis.com/google.protobuf.StringValue") shouldBe stringValue
            nameIn("type.spine.io/google.protobuf.StringValue") shouldBe stringValue
            nameIn("p/google.protobuf.StringValue") shouldBe stringValue
        }

        @Test
        fun `with several slashes`() {
            nameIn("example.org/types/google.protobuf.StringValue") shouldBe stringValue
        }

        @Test
        fun `with an empty prefix`() {
            nameIn("/google.protobuf.StringValue") shouldBe stringValue
        }

        @Test
        fun `rejecting a URL without a slash`() {
            shouldThrow<IllegalArgumentException> {
                nameIn("google.protobuf.StringValue")
            }
        }

        @Test
        fun `rejecting a URL without a type name`() {
            shouldThrow<IllegalArgumentException> {
                nameIn("type.googleapis.com/")
            }
            shouldThrow<IllegalArgumentException> {
                nameIn("type.googleapis.com/ ")
            }
        }
    }

    @Nested inner class
    `obtain the name of` {

        @Test
        fun `a packed message`() {
            val packed = AnyPacker.pack(StringValue.of("value"))
            TypeName.ofEnclosed(packed) shouldBe stringValue

            val foreign = any { typeUrl = "type.googleapis.com/google.protobuf.StringValue" }
            TypeName.ofEnclosed(foreign) shouldBe stringValue
        }

        @Test
        fun `an enum by its descriptor`() {
            val descriptor = Uri.Schema.getDescriptor()
            TypeName.from(descriptor).value() shouldBe descriptor.fullName
        }

    }
}
