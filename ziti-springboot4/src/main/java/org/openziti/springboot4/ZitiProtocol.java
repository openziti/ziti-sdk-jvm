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

import org.apache.coyote.http11.AbstractHttp11Protocol;
import org.apache.juli.logging.Log;
import org.apache.juli.logging.LogFactory;
import org.apache.tomcat.util.net.Nio2Channel;

/** HTTP/1.1 over a Ziti service, for Tomcat 11. */
public class ZitiProtocol extends AbstractHttp11Protocol<Nio2Channel> {

    private static final Log log = LogFactory.getLog(ZitiProtocol.class);

    public ZitiProtocol() {
        super(new ZitiEndpoint());
    }

    void setListener(ZitiListener listener) {
        ((ZitiEndpoint) getEndpoint()).setListener(listener);
    }

    @Override
    protected Log getLog() {
        return log;
    }

    @Override
    protected String getNamePrefix() {
        return isSSLEnabled() ? "https-ziti" : "http-ziti";
    }
}
