package fr.gatien.crafti.ink.livepack;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.Minecraft;
import fr.gatien.crafti.ink.common.MainThread;
import fr.gatien.crafti.ink.core.ModLogger;
import fr.gatien.crafti.ink.render.overlay.ReloadScreenOverlay;

public final class RefreshScheduler {

	private static final long refreshDebounceMs = 500L;

	private final ResourcePackRegistrar registrar;
	private final PackFolderRepository repository;
	private final ScheduledExecutorService scheduler;
	private final Object refreshLock = new Object();
	private final List<Runnable> refreshCompleteListeners = new ArrayList<>();
	private volatile ScheduledFuture<?> pendingRefresh;
	private volatile Runnable afterRefreshHook;
	// makes sure we refresh at least once per startup even if the editor sends requireReload=false
	private volatile boolean refreshedSinceStartup = false;
	// label shown by the overlay on the next refresh; read+cleared under refreshLock
	private volatile String pendingReloadLabel = null;

	public RefreshScheduler(ResourcePackRegistrar registrar, PackFolderRepository repository) {
		this.registrar = registrar;
		this.repository = repository;
		this.scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
			Thread t = new Thread(r, "crafti.ink.live.refresh");
			t.setDaemon(true);
			return t;
		});
	}

	public void schedule(Runnable onComplete) {
		synchronized (refreshLock) {
			if (onComplete != null) refreshCompleteListeners.add(onComplete);
			if (pendingRefresh != null) pendingRefresh.cancel(false);
			pendingRefresh = scheduler.schedule(this::runRefresh, refreshDebounceMs, TimeUnit.MILLISECONDS);
		}
	}

	public void setPendingReloadLabel(String label) {
		this.pendingReloadLabel = label;
	}

	public void setAfterRefreshHook(Runnable hook) {
		this.afterRefreshHook = hook;
	}

	public void shutdown() {
		scheduler.shutdownNow();
	}

	public boolean hasRefreshedSinceStartup() {
		return refreshedSinceStartup;
	}

	private void runRefresh() {
		final List<Runnable> toFire;
		final String label;
		synchronized (refreshLock) {
			toFire = new ArrayList<>(refreshCompleteListeners);
			refreshCompleteListeners.clear();
			label = pendingReloadLabel;
			pendingReloadLabel = null;
		}
		MainThread.run(() -> {
			try {
				boolean newlyEnabled = registrar.ensurePackEnabled();
				List<String> activePacks = new ArrayList<>(Minecraft.getMinecraft().gameSettings.resourcePacks);
				long propertiesCount = repository.countFiles(".properties");
				long pngCount = repository.countFiles(".png");
				ModLogger.get().info("Live pack pre-refresh: folder={} (.properties={}, .png={}); active packs={}",
						repository.getPackFolder(), propertiesCount, pngCount, activePacks);
				// paint now, refreshResources() will freeze the thread for a while
				if (label != null) ReloadScreenOverlay.paintBlocking(label);
				Minecraft.getMinecraft().refreshResources();
				refreshedSinceStartup = true;
				ModLogger.get().info("Live pack refreshResources (newlyEnabled={})", newlyEnabled);
				Runnable hook = afterRefreshHook;
				if (hook != null) {
					try {
						hook.run();
					} catch (Throwable t) {
						ModLogger.get().error("afterRefresh hook failed", t);
					}
				}
			} finally {
				for (Runnable r : toFire) {
					try {
						r.run();
					} catch (Throwable t) {
						ModLogger.get().error("Refresh listener failed", t);
					}
				}
			}
		});
	}
}
