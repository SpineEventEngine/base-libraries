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

import com.google.errorprone.annotations.Immutable;
import com.google.protobuf.Any;
import com.google.protobuf.AnyOrBuilder;
import com.google.protobuf.Descriptors.Descriptor;
import com.google.protobuf.Descriptors.EnumDescriptor;
import com.google.protobuf.Descriptors.GenericDescriptor;
import com.google.protobuf.Descriptors.ServiceDescriptor;
import com.google.protobuf.InvalidProtocolBufferException;
import com.google.protobuf.Message;
import io.spine.annotation.Internal;
import io.spine.annotation.VisibleForTesting;
import io.spine.protobuf.AnyPacker;
import io.spine.protobuf.Messages;

import java.io.Serial;
import java.io.Serializable;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import static io.spine.type.Classes.sourceName;
import static io.spine.util.Exceptions.newIllegalArgumentException;
import static io.spine.util.Preconditions2.checkNotEmptyOrBlank;
import static java.lang.String.format;

/**
 * A URL of a Protobuf type.
 *
 * <p>Consists of the two parts separated with the last slash of the URL.
 * The first part is the type URL prefix (for example, {@code "type.googleapis.com"}).
 * The prefix is arbitrary: it may be empty or contain slashes itself.
 * The second part is a {@linkplain Descriptor#getFullName()
 * fully-qualified Protobuf type name}.
 *
 * <p>This follows the contract of the {@code type_url} field of {@link Any}, which
 * identifies the type by the content after the last slash.
 *
 * <p>The prefix does not take part in the identity of a type URL: two type URLs with
 * the same type name are equal whatever their prefixes are. Type URLs created for
 * a type, rather than parsed, have the {@link AnyPacker#TYPE_URL_PREFIX} prefix.
 *
 * @see Any#getTypeUrl()
 * @deprecated a type URL identifies a type by the type name alone, so this class adds
 *         nothing to {@link TypeName}. Please use {@link TypeName} instead:
 *         {@link TypeName#ofEnclosed(AnyOrBuilder)} for packed messages,
 *         and {@link TypeName#from(Descriptor)} or {@link TypeName#from(EnumDescriptor)}
 *         for descriptors.
 */
@Deprecated
@Immutable
public final class TypeUrl implements Serializable {

    @Serial
    private static final long serialVersionUID = 0L;

    /** The prefix of the type URL. */
    private final String prefix;

    /** The name of the Protobuf type. */
    private final TypeName typeName;

    private TypeUrl(String prefix, String typeName) {
        this.prefix = checkNotNull(prefix);
        this.typeName = TypeName.of(checkNotEmptyOrBlank(typeName));
    }

    /**
     * Creates a new {@code TypeUrl}.
     */
    private static TypeUrl create(String prefix, String typeName) {
        return new TypeUrl(prefix, typeName);
    }

    @VisibleForTesting
    static String composeTypeUrl(String prefix, String typeName) {
        var url = prefix + AnyPacker.TYPE_URL_SEPARATOR + typeName;
        return url;
    }

    /**
     * Creates a new type URL taking it from the passed message instance.
     *
     * @param msg an instance to get the type URL from
     */
    public static TypeUrl of(Message msg) {
        checkNotNull(msg);
        return from(msg.getDescriptorForType());
    }

    /**
     * Creates a new instance by the passed message descriptor taking its type URL.
     *
     * @param descriptor the descriptor of the type
     */
    public static TypeUrl from(Descriptor descriptor) {
        checkNotNull(descriptor);
        return ofTypeOrService(descriptor);
    }

    /**
     * Creates a new instance by the passed enum descriptor taking its type URL.
     *
     * @param descriptor the descriptor of the type
     */
    public static TypeUrl from(EnumDescriptor descriptor) {
        checkNotNull(descriptor);
        return ofTypeOrService(descriptor);
    }

    /**
     * Creates a new instance by the passed service descriptor taking its type URL.
     *
     * @param descriptor the descriptor of the type
     */
    public static TypeUrl from(ServiceDescriptor descriptor) {
        checkNotNull(descriptor);
        return ofTypeOrService(descriptor);
    }

    /**
     * Obtains a type URL of a descriptor representing a message type, enum type, or service.
     *
     * @param descriptor
     *         the descriptor for obtaining the type URL
     * @return the type URL
     * @throws IllegalArgumentException if the given descriptor is not of one of these
     *         types: {@link Descriptor}, {@link EnumDescriptor},{@link ServiceDescriptor}
     */
    public static TypeUrl ofTypeOrService(GenericDescriptor descriptor) {
        checkNotNull(descriptor);
        if(!(descriptor instanceof Descriptor ||
             descriptor instanceof EnumDescriptor ||
             descriptor instanceof ServiceDescriptor)) {
            throw newIllegalArgumentException(
                    "Only messages, enums, or services can have type URLs." +
                            " Encountered: `%s`.", sourceName(descriptor.getClass())
            );
        }
        return create(AnyPacker.TYPE_URL_PREFIX, descriptor.getFullName());
    }

    /**
     * Creates a new instance from the passed type URL.
     *
     * <p>The type name is the part of the URL after the last slash.
     * The prefix is everything before that slash.
     *
     * @param typeUrl the type URL of a Protobuf declaration such as message, enum, or service
     * @throws IllegalArgumentException
     *         if the passed value contains no slash, or if the type name is empty
     */
    @Internal
    public static TypeUrl parse(String typeUrl) {
        checkNotNull(typeUrl);
        checkArgument(!typeUrl.isEmpty());
        checkTypeUrlFormat(typeUrl);
        var result = doParse(typeUrl);
        return result;
    }

    private static void checkTypeUrlFormat(String str) {
        if (str.indexOf(AnyPacker.TYPE_URL_SEPARATOR) < 0) {
            throw newIllegalArgumentException("Malformed type URL: `%s`.", str);
        }
    }

    private static TypeUrl doParse(String typeUrl) {
        var separatorIndex = typeUrl.lastIndexOf(AnyPacker.TYPE_URL_SEPARATOR);
        if (separatorIndex < 0) {
            throw malformedTypeUrl(typeUrl);
        }
        var prefix = typeUrl.substring(0, separatorIndex);
        var typeName = typeUrl.substring(separatorIndex + 1);
        return create(prefix, typeName);
    }

    private static IllegalArgumentException malformedTypeUrl(String typeUrl) {
        var errMsg = format("Invalid Protobuf type URL encountered: `%s`.", typeUrl);
        throw new IllegalArgumentException(new InvalidProtocolBufferException(errMsg));
    }

    /**
     * Obtains the type URL of the message enclosed into the instance of {@link Any}.
     *
     * @param any the instance of {@code Any} containing a {@code Message} instance of interest
     * @return a type URL
     * @throws IllegalArgumentException
     *         if the type URL of the passed {@code Any} contains no slash,
     *         or if its type name is empty
     * @see #parse(String)
     */
    public static TypeUrl ofEnclosed(AnyOrBuilder any) {
        var typeUrl = doParse(any.getTypeUrl());
        return typeUrl;
    }

    /**
     * Obtains the type URL for the passed message class.
     */
    public static TypeUrl of(Class<? extends Message> cls) {
        var defaultInstance = Messages.getDefaultInstance(cls);
        var result = of(defaultInstance);
        return result;
    }

    /**
     * Returns a message {@link Class} corresponding to the Protobuf type represented
     * by this type URL.
     *
     * @return the Java class representing the Protobuf type
     * @throws UnknownTypeException if there is no corresponding Java class
     */
    public Class<?> toJavaClass() throws UnknownTypeException {
        return type().javaClass();
    }

    /**
     * Returns a message {@link Class} corresponding to the Protobuf message type represented
     * by this type URL.
     *
     * <p>This is a convenience method. Use it only when you are sure the {@code TypeUrl} represents
     * a message (i.e., not an enum).
     *
     * @throws IllegalStateException if the type URL represents an enum
     */
    public <T extends Message> Class<T> getMessageClass() throws UnknownTypeException {
        return typeName().toMessageClass();
    }

    /**
     * Obtains the prefix of the type URL.
     */
    public String prefix() {
        return prefix;
    }

    /**
     * Obtains the value of the type URL.
     */
    @Override
    public String toString() {
        return value();
    }

    /**
     * Obtains the type name component of this type URL.
     */
    public TypeName typeName() {
        return typeName;
    }

    /**
     * Obtains the string representation of the URL.
     */
    public String value() {
        var result = composeTypeUrl(prefix, typeName.value());
        return result;
    }

    private Type<?, ?> type() throws UnknownTypeException {
        return typeName().type();
    }

    @Override
    public boolean equals(Object o) {
        return this == o
                || (o instanceof TypeUrl other && typeName.equals(other.typeName));
    }

    @Override
    public int hashCode() {
        return typeName.hashCode();
    }

    /**
     * Enumeration of known type URL prefixes.
     *
     * @deprecated the prefix of a type URL does not identify a type.
     *         Messages are packed with the {@link AnyPacker#TYPE_URL_PREFIX} prefix.
     */
    @Deprecated
    public enum Prefix {

        /**
         * The prefix for standard Protobuf types.
         */
        @SuppressWarnings("DuplicateStringLiteralInspection") // the other is in Protobuf itself.
        GOOGLE_APIS("type.googleapis.com"),

        /**
         * The prefix for types provided by the Spine framework.
         */
        SPINE("type.spine.io");

        private final String value;

        Prefix(String value) {
            this.value = value;
        }

        /**
         * Obtains the value of the prefix.
         */
        public String value() {
            return value;
        }

        /**
         * Returns the value of the prefix.
         */
        @Override
        public String toString() {
            return value();
        }
    }
}
