/*
 * Copyright (c) 2026 Mosca IT LLC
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

package org.openziti.springboot4;

import org.springframework.boot.tomcat.servlet.TomcatServletWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.core.Ordered;

/** Makes the embedded Tomcat host a Ziti service instead of listening on a port. */
public class ZitiTomcatCustomizer implements WebServerFactoryCustomizer<TomcatServletWebServerFactory>, Ordered {

    private final ZitiListener listener;

    public ZitiTomcatCustomizer(ZitiListener listener) {
        this.listener = listener;
    }

    @Override
    public void customize(TomcatServletWebServerFactory factory) {
        factory.setProtocol(ZitiProtocol.class.getName());
        factory.addConnectorCustomizers(connector -> ((ZitiProtocol) connector.getProtocolHandler()).setListener(listener));
    }

    @Override
    public int getOrder() {
        return LOWEST_PRECEDENCE;
    }
}
