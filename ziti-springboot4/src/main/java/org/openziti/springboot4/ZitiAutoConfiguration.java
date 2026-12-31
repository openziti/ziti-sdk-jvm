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

import java.io.File;
import java.io.IOException;
import java.nio.channels.AsynchronousServerSocketChannel;

import org.openziti.Ziti;
import org.openziti.ZitiAddress;
import org.openziti.ZitiContext;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Lazy;

/** Hosts the application on a Ziti service as soon as {@code ziti.service-name} is set. */
@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnProperty("ziti.service-name")
@EnableConfigurationProperties(ZitiProperties.class)
public class ZitiAutoConfiguration {

    private static final long SERVICE_TIMEOUT = 30_000L;

    // lazy: tests with a mock web environment have no server and need no network
    @Bean(destroyMethod = "destroy")
    @Lazy
    @ConditionalOnMissingBean
    ZitiContext zitiContext(ZitiProperties properties) {
        if (properties.id() == null || !new File(properties.id()).isFile()) {
            throw new IllegalStateException("ziti.id has to be the path of a Ziti identity file, but is " + properties.id());
        }
        return Ziti.newContext(new File(properties.id()), new char[0]);
    }

    @Bean
    @ConditionalOnMissingBean
    ZitiTomcatCustomizer zitiTomcatCustomizer(ZitiProperties properties, ObjectProvider<ZitiContext> context) {
        return new ZitiTomcatCustomizer(backlog -> listen(context.getObject(), properties.serviceName(), backlog));
    }

    private static AsynchronousServerSocketChannel listen(ZitiContext context, String service, int backlog) throws IOException {
        try {
            context.getService(service, SERVICE_TIMEOUT);
        } catch (Exception e) {
            throw new IOException("Ziti service '" + service + "' is not available to this identity, or the network cannot be reached", e);
        }
        AsynchronousServerSocketChannel server = context.openServer();
        server.bind(new ZitiAddress.Bind(service), backlog);
        return server;
    }
}
