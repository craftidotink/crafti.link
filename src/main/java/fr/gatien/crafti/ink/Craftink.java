package fr.gatien.crafti.ink;

import java.io.File;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import fr.gatien.crafti.ink.bridge.BridgeService;
import fr.gatien.crafti.ink.bridge.handler.AckHandler;
import fr.gatien.crafti.ink.bridge.handler.InitPackHandler;
import fr.gatien.crafti.ink.bridge.handler.PushCitRuleHandler;
import fr.gatien.crafti.ink.bridge.handler.PushFilesHandler;
import fr.gatien.crafti.ink.bridge.handler.PushModelTransformHandler;
import fr.gatien.crafti.ink.bridge.handler.PushTexturePixelsHandler;
import fr.gatien.crafti.ink.bridge.handler.PushTextureRawPixelsHandler;
import fr.gatien.crafti.ink.bridge.handler.ReloadHandler;
import fr.gatien.crafti.ink.bridge.handler.RemoveFilesHandler;
import fr.gatien.crafti.ink.bridge.handler.RestoreVanillaTextureHandler;
import fr.gatien.crafti.ink.bridge.handler.WipePackHandler;
import fr.gatien.crafti.ink.bridge.protocol.MessageType;
import fr.gatien.crafti.ink.bridge.protocol.Messages;
import fr.gatien.crafti.ink.core.ModConstants;
import fr.gatien.crafti.ink.core.ModLogger;
import fr.gatien.crafti.ink.feature.focuspause.FocusPauseFeature;
import fr.gatien.crafti.ink.feature.itemshare.ItemShareFeature;
import fr.gatien.crafti.ink.feature.itemshare.IItemShareResponseHandler;
import fr.gatien.crafti.ink.feature.itemshare.IItemShareSender;
import fr.gatien.crafti.ink.livepack.LivePackService;
import fr.gatien.crafti.ink.optifine.OptiFineDetector;
import fr.gatien.crafti.ink.optifine.cit.CitInjector;
import fr.gatien.crafti.ink.render.model.ModelTransformService;
import fr.gatien.crafti.ink.render.texture.TextureSwapService;
import fr.gatien.crafti.ink.ui.toast.ToastService;
import fr.gatien.crafti.ink.update.ModJarResolver;
import fr.gatien.crafti.ink.update.UpdateService;

@Mod(modid = ModConstants.MOD_ID, version = ModConstants.VERSION, clientSideOnly = true)
public class Craftink {

	private BridgeService bridge;
	private LivePackService packService;

	@Mod.EventHandler
	public void preInit(FMLPreInitializationEvent event) {
		ModLogger.get().info("{} v{} loading", ModConstants.MOD_NAME, ModConstants.VERSION);

		File sourceFile = event.getSourceFile();
		if (sourceFile.isFile()) {
			File resolved = ModJarResolver.resolveReal(sourceFile);
			UpdateService.check(resolved, ModConstants.VERSION);
		} else {
			ModLogger.get().info("Development environment detected, skipping update check");
		}
	}

	@Mod.EventHandler
	public void init(FMLInitializationEvent event) {
		packService = new LivePackService(ModConstants.LIVE_PACK_FOLDER);
		CitInjector citInjector = new CitInjector();
		TextureSwapService textureSwap = new TextureSwapService(citInjector);
		ModelTransformService modelTransform = new ModelTransformService();
		modelTransform.setCitInjector(citInjector);
		packService.setAfterRefreshHook(citInjector::forceRebuildSlotIndex);

		MinecraftForge.EVENT_BUS.register(new FocusPauseFeature());
		MinecraftForge.EVENT_BUS.register(ToastService.eventSubscriber());
		MinecraftForge.EVENT_BUS.register(citInjector);
		MinecraftForge.EVENT_BUS.register(textureSwap);
		MinecraftForge.EVENT_BUS.register(modelTransform);

		bridge = new BridgeService(ModConstants.DEFAULT_WEBSOCKET_PORT);
		bridge.register(MessageType.INIT_PACK, new InitPackHandler(packService));
		bridge.register(MessageType.PUSH_FILES, new PushFilesHandler(packService));
		bridge.register(MessageType.REMOVE_FILES, new RemoveFilesHandler(packService));
		bridge.register(MessageType.WIPE_PACK, new WipePackHandler(packService));
		bridge.register(MessageType.RELOAD, new ReloadHandler(packService));
		bridge.register(MessageType.PUSH_TEXTURE_PIXELS, new PushTexturePixelsHandler(textureSwap));
		bridge.register(MessageType.PUSH_TEXTURE_RAW_PIXELS, new PushTextureRawPixelsHandler(textureSwap));
		bridge.register(MessageType.RESTORE_VANILLA_TEXTURE, new RestoreVanillaTextureHandler(textureSwap));
		bridge.register(MessageType.PUSH_MODEL_TRANSFORM, new PushModelTransformHandler(modelTransform));
		bridge.register(MessageType.PUSH_CIT_RULE, new PushCitRuleHandler(citInjector));
		bridge.register(MessageType.ACK, new AckHandler(bridge));
		bridge.setReadyMessageProvider(() -> Messages.buildReady(
				OptiFineDetector.isPresent(),
				Loader.MC_VERSION,
				ModConstants.VERSION
		).toString());
		bridge.start();

		IItemShareSender itemShareSender = new IItemShareSender() {
			@Override
			public boolean isConnected() {
				return bridge.hasClients();
			}

			@Override
			public void sendAndAwait(String jsonPayload, long timeoutMs,
					IItemShareResponseHandler onResponse, Runnable onTimeout) {
				bridge.sendAndAwait(jsonPayload, timeoutMs,
						response -> onResponse.onResponse(response.isOk(), response.getMessage()),
						onTimeout);
			}
		};
		MinecraftForge.EVENT_BUS.register(new ItemShareFeature(itemShareSender));

		Runtime.getRuntime().addShutdownHook(new Thread(() -> {
			if (bridge != null) {
				bridge.stop();
			}
			if (packService != null) {
				packService.shutdown();
				packService.cleanupFromDisk();
			}
		}, "crafti.ink.ws.shutdown"));
	}
}
