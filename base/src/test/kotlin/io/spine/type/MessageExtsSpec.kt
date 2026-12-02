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

import com.google.protobuf.DynamicMessage
import com.google.protobuf.StringValue
import io.kotest.matchers.shouldBe
import io.spine.given.type.ExplicitInternalType
import io.spine.given.type.ExplicitNonInternalType
import io.spine.given.type.FullVisibilityInInternalFile
import io.spine.given.type.ImplicitInternalType
import io.spine.given.type.NoneVisibilityState
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@DisplayName("Extensions for `Message` in `io.spine.type` package should")
internal class MessageExtsSpec {

    @Test
    fun `provide type name of a message`() {
        ExplicitInternalType.getDefaultInstance().typeName.value shouldBe
                "spine.given.type.ExplicitInternalType"
    }

    @Nested inner class
    `tell if a message is internal` {

        @Test
        fun `by explicit type option`() {
            ExplicitInternalType.getDefaultInstance().isInternal() shouldBe true
        }

        @Test
        fun `by taking the 'internal_all' option from the declaring file`() {
            ImplicitInternalType.getDefaultInstance().isInternal() shouldBe true
        }

        @Test
        fun `letting 'internal_type' set to 'false' override 'internal_all'`() {
            ExplicitNonInternalType.getDefaultInstance().isInternal() shouldBe false
        }

        @Test
        fun `by the deprecated entity visibility`() {
            NoneVisibilityState.getDefaultInstance().isInternal() shouldBe true
            FullVisibilityInInternalFile.getDefaultInstance().isInternal() shouldBe false
        }

        @Test
        fun `by the descriptor of a message which is not generated`() {
            DynamicMessage.getDefaultInstance(ImplicitInternalType.getDescriptor())
                .isInternal() shouldBe true
            DynamicMessage.getDefaultInstance(ExplicitNonInternalType.getDescriptor())
                .isInternal() shouldBe false
        }
    }

    @Test
    fun `tell if a message class is internal`() {
        ExplicitInternalType::class.java.isInternal() shouldBe true
        ImplicitInternalType::class.java.isInternal() shouldBe true
        ExplicitNonInternalType::class.java.isInternal() shouldBe false
        NoneVisibilityState::class.java.isInternal() shouldBe true
        FullVisibilityInInternalFile::class.java.isInternal() shouldBe false
        StringValue::class.java.isInternal() shouldBe false
    }
}
