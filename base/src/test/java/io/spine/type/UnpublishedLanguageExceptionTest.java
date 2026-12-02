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

package io.spine.type;

import io.spine.given.type.ExplicitInternalType;
import io.spine.given.type.ExplicitNonInternalType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.google.common.truth.Truth.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("`UnpublishedLanguageException` should")
class UnpublishedLanguageExceptionTest {

    @Test
    @DisplayName("contain the name of the type in its message")
    void containTypeName() {
        var msg = ExplicitInternalType.getDefaultInstance();
        var typeName = TypeName.of(msg);

        var exception = new UnpublishedLanguageException(msg);

        assertThat(exception.getMessage()).contains(typeName.toString());
    }

    @Test
    @DisplayName("not accept a message which is not internal")
    void rejectPublishedType() {
        var msg = ExplicitNonInternalType.getDefaultInstance();

        assertThrows(IllegalArgumentException.class,
                     () -> new UnpublishedLanguageException(msg));
    }
}
