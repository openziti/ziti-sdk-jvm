/*
 * Copyright (c) 2018-2026 NetFoundry Inc.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.openziti.netty

import org.junit.Test
import java.nio.channels.AsynchronousServerSocketChannel
import java.nio.channels.AsynchronousSocketChannel
import kotlin.test.assertFalse

class ZitiChannelConfigTest {

    @Test
    fun autoReadStaysOffOnChannel() {
        AsynchronousSocketChannel.open().use { peer ->
            val ch = ZitiChannel(null, peer)
            ch.config().isAutoRead = false
            assertFalse(ch.config().isAutoRead)
        }
    }

    @Test
    fun autoReadStaysOffOnServerChannel() {
        AsynchronousServerSocketChannel.open().use { server ->
            val ch = ZitiServerChannel(server)
            ch.config().isAutoRead = false
            assertFalse(ch.config().isAutoRead)
        }
    }
}
