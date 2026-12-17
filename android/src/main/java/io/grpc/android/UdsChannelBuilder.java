/*
 * Copyright 2021 The gRPC Authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package io.grpc.android;

import android.net.LocalSocketAddress.Namespace;
import io.grpc.ExperimentalApi;
import io.grpc.InsecureChannelCredentials;
import io.grpc.ManagedChannelBuilder;
import io.grpc.internal.GrpcUtil;
import io.grpc.okhttp.OkHttpChannelBuilder;

/**
 * Creates a UDS channel by passing in a specialized SocketFactory into an OkHttpChannelBuilder. The
 * UdsSockets produced by this factory communicate over Android's LocalSockets.
 *
 * <p>Example Usage <code>
 *   Channel channel = UdsChannelBuilder.forPath("/data/data/my.app/app.socket",
 *     Namespace.FILESYSTEM).build();
 *   stub = MyService.newStub(channel);
 * </code>
 *
 * <p>This class uses a safe-for-production hack to workaround NameResolver's inability to safely
 * return non-IP SocketAddress types. The hack simply ignores the name resolver results and connects
 * to the UDS name provided during construction instead. This class is expected to be replaced with
 * a `unix:` name resolver when possible.
 */
@ExperimentalApi("A stopgap. Not intended to be stabilized")
public final class UdsChannelBuilder {
  /**
   * Returns a channel to the UDS endpoint specified by the file-path.
   *
   * @param path unix file system path to use for Unix Domain Socket.
   * @param namespace the type of the namespace that the path belongs to.
   */
  public static ManagedChannelBuilder<?> forPath(String path, Namespace namespace) {
    // Target 'dns:///127.0.0.1' is unused, but necessary as an argument for OkHttpChannelBuilder.
    // An IP address is used instead of localhost to avoid a DNS lookup (see #11442). This should
    // work even if IPv4 is unavailable, as the DNS resolver doesn't need working IPv4 to parse an
    // IPv4 address. Unavailable IPv4 fails when we connect(), not at resolution time.
    // TLS is unsupported because Conscrypt assumes the platform Socket implementation to improve
    // performance by using the file descriptor directly.
    return OkHttpChannelBuilder.forTarget("dns:///127.0.0.1", InsecureChannelCredentials.create())
        .socketFactory(new UdsSocketFactory(path, namespace))
        .proxyDetector(GrpcUtil.NOOP_PROXY_DETECTOR);
  }

  private UdsChannelBuilder() {}
}
