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

package io.spine.code.proto

import com.google.common.testing.EqualsTester
import com.google.protobuf.Any
import com.google.protobuf.DescriptorProtos.DescriptorProto
import com.google.protobuf.DescriptorProtos.EnumDescriptorProto
import com.google.protobuf.DescriptorProtos.EnumValueDescriptorProto
import com.google.protobuf.DescriptorProtos.FileDescriptorProto
import com.google.protobuf.DescriptorProtos.FileDescriptorSet
import com.google.protobuf.Descriptors.Descriptor
import com.google.protobuf.Descriptors.FileDescriptor
import com.google.protobuf.Duration
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.containOnly
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.should
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain as shouldContainString
import io.spine.type.MessageType
import io.spine.type.TypeName
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@DisplayName("`TypeSet` should")
internal class TypeSetTest {

    @Test
    fun `obtain messages and enums from a file`() {
        val fileName = FileName.of("google/protobuf/descriptor.proto")
        /* The file is present in resources. */
        val file = fileSet.tryFind(fileName).get()
        val typeSet = TypeSet.from(file)

        assertNotEmpty(typeSet)
        val expectedTypeName = TypeName.from(FileDescriptorSet.getDescriptor())
        typeSet.contains(expectedTypeName) shouldBe true
    }

    @Test
    @DisplayName("obtain message and enums")
    fun fromSet() {
        val typeSet = TypeSet.from(fileSet)
        assertNotEmpty(typeSet)

        // We have a number of test service declarations for testing annotations.
        typeSet.serviceTypes().shouldNotBeEmpty()
    }

    @Test
    fun `obtain message types from a 'TypeSet'`() {
        val messageTypes = TypeSet.onlyMessages(fileSet)

        messageTypes shouldContain MessageType.of(Any.getDefaultInstance())
        messageTypes shouldContain MessageType.of(Duration.getDefaultInstance())
    }

    @Test
    fun `obtain message types from a file descriptor`() {
        val fileName = FileName.of("google/protobuf/any.proto")
        val file = fileSet.tryFind(fileName).get()
        val messageTypes = TypeSet.onlyMessages(file)

        messageTypes should containOnly(MessageType.of(Any.getDefaultInstance()))
    }

    @Test
    fun `add message types in bulk via the builder`() {
        val anyType = MessageType.of(Any.getDefaultInstance())
        val durationType = MessageType.of(Duration.getDefaultInstance())
        val typeSet = TypeSet.newBuilder()
            .addAll(listOf(anyType, durationType))
            .build()

        typeSet.messageTypes() shouldContain anyType
        typeSet.messageTypes() shouldContain durationType
    }

    @Test
    fun `support equality`() {
        val first = TypeSet.from(fileSet)
        val second = TypeSet.from(fileSet)
        val empty = TypeSet.newBuilder().build()

        EqualsTester()
            .addEqualityGroup(first, second)
            .addEqualityGroup(empty)
            .testEquals()
    }

    @Test
    fun `print its type names`() {
        val typeSet = TypeSet.from(fileSet)
        typeSet.toString() shouldContainString "messageTypes"
    }

    @Nested inner class
    `for two types with the same name` {

        private val twinName = TypeName.of("given.clash.Twin")

        @Test
        fun `reject them in a union if their files have different paths`() {
            val first = TypeSet.from(file("given/clash/first.proto", "Twin"))
            val second = TypeSet.from(file("given/clash/second.proto", "Twin"))

            val exception = shouldThrow<IllegalStateException> {
                first.union(second)
            }
            exception.message.let {
                it shouldContainString twinName.value()
                it shouldContainString "given/clash/first.proto"
                it shouldContainString "given/clash/second.proto"
            }
        }

        @Test
        fun `reject them in the builder if their files have different paths`() {
            val first = MessageType(file("given/clash/first.proto", "Twin").messageTypes.single())
            val second = MessageType(file("given/clash/second.proto", "Twin").messageTypes.single())
            val builder = TypeSet.newBuilder().add(first)

            shouldThrow<IllegalStateException> {
                builder.add(second)
            }
            shouldThrow<IllegalStateException> {
                TypeSet.newBuilder().addAll(listOf(first, second))
            }
        }

        @Test
        fun `reject a message and an enum with the same name`() {
            val messages = TypeSet.from(file("given/clash/first.proto", "Twin"))
            val enums = TypeSet.from(fileWithEnum("given/clash/second.proto", "Twin"))

            shouldThrow<IllegalStateException> {
                messages.union(enums)
            }
        }

        @Test
        fun `reject a message and an enum with the same name from one file path`() {
            val path = "given/clash/versioned.proto"
            val messages = TypeSet.from(file(path, "Twin"))
            val enums = TypeSet.from(fileWithEnum(path, "Twin"))

            shouldThrow<IllegalStateException> {
                messages.union(enums)
            }
        }

        @Test
        fun `treat them as one type if their files have the same path`() {
            val path = "given/clash/versioned.proto"
            val older = TypeSet.from(file(path, "Twin"))
            val newer = TypeSet.from(file(path, "Twin", "AddedLater"))

            val union = older.union(newer)

            union.size() shouldBe 2
            union.contains(twinName) shouldBe true
            union.contains(TypeName.of("given.clash.AddedLater")) shouldBe true
        }

        @Test
        fun `treat a subclass of 'MessageType' as the same kind of type`() {
            val descriptor = file("given/clash/wrapped.proto", "Twin").messageTypes.single()

            val typeSet = TypeSet.newBuilder()
                .add(MessageType(descriptor))
                .add(WrappedMessageType(descriptor))
                .build()

            typeSet.size() shouldBe 1
        }

        @Test
        fun `accept a set with types already in this set`() {
            val all = TypeSet.from(fileSet)

            all.union(TypeSet.from(fileSet)) shouldBe all
        }
    }

    /**
     * A wrapper of a message descriptor of its own class, as a library may declare.
     */
    private class WrappedMessageType(descriptor: Descriptor) : MessageType(descriptor)

    private fun assertNotEmpty(typeSet: TypeSet) {
        typeSet.isEmpty shouldBe false
        typeSet.allTypes().shouldNotBeEmpty()
        typeSet.messageTypes().shouldNotBeEmpty()
        typeSet.enumTypes().shouldNotBeEmpty()
    }

    companion object {
        private val fileSet = FileSet.load()

        private fun file(path: String, vararg messages: String): FileDescriptor {
            val messageTypes = messages.map { DescriptorProto.newBuilder().setName(it).build() }
            val proto = fileProto(path)
                .addAllMessageType(messageTypes)
                .build()
            return FileDescriptor.buildFrom(proto, arrayOf())
        }

        private fun fileWithEnum(path: String, enumName: String): FileDescriptor {
            val value = EnumValueDescriptorProto.newBuilder()
                .setName("${enumName.uppercase()}_UNKNOWN")
                .setNumber(0)
            val proto = fileProto(path)
                .addEnumType(EnumDescriptorProto.newBuilder().setName(enumName).addValue(value))
                .build()
            return FileDescriptor.buildFrom(proto, arrayOf())
        }

        private fun fileProto(path: String): FileDescriptorProto.Builder =
            FileDescriptorProto.newBuilder()
                .setName(path)
                .setPackage("given.clash")
                .setSyntax("proto3")
    }
}
