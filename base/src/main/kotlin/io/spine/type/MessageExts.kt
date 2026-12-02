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

import com.google.protobuf.Descriptors.Descriptor
import com.google.protobuf.GeneratedMessage
import com.google.protobuf.Message
import io.spine.protobuf.defaultInstance

/**
 * Obtains the name of this message type.
 */
public val <T : Message> T.typeName: TypeName
    get() = TypeName.of(this)

/**
 * Tells if this message type is internal to the Bounded Context that declares it.
 *
 * The status comes from the Protobuf options of the message type, as described for
 * [Descriptor.isEffectivelyInternal]. Annotations of the message class are not taken into account.
 *
 * For a generated message, the status is calculated once per class.
 */
public fun <T : Message> T.isInternal(): Boolean =
    if (this is GeneratedMessage) {
        javaClass.isInternal()
    } else {
        descriptorForType.isEffectivelyInternal()
    }

/**
 * Tells if this class of messages is internal to the Bounded Context that declares it.
 *
 * The status comes from the Protobuf options of the message type, as described for
 * [Descriptor.isEffectivelyInternal]. It is calculated once per class.
 */
public fun <M : Message> Class<M>.isInternal(): Boolean = InternalStatus.get(this)

/**
 * Associates classes of generated messages with their internal status
 * using the [ClassValue] API.
 */
private object InternalStatus : ClassValue<Boolean>() {

    override fun computeValue(type: Class<*>): Boolean {
        @Suppress("UNCHECKED_CAST") // It's OK: we control this private API.
        val messageClass = type as Class<Message>
        return messageClass.defaultInstance.descriptorForType.isEffectivelyInternal()
    }
}
