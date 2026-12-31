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

import java.io.IOException;
import java.net.ConnectException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.channels.AsynchronousServerSocketChannel;

import org.junit.jupiter.api.Test;
import org.openziti.ZitiContext;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.boot.tomcat.servlet.TomcatServletWebServerFactory;
import org.springframework.boot.web.server.WebServerException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** In place of a network there is an ordinary channel. */
class ZitiTomcatTest {

    @Test
    void theServerAnswersOnTheServiceAndOpensNoPort() throws Exception {
        int port = freePort();
        try (var channel = AsynchronousServerSocketChannel.open().bind(new InetSocketAddress("127.0.0.1", 0))) {
            var factory = new TomcatServletWebServerFactory(port);
            new ZitiTomcatCustomizer(backlog -> channel).customize(factory);
            var server = factory.getWebServer(context -> context.addServlet("hello", new jakarta.servlet.http.HttpServlet() {
                @Override
                protected void doGet(jakarta.servlet.http.HttpServletRequest request, jakarta.servlet.http.HttpServletResponse response) throws java.io.IOException {
                    response.getWriter().print("hello");
                }
            }).addMapping("/"));
            server.start();
            try {
                assertThatThrownBy(() -> new Socket("127.0.0.1", port).close()).isInstanceOf(ConnectException.class);
                for (int i = 0; i < 3; i++) {
                    try (var socket = new Socket("127.0.0.1", ((InetSocketAddress) channel.getLocalAddress()).getPort())) {
                        socket.getOutputStream().write("GET / HTTP/1.1\r\nHost: localhost\r\nConnection: close\r\n\r\n".getBytes());
                        assertThat(new String(socket.getInputStream().readAllBytes())).startsWith("HTTP/1.1 200").contains("hello");
                    }
                }
            } finally {
                server.stop();
            }
        }
    }

    @Test
    void ifTheServiceCannotBeHostedItFailsAndOpensNoPortInstead() throws Exception {
        int port = freePort();
        var factory = new TomcatServletWebServerFactory(port);
        new ZitiTomcatCustomizer(backlog -> {
            throw new IOException("no such service");
        }).customize(factory);
        var server = factory.getWebServer();
        assertThatThrownBy(server::start).isInstanceOf(WebServerException.class).rootCause().hasMessage("no such service");
        assertThatThrownBy(() -> new Socket("127.0.0.1", port).close()).isInstanceOf(ConnectException.class);
    }

    @Test
    void itIsOnlyActiveWithAService() {
        var runner = new WebApplicationContextRunner().withConfiguration(AutoConfigurations.of(ZitiAutoConfiguration.class));
        runner.run(context -> assertThat(context).doesNotHaveBean(ZitiTomcatCustomizer.class));
        runner.withPropertyValues("ziti.service-name=hello", "ziti.id=missing.json")
                .run(context -> {
                    assertThat(context).hasSingleBean(ZitiTomcatCustomizer.class);
                    assertThatThrownBy(() -> context.getBean(ZitiContext.class)).rootCause().hasMessageContaining("ziti.id").hasMessageContaining("missing.json");
                });
    }

    private static int freePort() throws Exception {
        try (var socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }
}
