package fr.gatien.crafti.ink.bridge.net;

import io.netty.channel.Channel;
import io.netty.channel.group.ChannelGroup;
import io.netty.channel.group.DefaultChannelGroup;
import io.netty.handler.codec.http.websocketx.TextWebSocketFrame;
import io.netty.util.concurrent.GlobalEventExecutor;
import fr.gatien.crafti.ink.core.ModLogger;

public final class BridgeClientGroup {

	private final ChannelGroup clients = new DefaultChannelGroup(GlobalEventExecutor.INSTANCE);

	public void add(Channel channel) {
		clients.add(channel);
		ModLogger.get().info("Client connected: {}", channel.remoteAddress());
	}

	public boolean isEmpty() {
		return clients.isEmpty();
	}

	public void broadcast(String json) {
		if (json == null || clients.isEmpty()) return;
		clients.writeAndFlush(new TextWebSocketFrame(json));
	}

	public void sendTo(Channel channel, String json) {
		if (json == null || channel == null) return;
		channel.writeAndFlush(new TextWebSocketFrame(json));
	}
}
