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

package org.openziti.impl

import org.junit.Assert.assertEquals
import org.junit.Test
import org.openziti.net.DialData
import org.openziti.net.Protocol

// dialOptions.identity templates resolve the way the C tunneler does: every variable with a value
class DialIdentityTest {

    @Test
    fun resolvesAllVariables() {
        val data = DialData(dstProtocol = Protocol.TCP, dstHostname = "db.ziti", dstIp = "100.64.0.5", dstPort = "5432")
        assertEquals("tcp:db.ziti:100.64.0.5:5432",
            resolveDialIdentity($$"$dst_protocol:$dst_hostname:$dst_ip:$dst_port", data))
    }

    @Test
    fun leavesVariablesWithoutValue() {
        val data = DialData(dstProtocol = Protocol.UDP, dstIp = "10.0.0.1", dstPort = "53")
        assertEquals($$"$dst_hostname-10.0.0.1-udp",
            resolveDialIdentity($$"$dst_hostname-$dst_ip-$dst_protocol", data))
    }

    @Test
    fun replacesEveryOccurrence() {
        val data = DialData(dstPort = "80")
        assertEquals("80/80", resolveDialIdentity($$"$dst_port/$dst_port", data))
    }
}
