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

import com.google.common.testing.EqualsTester
import com.google.common.testing.SerializableTester
import com.google.protobuf.Any
import com.google.protobuf.any
import com.google.protobuf.AnyProto
import com.google.protobuf.BoolValue
import com.google.protobuf.Descriptors.Descriptor
import com.google.protobuf.Descriptors.EnumDescriptor
import com.google.protobuf.Descriptors.GenericDescriptor
import com.google.protobuf.Field
import com.google.protobuf.InvalidProtocolBufferException
import com.google.protobuf.StringValue
import com.google.protobuf.Timestamp
import com.google.protobuf.UInt32Value
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldBeEmpty
import io.kotest.matchers.string.shouldContain
import io.spine.base.Identifier
import io.spine.option.EntityOption
import io.spine.protobuf.AnyPacker
import io.spine.protobuf.TypeConverter
import io.spine.protobuf.field
import io.spine.test.type.GreetingService
import io.spine.test.type.Transmission
import io.spine.test.type.Uri
import io.spine.testing.Assertions.assertIllegalArgument
import io.spine.testing.Assertions.assertNpe
import io.spine.testing.TestValues
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

@Suppress("DEPRECATION") // Tests the deprecated `TypeUrl` while it is in use.
@DisplayName("`TypeUrl` should")
internal class TypeUrlSpec {

    /** The descriptor of the type used for the tests.  */
    private val descriptor: Descriptor = StringValue.getDescriptor()

    /** Full proto type name for the type used under the tests.  */
    private val typeName: String = descriptor.fullName

    /** The value of the Type URL.  */
    private val typeUrlValue: String =
        TypeUrl.composeTypeUrl(AnyPacker.TYPE_URL_PREFIX, typeName)

    private val stringValueTypeUrl: TypeUrl = TypeUrl.from(descriptor)

    @Nested internal inner class
    `create an instance by` {

        @Test
        fun `a message`() {
            val msg = TypeConverter.toMessage(Identifier.newUuid())
            val typeUrl = TypeUrl.of(msg)
            assertTypeUrl(typeUrl)
        }

        @Test
        fun `fully-qualified type name`() {
            val typeUrl = TypeName.of(typeName).toUrl()
            assertTypeUrl(typeUrl)
        }

        @Test
        fun `a type URL`() {
            val typeUrl = TypeUrl.parse(typeUrlValue)
            assertTypeUrl(typeUrl)
        }

        @Test
        fun `a type URL with several slashes`() {
            // The type name is the content after the last slash.
            val value = "example.org/types/$typeName"

            val typeUrl = TypeUrl.parse(value)

            typeUrl.prefix() shouldBe "example.org/types"
            typeUrl.typeName().value() shouldBe typeName
            typeUrl.value() shouldBe value
        }

        @Test
        fun `a descriptor of standard Protobuf type`() {
            val typeUrl = TypeUrl.from(descriptor)
            assertTypeUrl(typeUrl)
        }

        @Test
        fun `a descriptor of Spine type`() {
            val descriptor = EntityOption.getDescriptor()
            val expectedUrl = TypeUrl.composeTypeUrl(
                AnyPacker.TYPE_URL_PREFIX,
                descriptor.fullName
            )

            val typeUrl = TypeUrl.from(descriptor)

            typeUrl.value() shouldBe expectedUrl
        }

        @Test
        fun `enum descriptors, with the same prefix for all of them`() {
            assertCreatedTypeUrl(Field.Kind.getDescriptor())
            assertCreatedTypeUrl(EntityOption.Kind.getDescriptor())
        }

        @Test
        fun `by a class`() {
            val typeUrl = TypeUrl.of(StringValue::class.java)
            assertTypeUrl(typeUrl)
        }

        /**
         * Asserts properties that the passed type URL.
         *
         * Assertions are based on the assumption that the passed instance was created by
         * one of the inputs specified as test environment constants declared in this test suite.
         *
         * @see typeUrlValue
         * @see typeName
         * @see typeUrlValue
         */
        private fun assertTypeUrl(typeUrl: TypeUrl) {
            typeUrl.value() shouldBe typeUrlValue
            typeUrl.prefix() shouldBe AnyPacker.TYPE_URL_PREFIX
            typeUrl.typeName().value() shouldBe typeName
            TypeName.from(typeUrl).simpleName() shouldBe StringValue::class.java.simpleName
        }

        private fun assertCreatedTypeUrl(descriptor: EnumDescriptor) {
            val expected = TypeUrl.composeTypeUrl(AnyPacker.TYPE_URL_PREFIX, descriptor.fullName)
            val typeUrl = TypeUrl.from(descriptor)
            typeUrl.value() shouldBe expected
        }
    }

    @Test
    fun `allow an empty prefix when parsing`() {
        TypeUrl.parse("/package.Type").prefix().shouldBeEmpty()
    }

    @Nested internal inner class
    reject {

        @Test
        fun `null URL`() {
            assertNpe { TypeUrl.parse(TestValues.nullRef()) }
        }

        @Test
        fun `empty URL`() {
            assertIllegalArgument { TypeUrl.parse("") }
        }

        @Test
        fun `invalid URL of a packed message`() {
            val any = any {
                typeUrl = "invalid_type_url"
            }
            val exception = assertThrows<RuntimeException> {
                TypeUrl.ofEnclosed(any)
            }
            (exception.cause is InvalidProtocolBufferException) shouldBe true
        }

        @Test
        fun `value without prefix separator`() {
            assertIllegalArgument { TypeUrl.parse("prefix:Type") }
        }

        @Test
        fun `empty type name`() {
            assertIllegalArgument { TypeUrl.parse("type.prefix/") }
        }
    }

    @Test
    fun `obtain prefix`() {
        stringValueTypeUrl.prefix() shouldBe AnyPacker.TYPE_URL_PREFIX
    }

    @Test
    fun `obtain type name`() {
        stringValueTypeUrl.typeName().value() shouldBe typeName
    }

    @Test
    fun `obtain a type name`() {
        stringValueTypeUrl.typeName() shouldBe TypeName.of(typeName)
    }

    @Test
    fun `throw 'UnknownTypeException' when trying to obtain unknown Java class`() {
        val url = TypeUrl.parse("unknown/JavaClass")
        assertUnknownType { url.toJavaClass() }
    }

    @Nested inner class
    `create an instance via 'GenericDescriptor'` {

        @Test
        fun `of message`() {
            TypeUrl.ofTypeOrService(Any.getDescriptor()) shouldBe
                    TypeUrl.of(Any.getDefaultInstance())
        }

        @Test
        fun `of enum`() {
            val descr = Uri.Schema.getDescriptor()
            TypeUrl.ofTypeOrService(descr) shouldBe TypeUrl.from(descr)
        }

        @Test
        fun `of service`() {
            val descr = GreetingService.getDescriptor()
            TypeUrl.ofTypeOrService(descr) shouldBe TypeUrl.from(descr)
        }

        @Test
        fun `rejecting other types of descriptors`() {
            assertRejects(AnyProto.getDescriptor()) // File descriptor.
            assertRejects(Any.getDescriptor().field(1)!!) // Field descriptor.
            assertRejects(Transmission.getDescriptor().realOneofs[0]) // Oneof descriptor.
        }

        private fun assertRejects(d: GenericDescriptor) {
            val exception = assertThrows<IllegalArgumentException> {
                TypeUrl.ofTypeOrService(d)
            }
            exception.message shouldContain "`${d.javaClass.canonicalName}`"
        }
    }

    @Test
    fun `provide equality`() {
        EqualsTester()
            .addEqualityGroup(
                TypeUrl.of(StringValue::class.java),
                TypeUrl.of(StringValue::class.java)
            )
            .addEqualityGroup(TypeUrl.of(Timestamp::class.java))
            .addEqualityGroup(TypeUrl.of(UInt32Value::class.java))
            .testEquals()
    }

    @Test
    fun `ignore the prefix in equality`() {
        val name = StringValue.getDescriptor().fullName
        EqualsTester()
            .addEqualityGroup(
                TypeUrl.of(StringValue::class.java),
                TypeUrl.parse("type.googleapis.com/$name"),
                TypeUrl.parse("type.spine.io/$name"),
                TypeUrl.parse("/$name")
            )
            .addEqualityGroup(TypeUrl.of(Timestamp::class.java))
            .testEquals()
    }

    @Test
    fun `have string representation`() {
        TypeUrl.of(BoolValue::class.java).toString() shouldContain BoolValue::class.java.simpleName
    }

    @Test
    fun `have popular type prefixes`() {
        TypeUrl.Prefix.SPINE.toString() shouldBe "type.spine.io"
        TypeUrl.Prefix.GOOGLE_APIS.toString() shouldBe "type.googleapis.com"
    }

    @Test
    fun `be serializable`() {
        SerializableTester.reserializeAndAssert(TypeUrl.of(Timestamp::class.java))
    }
}
