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

package io.spine.base;

import com.google.common.collect.ImmutableSet;
import com.google.common.collect.Sets;
import com.google.protobuf.Any;
import com.google.protobuf.DescriptorProtos.FieldDescriptorProto;
import com.google.protobuf.Descriptors.FieldDescriptor;
import com.google.protobuf.EnumValue;
import com.google.protobuf.Int32Value;
import com.google.protobuf.Int64Value;
import com.google.protobuf.Message;
import com.google.protobuf.ProtocolMessageEnum;
import com.google.protobuf.StringValue;
import io.spine.annotation.VisibleForTesting;
import io.spine.protobuf.AnyPacker;
import io.spine.protobuf.TypeConverter;
import io.spine.string.StringifierRegistry;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.protobuf.DescriptorProtos.FieldDescriptorProto.Type.TYPE_ENUM;
import static com.google.protobuf.DescriptorProtos.FieldDescriptorProto.Type.TYPE_FIXED32;
import static com.google.protobuf.DescriptorProtos.FieldDescriptorProto.Type.TYPE_FIXED64;
import static com.google.protobuf.DescriptorProtos.FieldDescriptorProto.Type.TYPE_INT32;
import static com.google.protobuf.DescriptorProtos.FieldDescriptorProto.Type.TYPE_INT64;
import static com.google.protobuf.DescriptorProtos.FieldDescriptorProto.Type.TYPE_MESSAGE;
import static com.google.protobuf.DescriptorProtos.FieldDescriptorProto.Type.TYPE_SFIXED32;
import static com.google.protobuf.DescriptorProtos.FieldDescriptorProto.Type.TYPE_SFIXED64;
import static com.google.protobuf.DescriptorProtos.FieldDescriptorProto.Type.TYPE_SINT32;
import static com.google.protobuf.DescriptorProtos.FieldDescriptorProto.Type.TYPE_SINT64;
import static com.google.protobuf.DescriptorProtos.FieldDescriptorProto.Type.TYPE_STRING;
import static com.google.protobuf.DescriptorProtos.FieldDescriptorProto.Type.TYPE_UINT32;
import static com.google.protobuf.DescriptorProtos.FieldDescriptorProto.Type.TYPE_UINT64;
import static io.spine.type.Classes.sourceName;
import static io.spine.util.Exceptions.newIllegalArgumentException;
import static io.spine.util.Exceptions.newIllegalStateException;

/**
 * Wrapper of an identifier value.
 *
 * <h2><a id="supported">Supported types of identifiers</a></h2>
 *
 * <p>The following types of IDs are supported:
 * <ul>
 *   <li>{@code String}
 *   <li>{@code Long}
 *   <li>{@code Integer}
 *   <li>A Protobuf enum (a class implementing {@link com.google.protobuf.ProtocolMessageEnum
 *       ProtocolMessageEnum}).
 *   <li>A class implementing {@link Message}.
 * </ul>
 *
 * <p>For a Protobuf enum identifier, the constant with the number zero is reserved by
 * convention for the "undefined" value (a {@code null}-like value). Such a value is treated
 * as an {@linkplain #isEmpty(Object) empty} identifier.
 *
 * <p>To check whether a Protobuf message field may serve as an identifier, use
 * {@link #isSupportedIdType(com.google.protobuf.DescriptorProtos.FieldDescriptorProto.Type)
 * isSupportedIdType()}. It is the single source of truth for this rule; tools such as
 * the Spine compiler delegate to it rather than maintaining their own list.
 *
 * <p>Consider using {@code Message}-based IDs if you want to have typed IDs in your code,
 * and/or if you need to have IDs with some structure inside.
 *
 * <p>Here are the examples of such structural IDs:
 * <ul>
 *   <li>EAN value used in bar codes
 *   <li>ISBN
 *   <li>Phone number.
 * </ul>
 *
 * <h2><a id="first-field">"The first field" convention for IDs</a></h2>
 *
 * <p>Most data in Spine-based applications come in the form of Protobuf messages.
 * If the data has an identity, we use the convention of the first message field.
 *
 * <p>The "first" field is determined by the order in which fields are declared in
 * the Protobuf message definition (reading order from top to bottom), not by the field number.
 * For example, in the following message:
 *
 * <pre>
 * message Example {
 *     string name = 2;
 *     string id = 1;
 * }
 * </pre>
 *
 * the {@code name} field is considered "first" because it appears first in the declaration,
 * even though its field number (2) is greater than {@code id}'s field number (1).
 *
 * <p>This approach provides several benefits:
 * <ul>
 *   <li>Easier to read and understand — developers do not need to mentally sort fields
 *       by their numbers.
 *   <li>Supports field deprecation scenarios — if an ID field needs to be replaced
 *       (e.g., upgrading from {@code int32} to {@code int64}), the new field can be
 *       added at the top while the old field is deprecated in place.
 * </ul>
 *
 * @param <I>
 *         type of the ID
 *
 * @apiNote This class is {@code @Internal} to the framework. It is not annotated as such
 * so that it appears in the public documentation because it holds important information
 * about the supported types, and the "first message field" convention referenced from
 * other public types.
 */
public final class Identifier<I> {

    /** A {@code null} ID string representation. */
    public static final String NULL_ID = "NULL";

    /** An empty ID string representation. */
    static final String EMPTY_ID = "EMPTY";

    /**
     * Protobuf field types that may serve as an identifier.
     *
     * <p>This is the programmatic counterpart of the
     * <a href="#supported">Supported types of identifiers</a> section: a {@code string},
     * every 32-bit and 64-bit integer encoding (Java {@code Integer} and {@code Long}),
     * a Protobuf {@code enum}, and a {@code Message}.
     *
     * @see #isSupportedIdType(FieldDescriptorProto.Type)
     */
    private static final ImmutableSet<FieldDescriptorProto.Type> SUPPORTED_ID_TYPES =
            Sets.immutableEnumSet(
                    TYPE_STRING,
                    TYPE_INT32, TYPE_UINT32, TYPE_SINT32, TYPE_FIXED32, TYPE_SFIXED32,
                    TYPE_INT64, TYPE_UINT64, TYPE_SINT64, TYPE_FIXED64, TYPE_SFIXED64,
                    TYPE_ENUM,
                    TYPE_MESSAGE);

    private final IdType type;
    private final I value;

    private Identifier(IdType type, I value) {
        this.value = value;
        this.type = type;
    }

    static <I> Identifier<I> from(I value) {
        checkNotNull(value);
        var type = IdType.of(value);
        var result = create(type, value);
        return result;
    }

    private static <I> Identifier<I> create(IdType type, I value) {
        return new Identifier<>(type, value);
    }

    private static Identifier<Message> fromMessage(Message value) {
        checkNotNull(value);
        var result = create(IdType.MESSAGE, value);
        return result;
    }

    /**
     * Obtains a default value for an identifier of the passed class.
     *
     * <p>For a Protobuf enum, the default value is the constant with the number zero, which is
     * reserved by convention for the "undefined" value.
     */
    public static <I> I defaultValue(Class<I> idClass) {
        checkNotNull(idClass);
        var type = toType(idClass);
        var result = type.defaultValue(idClass);
        return result;
    }

    /**
     * Obtains the type of this identifier.
     */
    @VisibleForTesting
    IdType type() {
        return type;
    }

    /**
     * Converts the class of identifiers to the corresponding {@linkplain IdType identifier type}.
     *
     * @throws IllegalStateException if there is no matching {@code IdType} for this class
     */
    static <I> IdType toType(Class<I> idClass) {
        for (var type : IdType.values()) {
            if (type.matchClass(idClass)) {
                return type;
            }
        }
        throw unsupportedClass(idClass);
    }

    /**
     * Verifies if the passed value of the identifier is empty.
     *
     * <p>Always returns {@code false} for long and integer values.
     *
     * <p>For string and message identifiers, the method verifies the values.
     *
     * <p>A string identifier is empty if it contains an empty string.
     *
     * <p>An enum identifier is empty if it holds the constant with the number zero, which is
     * reserved by convention for the "undefined" value.
     *
     * @param value
     *         the value to check
     * @param <I>
     *         the type of the identifier
     * @return {@code true} if the identifier is empty;
     *         {@code false} otherwise
     */
    public static <I> boolean isEmpty(I value) {
        checkNotNull(value);
        var id = from(value);
        if (id.type == IdType.INTEGER || id.type == IdType.LONG) {
            return false;
        }
        if (id.type == IdType.ENUM) {
            return isUndefinedEnum((ProtocolMessageEnum) value);
        }

        var str = id.toString();
        var result = EMPTY_ID.equals(str);
        return result;
    }

    /**
     * Tells if the passed Protobuf enum value is the "undefined" constant
     * with the number zero.
     *
     * <p>The {@code UNRECOGNIZED} constant generated by Protobuf is not considered empty
     * because calling {@link ProtocolMessageEnum#getNumber()} on it throws an exception.
     */
    private static boolean isUndefinedEnum(ProtocolMessageEnum value) {
        // The value is always a Java enum constant, as ensured by `IdType.ENUM.matchValue()`.
        // `UNRECOGNIZED` is excluded first because calling `getNumber()` on it throws.
        return !"UNRECOGNIZED".equals(((Enum<?>) value).name())
                && value.getNumber() == 0;
    }

    static <I> IllegalArgumentException unsupported(I id) {
        return newIllegalArgumentException("ID of unsupported type encountered: `%s`.", id);
    }

    private static <I> IllegalArgumentException unsupportedClass(Class<I> idClass) {
        return newIllegalArgumentException("Unsupported ID class encountered: `%s`.",
                                           sourceName(idClass));
    }

    /**
     * Ensures that the passed class of identifiers is {@linkplain Identifier supported}.
     *
     * @param <I>
     *         the type of the ID
     * @param idClass
     *         the class of IDs
     * @throws IllegalArgumentException
     *         if the class of IDs is not of a supported type
     */
    @SuppressWarnings("UnnecessaryJavaDocLink") /* We cannot link to HTML ID `#supported`
        until Java 18. So we link to the class Javadoc where the header comes first. */
    public static <I> void checkSupported(Class<I> idClass) {
        checkNotNull(idClass);
        // Even though `getType()` can never return null, we use its return value here
        // instead of annotating the method so that the returned value can be ignored
        // just because of this one usage.
        var type = toType(idClass);
        checkNotNull(type);
    }

    /**
     * Tells whether a Protobuf field of the given type may serve as an identifier.
     *
     * <p>This method classifies the <em>type</em> of the field only. A {@code repeated} or
     * a {@code map} field can never be an identifier regardless of its element type, so the
     * caller must reject such fields separately — this method considers only the singular
     * type. By the same token, {@code TYPE_GROUP} (a Protobuf 2 construct) is not a supported
     * identifier type.
     *
     * <p>This is the single source of truth for the
     * <a href="#supported">supported identifier types</a>. Tools that decide whether
     * a message field can be used as an ID (such as the Spine compiler) should delegate here
     * instead of maintaining their own list.
     *
     * @param type
     *         the type of the field
     * @return {@code true} if a field of this type can be an identifier;
     *         {@code false} otherwise
     * @see #isSupportedIdType(FieldDescriptor)
     */
    public static boolean isSupportedIdType(FieldDescriptorProto.Type type) {
        checkNotNull(type);
        return SUPPORTED_ID_TYPES.contains(type);
    }

    /**
     * Tells whether the given field may serve as an identifier, considering its type only.
     *
     * <p>Like {@link #isSupportedIdType(FieldDescriptorProto.Type)}, this method does not
     * take the cardinality of the field into account — a {@code repeated} or a {@code map}
     * field can never be an identifier even if its element type is supported.
     *
     * @param field
     *         the field to check
     * @return {@code true} if a field of this type can be an identifier;
     *         {@code false} otherwise
     * @see #isSupportedIdType(FieldDescriptorProto.Type)
     */
    public static boolean isSupportedIdType(FieldDescriptor field) {
        checkNotNull(field);
        return isSupportedIdType(field.toProto().getType());
    }

    /**
     * Wraps the passed ID value into an instance of {@link Any}.
     *
     * <p>The passed value must be of one of the supported types listed below.
     * The type of the value wrapped into the returned instance is defined by the type
     * of the passed value:
     * <ul>
     *   <li>For classes implementing {@link Message} — the value of the message itself
     *   <li>For {@code String} — {@link StringValue}
     *   <li>For {@code Long} — {@link Int64Value}
     *   <li>For {@code Integer} — {@link Int32Value}
     *   <li>For a Protobuf enum — {@link EnumValue}
     * </ul>
     *
     * @param id
     *         the value to wrap
     * @param <I>
     *         the type of the value
     * @return instance of {@link Any} with the passed value
     * @throws IllegalArgumentException
     *         if the passed value is not of the supported type
     */
    public static <I> Any pack(I id) {
        checkNotNull(id);
        var identifier = from(id);
        var anyId = identifier.pack();
        return anyId;
    }

    /**
     * Extracts an ID value from the passed {@code Any} instance.
     *
     * <p>The returned type depends on the type of the message wrapped into {@code Any}:
     * <ul>
     *   <li>{@code String} for unwrapped {@link StringValue}
     *   <li>{@code Integer} for unwrapped {@link Int32Value}
     *   <li>{@code Long} for unwrapped {@link Int64Value}
     *   <li>unwrapped {@code Message} instance if its type is none of the above
     * </ul>
     *
     * <p>A Protobuf enum identifier packed as {@link EnumValue}
     * is returned as the raw {@code EnumValue} message, because reconstructing the original enum
     * constant requires its class. Use {@link #unpack(Any, Class)} to obtain the enum constant.
     *
     * @param any
     *         the ID value wrapped into {@code Any}
     * @return unwrapped ID
     */
    public static Object unpack(Any any) {
        checkNotNull(any);
        var unpacked = AnyPacker.unpack(any);
        for (var type : IdType.values()) {
            if (type.matchMessage(unpacked)) {
                var result = type.fromMessage(unpacked);
                return result;
            }
        }
        /*
            This branch is highly unlikely because of the following:
             1) `StringValue`, `Int32Value`, `Int64Value` are covered by `IdType.STRING`,
                `IdType.INTEGER`, and `IdType.LONG` correspondingly. They would "intercept" an
                unpacked value in the `for` loop above.
             2) The `IdType.MESSAGE` accepts (!) all the types but `StringValue`, `Int32Value`,
                or `Int64Value`. It does so because it does not "intercept" the message-based value
                of another "primitive" type of identifiers. That's why anything like `BooleanValue`,
                or event `Empty` would be recognized as valid `Message`-based identifier. And we
                want to keep it this way for flexibility. E.g. someone may want to arrange
                a singleton `ProcessManager` having `Empty` as an identifier. So be it!
        */
        throw unsupported(unpacked);
    }

    /**
     * Does the same as {@link #unpack(com.google.protobuf.Any)} and
     * additionally casts the ID to the specified class.
     *
     * <p>If {@code idClass} is a Protobuf enum, the value packed as
     * {@link EnumValue} is converted back to the corresponding
     * enum constant. This is the only way to restore an enum identifier, because the packed
     * {@code EnumValue} does not preserve the enum type.
     *
     * @param any
     *         the ID value wrapped into {@code Any}
     * @param idClass
     *         the class of the packed ID
     * @param <I>
     *         the type of the packed ID
     * @return unwrapped ID
     */
    public static <I> I unpack(Any any, Class<I> idClass) {
        checkNotNull(any);
        checkNotNull(idClass);
        // Restrict to an actual Java `enum` (not merely a `ProtocolMessageEnum` implementor),
        // mirroring `IdType.ENUM.matchClass()`. The `ProtocolMessageEnum` interface itself is
        // assignable but is not an enum and cannot be converted by `TypeConverter`.
        if (idClass.isEnum() && ProtocolMessageEnum.class.isAssignableFrom(idClass)) {
            return TypeConverter.toObject(any, idClass);
        }
        var identifier = unpack(any);
        return idClass.cast(identifier);
    }

    /**
     * Generates a new random UUID.
     *
     * @return the generated value
     * @see UUID#randomUUID()
     */
    public static String newUuid() {
        var id = UUID.randomUUID()
                     .toString();
        return id;
    }

    /**
     * Converts the passed ID into a short string meant for display.
     *
     * <p>Use the result in texts that people read, such as log entries and error messages.
     *
     * <p>The result depends on the kind of the ID:
     * <ul>
     *   <li>For {@code String}, {@code Long}, and {@code Integer} — the result of
     *       {@link Object#toString()}.
     *   <li>For a Protobuf enum — the {@linkplain Enum#name() name} of the constant.
     *   <li>For a {@link Message} — the output of the stringifier registered for the class of
     *       the message in the {@link StringifierRegistry}. If there is no such stringifier,
     *       the result depends on how many fields of the message are set:
     *       <ul>
     *         <li>One field — the value of the field without its name. If the value is
     *             a message, it is converted by these same rules.
     *         <li>Several fields — the names and the values of the fields in one line,
     *             for example, {@code name="abc" number=1}.
     *         <li>No fields — {@code "EMPTY"}.
     *       </ul>
     *   <li>For {@link Any} — the result for the packed message.
     *   <li>For {@code null} — the {@link #NULL_ID}.
     * </ul>
     *
     * <p>If the conversion gives an empty string, the result is {@code "EMPTY"}.
     *
     * <p><strong>The result is not unique.</strong> Different IDs may give the same string,
     * even if they are of the same type. For example, if an ID type has the {@code domain} and
     * {@code value} fields in a {@code oneof}, an ID with the domain {@code example.org} and
     * an ID with the value {@code example.org} both give {@code "example.org"}.
     *
     * <p>Do not use the result as a key or a stored value, and do not compare IDs by it.
     * Use {@link io.spine.string.Stringifiers#toString(Object) Stringifiers.toString()} instead.
     * By default, it converts a message to compact JSON, which tells such IDs apart.
     * If a custom stringifier is registered for the ID type, make sure that it also gives
     * different strings for different IDs.
     *
     * @param id
     *         the value to convert
     * @param <I>
     *         the type of the ID
     * @return the string to display, never empty
     * @throws IllegalArgumentException
     *         if the type of the ID is not <a href="#supported">supported</a>, or
     *         if the passed {@link Any} does not specify the type of the packed message
     * @throws io.spine.type.UnknownTypeException
     *         if there is no Java class for the message packed into the passed {@link Any}
     */
    public static <I> String toString(@Nullable I id) {
        if (id == null) {
            return NULL_ID;
        }

        Identifier<?> identifier;
        if (id instanceof Any idAny) {
            var unpacked = AnyPacker.unpack(idAny);
            identifier = fromMessage(unpacked);
        } else {
            identifier = from(id);
        }

        var result = identifier.toString();
        return result;
    }

    private Any pack() {
        var result = type.pack(value);
        return result;
    }

    @Override
    @SuppressWarnings("UnnecessaryDefault") // have `default` for future extensibility.
    public String toString() {
        var result = switch (type) {
            case INTEGER,
                 LONG,
                 STRING -> value.toString();
            case ENUM -> ((Enum<?>) value).name();
            case MESSAGE -> MessageIdToString.convert((Message) value);
            default -> throw newIllegalStateException(
                    "`toString()` is not supported for type: `%s`.", type
            );
        };
        if (result.isEmpty()) {
            result = EMPTY_ID;
        }
        return result;
    }
}
