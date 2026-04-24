package fr.gatien.crafti.ink.bridge.net;

import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.handler.codec.http.websocketx.PingWebSocketFrame;
import io.netty.handler.codec.http.websocketx.TextWebSocketFrame;
import io.netty.handler.codec.http.websocketx.WebSocketServerProtocolHandler;
import io.netty.handler.timeout.IdleState;
import io.netty.handler.timeout.IdleStateEvent;
import java.util.function.Supplier;
import fr.gatien.crafti.ink.bridge.protocol.MessageRouter;
import fr.gatien.crafti.ink.core.ModLogger;

public final class BridgeChannelHandler extends SimpleChannelInboundHandler<TextWebSocketFrame> {

	private final BridgeClientGroup clientGroup;
	private final MessageRouter router;
	private final Supplier<String> readyMessageProvider;

	public BridgeChannelHandler(BridgeClientGroup clientGroup, MessageRouter router, Supplier<String> readyMessageProvider) {
		this.clientGroup = clientGroup;
		this.router = router;
		this.readyMessageProvider = readyMessageProvider;
	}

	@Override
	public void channelActive(ChannelHandlerContext ctx) throws Exception {
		clientGroup.add(ctx.channel());
		super.channelActive(ctx);
	}

	@Override
	public void userEventTriggered(ChannelHandlerContext ctx, Object evt) throws Exception {
		if (evt == WebSocketServerProtocolHandler.ServerHandshakeStateEvent.HANDSHAKE_COMPLETE) {
			Supplier<String> provider = readyMessageProvider;
			if (provider != null) {
				String msg = provider.get();
				if (msg != null) clientGroup.sendTo(ctx.channel(), msg);
			}
			super.userEventTriggered(ctx, evt);
			return;
		}
		if (evt instanceof IdleStateEvent) {
			IdleState state = ((IdleStateEvent) evt).state();
			if (state == IdleState.WRITER_IDLE) {
				// keepalive ping, browser replies w/ a pong which bumps READER_IDLE for us
				ctx.writeAndFlush(new PingWebSocketFrame(Unpooled.EMPTY_BUFFER));
				return;
			}
			if (state == IdleState.READER_IDLE) {
				ModLogger.get().info("WebSocket reader idle from {} : closing", ctx.channel().remoteAddress());
				ctx.close();
				return;
			}
		}
		super.userEventTriggered(ctx, evt);
	}

	@Override
	protected void channelRead0(ChannelHandlerContext ctx, TextWebSocketFrame frame) {
		router.dispatch(frame.text());
	}

	@Override
	public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
		ModLogger.get().error("WebSocket error from {} : closing channel",
				ctx.channel().remoteAddress(), cause);
		ctx.close();
	}
}
