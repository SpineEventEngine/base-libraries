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

import com.google.errorprone.annotations.Immutable
import com.google.protobuf.Message
import io.spine.type.KnownMessage

/**
 * A common interface for the request messages of Application Queries.
 *
 * An Application Query is a request and a response, both declared by an application
 * as Protobuf messages. The application code connects the two: it computes the response
 * to a request from the data it needs, for example, from the states of several entities
 * of different types.
 *
 * An [entity query][io.spine.query.EntityQuery] asks which states of entities of one type
 * match the given criteria. An Application Query asks something else: its response
 * has the shape the application declares, and the application decides how to fill it.
 *
 * ## Declaring an Application Query
 *
 * Application Queries are declared in a file whose name ends with `queries.proto`,
 * as defined by [MessageFile.QUERIES]. In such a file, an Application Query is
 * a top-level message with two nested messages: `Query` holds the request,
 * and `Response` holds the response. The top-level message gives the query its name:
 *
 * ```protobuf
 * // board_queries.proto
 * message ReadBoardStats {
 *     message Query { BoardId board = 1 [(required) = true]; }
 *     message Response { BoardStatistics board = 1; BoardStatistics announcements = 2; }
 * }
 * ```
 *
 * The class generated for the `Query` message implements this interface,
 * with the class generated for the `Response` message as the type argument.
 * For the declaration above, `ReadBoardStats.Query` implements
 * `AppQueryMessage<ReadBoardStats.Response>`. This way, the type of the response
 * is known at compile time from the type of the query.
 *
 * @param R The type of the response to the query.
 *   The parameter is invariant on purpose. With `out R`, every query would also be
 *   an `AppQueryMessage<Message>`, and code that binds the type of a response to
 *   the type of a query as `Q : AppQueryMessage<R>` could not rely on `R` being
 *   the declared response.
 */
@Immutable
@Suppress("unused" /* The type parameter <R> is meant to be used by the generated code. */)
public interface AppQueryMessage<R : Message> : KnownMessage
