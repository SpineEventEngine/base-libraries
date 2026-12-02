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
import io.spine.code.proto.EntityStateOption
import io.spine.option.EntityOption
import io.spine.type.ApiOption.beta
import io.spine.type.ApiOption.experimental
import io.spine.type.ApiOption.internal
import io.spine.type.ApiOption.spi
import kotlin.jvm.optionals.getOrNull

/**
 * Tells if the type represented by this [Descriptor] is marked as `beta`.
 * If the option value is not set in the type, returns `null`.
 */
public fun Descriptor.isBeta(): Boolean? = optionValueOrNull(beta())

/**
 * Tells if the type represented by this [Descriptor] is marked as `experimental_type`.
 * If the option value is not set in the type, returns `null`.
 */
public fun Descriptor.isExperimental(): Boolean? = optionValueOrNull(experimental())

/**
 * Tells if the type represented by this [Descriptor] is marked as `internal_type`.
 * If the option value is not set in the type, returns `null`.
 *
 * @see isEffectivelyInternal
 */
public fun Descriptor.isInternal(): Boolean? = optionValueOrNull(internal())

/**
 * Tells if the type represented by this [Descriptor] is internal to the Bounded Context
 * that declares it.
 *
 * Unlike [Descriptor.isInternal], this function takes into account all the options that affect
 * the status of the type. The first of the following rules that applies gives the result:
 *
 *  1. The `internal_type` option of the type gives its value, if set.
 *  2. The deprecated `(entity).visibility` option of the type: `NONE` makes the type internal,
 *     while `SUBSCRIBE`, `QUERY`, and `FULL` make it not internal. `DEFAULT` has no effect.
 *  3. The `internal_all` option of the file declaring the type gives its value, if set.
 *  4. Otherwise, the type is not internal.
 *
 * So, `(internal_type) = false` makes a type declared in a file marked with `internal_all`
 * available outside the Bounded Context.
 */
public fun Descriptor.isEffectivelyInternal(): Boolean =
    isInternal()
        ?: internalByDeprecatedVisibility()
        ?: file.allTypesAreInternal()
        ?: false

/**
 * Obtains the internal status implied by the deprecated `(entity).visibility` option
 * of this type, or `null` if the option does not imply any status.
 */
@Suppress("DEPRECATION") /* Reason: backward compatibility with `(entity).visibility`,
   deprecated by the repository owner in favor of `(internal_type)` and `(internal_all)`. */
private fun Descriptor.internalByDeprecatedVisibility(): Boolean? {
    val entity = EntityStateOption.valueOf(this).getOrNull() ?: return null
    return when (entity.visibility) {
        EntityOption.Visibility.NONE -> true
        EntityOption.Visibility.SUBSCRIBE,
        EntityOption.Visibility.QUERY,
        EntityOption.Visibility.FULL -> false
        EntityOption.Visibility.DEFAULT,
        EntityOption.Visibility.UNRECOGNIZED -> null
    }
}

/**
 * Tells if the type represented by this [Descriptor] is marked as `spi_type`.
 * If the option value is not set in the type, returns `null`.
 */
public fun Descriptor.isSpi(): Boolean? = optionValueOrNull(spi())

private fun Descriptor.optionValueOrNull(opt: ApiOption): Boolean? =
    opt.findIn(this).getOrNull()
