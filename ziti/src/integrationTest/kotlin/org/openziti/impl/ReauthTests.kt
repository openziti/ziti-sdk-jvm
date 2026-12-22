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

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.Test
import org.openziti.Ziti
import org.openziti.ZitiContext.Status
import org.openziti.integ.BaseTest
import org.openziti.integ.ManagementHelper
import kotlin.time.Duration.Companion.seconds

class ReauthTests: BaseTest() {

    // https://github.com/openziti/ziti-sdk-jvm/issues/841
    @Test
    fun `context signs in again after its identity is disabled and enabled`() = runBlocking<Unit> {
        val name = "id-reauth-${System.nanoTime()}"
        val ztx = Ziti.newContext(createIdentity(name)) as ZitiContextImpl
        // the service poll is what notices the revoked session
        ztx.refreshDelay = 1000
        try {
            withTimeout(15.seconds) { ztx.statusUpdates().first { it == Status.Active } }

            ManagementHelper.disableIdentity(name)
            withTimeout(15.seconds) { ztx.statusUpdates().first { it is Status.NotAuthorized } }

            ManagementHelper.enableIdentity(name)
            withTimeout(60.seconds) { ztx.statusUpdates().first { it == Status.Active } }
        } finally {
            ztx.destroy()
        }
    }
}
