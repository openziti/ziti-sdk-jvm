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
import java.nio.channels.AsynchronousServerSocketChannel;
import java.nio.channels.AsynchronousSocketChannel;
import java.nio.channels.NetworkChannel;
import java.util.concurrent.ExecutionException;

import org.apache.tomcat.util.ExceptionUtils;
import org.apache.tomcat.util.net.Acceptor;
import org.apache.tomcat.util.net.Nio2Channel;
import org.apache.tomcat.util.net.Nio2Endpoint;
import org.apache.tomcat.util.net.SocketBufferHandler;
import org.apache.tomcat.util.net.SocketEvent;
import org.openziti.ZitiAddress;

/** Accepts connections from a Ziti service. Never opens a port: {@link #bind()} replaces the method that would. */
public class ZitiEndpoint extends Nio2Endpoint {

    private ZitiListener listener;
    private volatile AsynchronousServerSocketChannel server;

    public ZitiEndpoint() {
        // the acceptor of Nio2Endpoint only works with the server socket that Nio2Endpoint opens itself
        acceptor = new Acceptor<>(this);
    }

    void setListener(ZitiListener listener) {
        this.listener = listener;
    }

    @Override
    public void bind() throws Exception {
        if (listener == null) {
            throw new IllegalStateException("No Ziti service is configured");
        }
        server = listener.listen(getAcceptCount());
        initialiseSsl();
    }

    @Override
    protected NetworkChannel getServerSocket() {
        return server;
    }

    @Override
    protected void doCloseServerSocket() throws IOException {
        if (server != null) {
            server.close();
        }
    }

    @Override
    protected AsynchronousSocketChannel serverSocketAccept() throws Exception {
        try {
            return server.accept().get();
        } catch (ExecutionException e) {
            throw e.getCause() instanceof Exception cause ? cause : e;
        }
    }

    // same as in Nio2Endpoint, but with a wrapper that knows the caller
    @Override
    protected boolean setSocketOptions(AsynchronousSocketChannel socket) {
        Nio2SocketWrapper wrapper = null;
        try {
            Nio2Channel channel = getNioChannels() == null ? null : getNioChannels().pop();
            if (channel == null) {
                channel = createChannel(new SocketBufferHandler(socketProperties.getAppReadBufSize(), socketProperties.getAppWriteBufSize(),
                        socketProperties.getDirectBuffer()));
            }
            ZitiSocketWrapper created = new ZitiSocketWrapper(channel, this);
            channel.reset(socket, created);
            connections.put(socket, created);
            wrapper = created;
            socketProperties.setProperties(socket);
            wrapper.setReadTimeout(getConnectionTimeout());
            wrapper.setWriteTimeout(getConnectionTimeout());
            wrapper.setKeepAliveLeft(getMaxKeepAliveRequests());
            return processSocket(wrapper, SocketEvent.OPEN_READ, false);
        } catch (Throwable t) {
            ExceptionUtils.handleThrowable(t);
            getLog().error(sm.getString("endpoint.socketOptionsError"), t);
            if (wrapper == null) {
                destroySocket(socket);
            }
        }
        return false;
    }

    /** The remote address of a request is the name of the calling identity. */
    static class ZitiSocketWrapper extends Nio2SocketWrapper {

        ZitiSocketWrapper(Nio2Channel channel, Nio2Endpoint endpoint) {
            super(channel, endpoint);
        }

        @Override
        protected void populateRemoteAddr() {
            AsynchronousSocketChannel channel = getSocket().getIOChannel();
            try {
                if (channel != null && channel.getRemoteAddress() instanceof ZitiAddress.Session session) {
                    remoteAddr = session.getCallerId();
                    return;
                }
            } catch (IOException e) {
                return; // closed in the meantime
            }
            super.populateRemoteAddr();
        }
    }
}
