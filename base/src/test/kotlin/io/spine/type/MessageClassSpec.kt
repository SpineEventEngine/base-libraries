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
import com.google.common.testing.SerializableTester.reserializeAndAssert
import com.google.protobuf.Any
import com.google.protobuf.Message
import com.google.protobuf.StringValue
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.spine.protobuf.AnyPacker
import java.io.Serial
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`MessageClass` should")
internal class MessageClassSpec {

    @Test
    fun `provide equality within the class`() {
        EqualsTester()
            .addEqualityGroup(
                TestMessageClass(MSG_CLASS),
                TestMessageClass(MSG_CLASS),
                TestMessageClass(MSG_CLASS, MSG_TYPE)
            )
            .addEqualityGroup(
                TestMessageClass(MSG_CLASS, OTHER_TYPE),
                TestMessageClass(MSG_CLASS, OTHER_TYPE)
            )
            .testEquals()
    }

    @Test
    fun `use the given type name`() {
        TestMessageClass(MSG_CLASS, OTHER_TYPE).typeName() shouldBe OTHER_TYPE
    }

    @Test
    fun `serialize and deserialize`() {
        reserializeAndAssert(TestMessageClass(MSG_CLASS))
    }

    @Test
    fun `obtain the name of the type`() {
        TestMessageClass(MSG_CLASS).typeName() shouldBe MSG_TYPE
    }

    /**
     * A cursory test obtaining the interfaces extending [Message].
     *
     * Since this module has no code generation that would produce interfaces
     * extending [Message], the test is limited and simply makes use of the method.
     */
    @Test
    fun `obtain super interfaces of a class`() {
        MessageClass.interfacesOf(HierarchyStub::class.java)
            .shouldContainExactlyInAnyOrder(
                SubSubMessage::class.java,
                SubMessage::class.java,
                SuperMessage::class.java
            )
    }

    @Test
    @Suppress("DEPRECATION") // Tests the deprecated API while it is in use.
    fun `support the deprecated type URL API`() {
        val otherUrl = TypeUrl.of(Any::class.java)
        val byUrl = TestMessageClass(MSG_CLASS, otherUrl)

        byUrl.typeName() shouldBe OTHER_TYPE
        byUrl shouldBe TestMessageClass(MSG_CLASS, OTHER_TYPE)
        TestMessageClass(MSG_CLASS).typeUrl() shouldBe TypeUrl.of(MSG_CLASS)
        TestMessageClass(MSG_CLASS).typeUrl().value() shouldBe
                "${AnyPacker.TYPE_URL_PREFIX}/${MSG_TYPE.value()}"
    }

    @Test
    fun `not be equal to an instance of a different type`() {
        @Suppress("EqualsBetweenInconvertibleTypes")
        val equalToString = TestMessageClass(MSG_CLASS).equals("not a message class")
        equalToString shouldBe false
    }

    @Test
    fun `not be equal to a message class wrapping another Java class`() {
        TestMessageClass(StringValue::class.java) shouldNotBe TestMessageClass(Any::class.java)
    }

    private companion object {
        val MSG_CLASS: Class<StringValue> = StringValue::class.java
        val MSG_TYPE: TypeName = TypeName.of(StringValue::class.java)
        val OTHER_TYPE: TypeName = TypeName.of(Any::class.java)
    }
}

/**
 * A test environment class extending the abstract [MessageClass].
 *
 * Declared as a top-level class to avoid capturing an outer instance during
 * the serialization round-trip.
 */
private class TestMessageClass : MessageClass<Message> {

    constructor(value: Class<out Message>) : super(value)

    constructor(value: Class<out Message>, name: TypeName) : super(value, name)

    @Suppress("DEPRECATION") // Tests the deprecated constructor.
    constructor(value: Class<out Message>, url: TypeUrl) : super(value, url)

    private companion object {
        @Serial
        private const val serialVersionUID: Long = 0L
    }
}

private interface SuperMessage : Message

private interface SubMessage : SuperMessage

private interface SubSubMessage : SubMessage

/**
 * A stub type used only via reflection in the interfaces test; never instantiated.
 */
private abstract class HierarchyStub : SubSubMessage
