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

import com.google.protobuf.Message
import com.google.protobuf.StringValue
import io.kotest.matchers.shouldBe
import io.spine.testing.StubMessage
import io.spine.type.KnownMessage
import java.io.Serial
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`AppQueryMessage` should")
internal class AppQueryMessageSpec {

    @Test
    fun `be a known message`() {
        KnownMessage::class.java.isAssignableFrom(AppQueryMessage::class.java) shouldBe true
    }

    @Test
    fun `be neither a signal nor a routable message`() {
        SignalMessage::class.java.isAssignableFrom(AppQueryMessage::class.java) shouldBe false
        Routable::class.java.isAssignableFrom(AppQueryMessage::class.java) shouldBe false
    }

    @Test
    fun `let the compiler infer the type of the response from the type of the query`() {
        StubQuery().responseClass() shouldBe StringValue::class.java
    }
}

/**
 * Obtains the class of the response to this query.
 *
 * The compiler infers [R] from the type argument of [AppQueryMessage] that the class
 * of the query declares, so a call needs no explicit type argument.
 */
private inline fun <reified R : Message> AppQueryMessage<R>.responseClass(): Class<R> =
    R::class.java

/**
 * A query whose response is a [StringValue].
 */
private class StubQuery : StubMessage(), AppQueryMessage<StringValue> {

    private companion object {
        @Serial
        private const val serialVersionUID: Long = 0L
    }
}
