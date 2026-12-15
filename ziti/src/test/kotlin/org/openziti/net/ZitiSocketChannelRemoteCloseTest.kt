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

package org.openziti.net

import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.openziti.Identity
import org.openziti.impl.ZitiContextImpl
import org.openziti.net.ZitiProtocol.ContentType
import java.nio.ByteBuffer
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLContext
import kotlin.test.assertEquals

class ZitiSocketChannelRemoteCloseTest {

    @Test
    fun dataQueuedBeforeRemoteCloseIsReadThenEOF() {
        val ctx = ZitiContextImpl(object : Identity {
            override fun controllers() = emptyList<String>()
            override fun sslContext(): SSLContext = SSLContext.getDefault()
        }, false)
        val conn = ZitiSocketChannel(ctx)
        conn.state.set(ZitiSocketChannel.State.connected)
        conn.setupCrypto(null)

        runBlocking {
            conn.receive(Result.success(Message(ContentType.Data, "login failed".toByteArray())))
            conn.receive(Result.success(Message(ContentType.StateClosed)))
        }

        val buf = ByteBuffer.allocate(64)
        assertEquals(12, conn.read(buf).get(5, TimeUnit.SECONDS))
        assertEquals(-1, conn.read(buf).get(5, TimeUnit.SECONDS))
        ctx.destroy()
    }
}
