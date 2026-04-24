package fr.gatien.crafti.ink.bridge.net;

import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.Channel;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import io.netty.handler.codec.http.HttpObjectAggregator;
import io.netty.handler.codec.http.HttpServerCodec;
import io.netty.handler.codec.http.websocketx.WebSocketFrameAggregator;
import io.netty.handler.codec.http.websocketx.WebSocketServerProtocolHandler;
import io.netty.handler.timeout.IdleStateHandler;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import fr.gatien.crafti.ink.bridge.protocol.MessageRouter;
import fr.gatien.crafti.ink.core.ModLogger;

public final class BridgeServer {

	private final int port;
	private final BridgeClientGroup clientGroup;
	private final MessageRouter router;
	private final Supplier<String> readyMessageProvider;

	private EventLoopGroup bossGroup;
	private EventLoopGroup workerGroup;
	private Channel serverChannel;

	public BridgeServer(int port,
			BridgeClientGroup clientGroup,
			MessageRouter router,
			Supplier<String> readyMessageProvider) {
		this.port = port;
		this.clientGroup = clientGroup;
		this.router = router;
		this.readyMessageProvider = readyMessageProvider;
	}

	public void start() {
		bossGroup = new NioEventLoopGroup(1);
		workerGroup = new NioEventLoopGroup(1);

		ServerBootstrap bootstrap = new ServerBootstrap()
				.group(bossGroup, workerGroup)
				.channel(NioServerSocketChannel.class)
				.childHandler(new ChannelInitializer<SocketChannel>() {
					@Override
					protected void initChannel(SocketChannel ch) {
						ch.pipeline().addLast(
								new HttpServerCodec(),
								new HttpObjectAggregator(BridgeConfig.HANDSHAKE_AGGREGATOR_BYTES),
								// idle handler HAS to sit before the ws protocol handler, otherwise
								// pong frames get eaten upstream and readeridle keeps tripping every ~3min
								new IdleStateHandler(BridgeConfig.READER_IDLE_SECONDS, BridgeConfig.WRITER_IDLE_SECONDS, 0),
								new WebSocketServerProtocolHandler(BridgeConfig.WEBSOCKET_PATH, null, false, BridgeConfig.MAX_FRAME_BYTES),
								// browsers split big text frames (>128kb ish) into Continuation frames
								// without this, downstream sees only the first chunk
								new WebSocketFrameAggregator(BridgeConfig.MAX_FRAME_BYTES),
								new BridgeChannelHandler(clientGroup, router, readyMessageProvider));
					}
				});

		try {
			serverChannel = bootstrap.bind(BridgeConfig.BIND_HOST, port).sync().channel();
			ModLogger.get().info("WebSocket server listening on {}:{}", BridgeConfig.BIND_HOST, port);
		} catch (InterruptedException e) {
			ModLogger.get().error("Failed to start WebSocket server on port {}", port, e);
			Thread.currentThread().interrupt();
		}
	}

	public void stop() {
		if (serverChannel != null) serverChannel.close();
		if (bossGroup != null) bossGroup.shutdownGracefully(0, 1, TimeUnit.SECONDS);
		if (workerGroup != null) workerGroup.shutdownGracefully(0, 1, TimeUnit.SECONDS);
		ModLogger.get().info("WebSocket server stopped");
	}
}
