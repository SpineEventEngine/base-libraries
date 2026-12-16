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

package io.spine.code.proto;

import com.google.common.base.MoreObjects;
import com.google.common.base.Objects;
import com.google.common.collect.ImmutableCollection;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;
import com.google.errorprone.annotations.CanIgnoreReturnValue;
import com.google.errorprone.annotations.Immutable;
import com.google.protobuf.Descriptors.FileDescriptor;
import com.google.protobuf.TypeRegistry;
import io.spine.type.EnumType;
import io.spine.type.MessageType;
import io.spine.type.ServiceType;
import io.spine.type.Type;
import io.spine.type.TypeName;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.collect.Maps.newHashMap;
import static io.spine.util.Exceptions.newIllegalStateException;
import static java.lang.System.lineSeparator;
import static java.util.stream.Collectors.joining;

/**
 * A set of Protobuf types.
 *
 * <p>A type is identified by its fully qualified Protobuf name, as in Protobuf itself.
 * The set holds at most one type per name. Adding a type whose name is already taken by
 * a type of another kind (a message, an enum, or a service), or by a type declared in
 * another {@code .proto} file, is an error: the two types cannot be told apart, neither
 * by Protobuf runtimes nor by the type URL of an {@code Any}.
 *
 * <p>A type of the same kind with the same name coming from a {@code .proto} file with
 * the same path is considered the same type. It replaces the type already in the set.
 * This happens when a descriptor set bundles a copy of an imported file, possibly of
 * another version.
 */
@Immutable
public final class TypeSet {

    private final ImmutableMap<TypeName, MessageType> messageTypes;
    private final ImmutableMap<TypeName, EnumType> enumTypes;
    private final ImmutableMap<TypeName, ServiceType> serviceTypes;

    /** Creates a new empty set. */
    private TypeSet() {
        this(ImmutableMap.of(), ImmutableMap.of(), ImmutableMap.of());
    }

    private TypeSet(ImmutableMap<TypeName, MessageType> messageTypes,
                    ImmutableMap<TypeName, EnumType> enumTypes,
                    ImmutableMap<TypeName, ServiceType> serviceTypes) {
        this.messageTypes = messageTypes;
        this.enumTypes = enumTypes;
        this.serviceTypes = serviceTypes;
    }

    private TypeSet(Builder builder) {
        this(ImmutableMap.copyOf(builder.messageTypes),
             ImmutableMap.copyOf(builder.enumTypes),
             ImmutableMap.copyOf(builder.serviceTypes));
    }

    /**
     * Obtains message and enum types declared in the given file.
     */
    public static TypeSet from(FileDescriptor file) {
        var messages = MessageType.allFrom(file);
        var enums = EnumType.allFrom(file);
        var services = ServiceType.allFrom(file);
        return new TypeSet(messages.messageTypes, enums.enumTypes, services.serviceTypes);
    }

    /**
     * Obtains message and enum types declared in the files represented by the given set.
     */
    public static TypeSet from(FileSet fileSet) {
        var result = new TypeSet();
        for (var file : fileSet.files()) {
            result = result.union(from(file));
        }
        return result;
    }

    /**
     * Obtains message types declared in the given file set.
     */
    public static ImmutableCollection<MessageType> onlyMessages(FileSet fileSet) {
        checkNotNull(fileSet);
        var result = new TypeSet();
        for (var file : fileSet.files()) {
            var messageTypes = MessageType.allFrom(file);
            result = result.union(messageTypes);
        }
        return result.messageTypes.values();
    }

    /**
     * Obtains message types declared in the given file descriptor.
     */
    public static ImmutableCollection<MessageType> onlyMessages(FileDescriptor file) {
        var typeSet = MessageType.allFrom(file);
        return typeSet.messageTypes.values();
    }

    /**
     * Obtains the size of the set.
     */
    public int size() {
        var messagesCount = messageTypes.size();
        var enumsCount = enumTypes.size();
        var servicesCount = serviceTypes.size();
        var result = messagesCount + enumsCount + servicesCount;
        return result;
    }

    /**
     * Obtains a type by its name.
     *
     * @param name
     *         the name of the type to find
     * @return the type with the given name or {@code Optional.empty()} if there is no
     *         such type in this set
     * @see #contains(TypeName)
     */
    public Optional<Type<?, ?>> find(TypeName name) {
        checkNotNull(name);
        Type<?, ?> messageType = messageTypes.get(name);
        if (messageType != null) {
            return Optional.of(messageType);
        }
        Type<?, ?> enumType = enumTypes.get(name);
        if (enumType != null) {
            return Optional.of(enumType);
        }
        Type<?, ?> serviceType = serviceTypes.get(name);
        return Optional.ofNullable(serviceType);
    }

    /**
     * Checks if a type with the given name is present in this set.
     *
     * <p>It is guaranteed that if this method returns {@code true}, then {@link #find(TypeName)}
     * will successfully find the type by the same name, and otherwise, if
     * {@code contains(TypeName)} returns {@code false}, then {@code find(TypeName)} will return
     * an empty value.
     *
     * @param typeName
     *         the name to look by
     * @return {@code true} if the set contains a type with the given name, {@code false} otherwise
     * @see #find(TypeName)
     */
    public boolean contains(TypeName typeName) {
        var result = find(typeName).isPresent();
        return result;
    }

    /**
     * Verifies if the set is empty.
     */
    public boolean isEmpty() {
        var empty = size() == 0;
        return empty;
    }

    /**
     * Writes all the types in this set into a {@link TypeRegistry}.
     */
    public TypeRegistry toTypeRegistry() {
        var registry = TypeRegistry.newBuilder();
        messageTypes.values()
                    .stream()
                    .map(Type::descriptor)
                    .forEach(registry::add);
        return registry.build();
    }

    /**
     * Creates a new set that is a union of this and the passed one.
     *
     * <p>A type of the passed set replaces the type of this set with the same name
     * if both are of the same kind and are declared in {@code .proto} files with
     * the same path.
     *
     * @throws IllegalStateException
     *         if the sets hold different types with the same name, that is, types of
     *         different kinds or declared in files with different paths
     */
    public TypeSet union(TypeSet another) {
        if (another.isEmpty()) {
            return this;
        }
        if (this.isEmpty()) {
            return another;
        }
        var result = new Builder(this)
                .addAll(another)
                .build();
        return result;
    }

    /**
     * Obtains all the types contained in this set.
     */
    public ImmutableSet<Type<?, ?>> allTypes() {
        var types = ImmutableSet.<Type<?, ?>>builder()
                .addAll(messagesAndEnums())
                .addAll(serviceTypes.values())
                .build();
        return types;
    }

    /**
     * Obtains message and enum types contained in this set.
     */
    public Set<Type<?, ?>> messagesAndEnums() {
        var types = ImmutableSet.<Type<?, ?>>builder()
                .addAll(messageTypes.values())
                .addAll(enumTypes.values())
                .build();
        return types;
    }

    /**
     * Obtains message types from this set.
     */
    public ImmutableSet<MessageType> messageTypes() {
        return ImmutableSet.copyOf(messageTypes.values());
    }

    /**
     * Obtains enum types from this set.
     */
    public ImmutableSet<EnumType> enumTypes() {
        return ImmutableSet.copyOf(enumTypes.values());
    }

    /**
     * Obtains service types from this set.
     */
    public ImmutableSet<ServiceType> serviceTypes() {
        return ImmutableSet.copyOf(serviceTypes.values());
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof TypeSet typeSet)) {
            return false;
        }
        return Objects.equal(messageTypes, typeSet.messageTypes) &&
                Objects.equal(enumTypes, typeSet.enumTypes);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(messageTypes, enumTypes);
    }

    @Override
    public String toString() {
        return MoreObjects.toStringHelper(this)
                          .add("messageTypes", namesForDisplay(messageTypes))
                          .add("enumTypes", namesForDisplay(enumTypes))
                          .add("serviceTypes", namesForDisplay(serviceTypes))
                          .toString();
    }

    private static String namesForDisplay(Map<TypeName, ?> types) {
        return types.keySet().stream()
                .map(TypeName::value)
                .sorted()
                .collect(joining(lineSeparator()));
    }

    /**
     * Creates a new builder for the instances of this type.
     *
     * @return new builder
     */
    public static Builder newBuilder() {
        return new Builder();
    }

    /**
     * A builder for the {@code TypeSet} instances.
     */
    public static final class Builder {

        private final Map<TypeName, MessageType> messageTypes = newHashMap();
        private final Map<TypeName, EnumType> enumTypes = newHashMap();
        private final Map<TypeName, ServiceType> serviceTypes = newHashMap();

        /**
         * Prevents direct instantiation.
         */
        private Builder() {
        }

        /**
         * Creates a builder holding the types of the given set.
         */
        private Builder(TypeSet types) {
            messageTypes.putAll(types.messageTypes);
            enumTypes.putAll(types.enumTypes);
            serviceTypes.putAll(types.serviceTypes);
        }

        /**
         * Adds the given message type.
         *
         * @throws IllegalStateException
         *         if the builder already has a different type with the same name
         * @see TypeSet the rules for types with the same name
         */
        @CanIgnoreReturnValue
        public Builder add(MessageType type) {
            checkNotNull(type);
            var name = checkNoClash(type);
            messageTypes.put(name, type);
            return this;
        }

        /**
         * Adds the given enum type.
         *
         * @throws IllegalStateException
         *         if the builder already has a different type with the same name
         * @see TypeSet the rules for types with the same name
         */
        @CanIgnoreReturnValue
        public Builder add(EnumType type) {
            checkNotNull(type);
            var name = checkNoClash(type);
            enumTypes.put(name, type);
            return this;
        }

        /**
         * Adds the given service type.
         *
         * @throws IllegalStateException
         *         if the builder already has a different type with the same name
         * @see TypeSet the rules for types with the same name
         */
        @CanIgnoreReturnValue
        public Builder add(ServiceType type) {
            checkNotNull(type);
            var name = checkNoClash(type);
            serviceTypes.put(name, type);
            return this;
        }

        /**
         * Adds the given message types.
         *
         * @throws IllegalStateException
         *         if any of the types clashes with a type with the same name
         *         added before, or with another type of the given ones
         * @see TypeSet the rules for types with the same name
         */
        @CanIgnoreReturnValue
        public Builder addAll(Iterable<MessageType> types) {
            checkNotNull(types);
            types.forEach(this::add);
            return this;
        }

        @CanIgnoreReturnValue
        private Builder addAll(TypeSet types) {
            types.messageTypes.values().forEach(this::add);
            types.enumTypes.values().forEach(this::add);
            types.serviceTypes.values().forEach(this::add);
            return this;
        }

        /**
         * Ensures that the given type may be added under its name.
         *
         * <p>The type may be added if the builder has no type with the same name, or if
         * the type with the same name is of the same kind and is declared in a file with
         * the same path.
         *
         * @return the name of the type
         * @throws IllegalStateException
         *         if the builder already has a different type with the same name
         */
        private TypeName checkNoClash(Type<?, ?> type) {
            var name = type.name();
            var known = find(name);
            if (known == null) {
                return name;
            }
            var sameKind = known.descriptor().getClass().equals(type.descriptor().getClass());
            var knownFile = known.declaringFileName();
            var newFile = type.declaringFileName();
            if (sameKind && knownFile.equals(newFile)) {
                return name;
            }
            throw newIllegalStateException(
                    "Two different Protobuf types have the same name `%s`." +
                            " One is declared in `%s` (Java class `%s`)," +
                            " the other in `%s` (Java class `%s`)." +
                            " Protobuf identifies a type by its fully qualified name," +
                            " so the types cannot be told apart." +
                            " Change the package or the name of one of them.",
                    name,
                    knownFile, known.javaClassName().canonicalName(),
                    newFile, type.javaClassName().canonicalName()
            );
        }

        private @Nullable Type<?, ?> find(TypeName name) {
            Type<?, ?> result = messageTypes.get(name);
            if (result == null) {
                result = enumTypes.get(name);
            }
            if (result == null) {
                result = serviceTypes.get(name);
            }
            return result;
        }

        /**
         * Creates a new instance of {@link TypeSet}.
         */
        public TypeSet build() {
            return new TypeSet(this);
        }
    }
}
