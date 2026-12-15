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

import com.google.protobuf.Message
import com.google.protobuf.StringValue
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`KnownMessage` should")
internal class KnownMessageSpec {

    @Test
    fun `obtain the name of its type`() {
        val message = Known(StringValue.of("value"))

        message.typeName() shouldBe TypeName.of(StringValue.getDescriptor().fullName)
    }
}

/**
 * Stands for a generated message implementing [KnownMessage].
 */
private class Known(message: Message) : KnownMessage, Message by message
