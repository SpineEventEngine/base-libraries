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

import com.google.common.base.Splitter;
import com.google.errorprone.annotations.Immutable;
import com.google.protobuf.AnyOrBuilder;
import com.google.protobuf.Descriptors.Descriptor;
import com.google.protobuf.Descriptors.EnumDescriptor;
import com.google.protobuf.Descriptors.GenericDescriptor;
import com.google.protobuf.Descriptors.ServiceDescriptor;
import com.google.protobuf.Message;
import io.spine.protobuf.Messages;
import io.spine.value.StringTypeValue;

import java.io.Serial;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkState;

/**
 * A fully qualified Protobuf type name.
 *
 * <p>The name identifies a Protobuf type, as in Protobuf itself.
 * A {@linkplain #fromUrl(String) type URL} adds nothing to it: the prefix of the URL is
 * arbitrary, and Protobuf runtimes take the type name from the part after the last slash.
 */
@Immutable
public final class TypeName extends StringTypeValue {

    @Serial
    private static final long serialVersionUID = 0L;

    /**
     * The separator character for package names in a fully qualified proto type name.
     */
    public static final char PACKAGE_SEPARATOR = '.';

    /**
     * The splitter to separate package and type names in fully-qualified type names.
     */
    private static final Splitter packageSplitter = Splitter.on(PACKAGE_SEPARATOR);

    /**
     * The character to separate a nested type from the outer type name.
     */
    public static final char NESTED_TYPE_SEPARATOR = '.';

    /**
     * The character separating the prefix of a type URL from the type name.
     */
    private static final char TYPE_URL_SEPARATOR = '/';

    private TypeName(String value) {
        super(value);
    }

    private static TypeName create(String value) {
        return new TypeName(value);
    }

    /**
     * Creates a new instance with the given type name.
     */
    public static TypeName of(String typeName) {
        checkNotNull(typeName);
        checkArgument(!typeName.isEmpty());
        return create(typeName);
    }

    /**
     * Obtains a type name from the given type URL.
     *
     * @deprecated please use {@link #fromUrl(String)} for type URL strings,
     *         or {@link #ofEnclosed(AnyOrBuilder)} for a packed {@code Any}.
     */
    @Deprecated
    public static TypeName from(TypeUrl typeUrl) {
        checkNotNull(typeUrl);
        return typeUrl.typeName();
    }

    /**
     * Obtains the type name from the given type URL.
     *
     * <p>The type name is the part of the URL after the last slash.
     * The prefix before the slash is ignored, whatever it is.
     *
     * @param typeUrl
     *         the type URL, for example, {@code "type.googleapis.com/google.protobuf.Empty"}
     * @throws IllegalArgumentException
     *         if the URL contains no slash, or if the part after the last slash
     *         is empty or blank
     * @see com.google.protobuf.Any#getTypeUrl()
     */
    public static TypeName fromUrl(String typeUrl) {
        checkNotNull(typeUrl);
        var separatorIndex = typeUrl.lastIndexOf(TYPE_URL_SEPARATOR);
        var name = separatorIndex < 0 ? "" : typeUrl.substring(separatorIndex + 1);
        checkArgument(!name.isBlank(),
                      "Invalid Protobuf type URL encountered: `%s`.", typeUrl);
        return create(name);
    }

    /**
     * Obtains the name of the type of the message packed into the given {@code Any}.
     *
     * @throws IllegalArgumentException
     *         if the type URL of the given {@code Any} is invalid
     * @see #fromUrl(String)
     */
    public static TypeName ofEnclosed(AnyOrBuilder any) {
        checkNotNull(any);
        return fromUrl(any.getTypeUrl());
    }

    /**
     * Obtains type name for the passed message.
     */
    public static TypeName of(Message message) {
        checkNotNull(message);
        return from(message.getDescriptorForType());
    }

    /**
     * Obtains type name for the passed message class.
     */
    public static TypeName of(Class<? extends Message> cls) {
        checkNotNull(cls);
        var descriptor = Messages.getDefaultInstance(cls).getDescriptorForType();
        return from(descriptor);
    }

    /**
     * Obtains type name for the message type by its descriptor.
     */
    public static TypeName from(Descriptor descriptor) {
        checkNotNull(descriptor);
        return of(descriptor.getFullName());
    }

    /**
     * Obtains the type name of a message, an enum, or a service by its descriptor.
     *
     * @throws IllegalArgumentException
     *         if the descriptor is not of a message, an enum, or a service,
     *         for example, of a file or a field
     */
    public static TypeName from(GenericDescriptor descriptor) {
        checkNotNull(descriptor);
        checkArgument(descriptor instanceof Descriptor
                              || descriptor instanceof EnumDescriptor
                              || descriptor instanceof ServiceDescriptor,
                      "Only messages, enums, or services have type names. Encountered: `%s`.",
                      descriptor.getClass().getName());
        return of(descriptor.getFullName());
    }

    /**
     * Returns the unqualified name of the Protobuf type, for example: {@code StringValue}.
     */
    public String simpleName() {
        var typeName = value();
        var tokens = packageSplitter.splitToList(typeName);
        var result = tokens.get(tokens.size() - 1);
        return result;
    }

    /**
     * Creates URL instance corresponding to this type name.
     *
     * @deprecated a type URL adds nothing to the type name;
     *         please use this {@code TypeName} to identify the type.
     */
    @Deprecated
    public TypeUrl toUrl() {
        return type().url();
    }

    /**
     * Returns a message {@link Class} corresponding to the Protobuf type represented
     * by this type name.
     *
     * @return the message class
     * @throws UnknownTypeException wrapping {@link ClassNotFoundException} if
     *         there is no corresponding Java class
     */
    public Class<?> toJavaClass() throws UnknownTypeException {
        return type().javaClass();
    }

    /**
     * Returns a message {@link Class} corresponding to the Protobuf message type represented
     * by this type name.
     *
     * <p>This is a convenience method. Use it only when you are sure that the name
     * represents a {@code Message} and is not an enum.
     *
     * @param <T> the type of the message
     * @throws UnknownTypeException if the type is not found among known types
     */
    public <T extends Message> Class<T> toMessageClass() throws UnknownTypeException {
        var cls = toJavaClass();
        checkState(Message.class.isAssignableFrom(cls));
        @SuppressWarnings("unchecked")
        var result = (Class<T>) cls;
        return result;
    }

    /**
     * Returns an enum class corresponding to this type name.
     *
     * <p>This is a convenience method. Use it only when you are sure that the name
     * represents an enum not a {@code Message}.
     *
     * @param <T> the type of the enum
     * @throws UnknownTypeException if the type is not found among known types
     */
    public <T extends Enum<?>> Class<T> toEnumClass() throws UnknownTypeException {
        var cls = toJavaClass();
        checkState(Enum.class.isAssignableFrom(cls));
        @SuppressWarnings("unchecked")
        var result = (Class<T>) cls;
        return result;
    }

    /**
     * Obtains the descriptor for the type.
     */
    public GenericDescriptor genericDescriptor() {
        return type().descriptor();
    }

    /**
     * Obtains the message descriptor for the type or throws an exception if this type is name
     * and it represents an enum.
     */
    public Descriptor messageDescriptor() {
        var result = (Descriptor) genericDescriptor();
        return result;
    }

    /**
     * Verifies if the type belongs to the passed package.
     */
    boolean belongsTo(String packageName) {
        var typeName = value();
        var inPackage = typeName.length() > packageName.length()
                && typeName.startsWith(packageName)
                && typeName.charAt(packageName.length()) == PACKAGE_SEPARATOR;
        return inPackage;
    }

    Type<?, ?> type() {
        var result = KnownTypes.instance()
                               .find(this)
                               .orElseThrow(() -> new UnknownTypeException(value()));
        return result;
    }
}
