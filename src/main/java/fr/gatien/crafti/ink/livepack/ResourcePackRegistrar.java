package fr.gatien.crafti.ink.livepack;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.ResourcePackRepository;
import net.minecraft.client.settings.GameSettings;
import fr.gatien.crafti.ink.core.ModLogger;

public final class ResourcePackRegistrar {

	private final File packFolder;

	public ResourcePackRegistrar(File packFolder) {
		this.packFolder = packFolder;
	}

	// returns true only when this call is the one that turned it on
	public boolean ensurePackEnabled() {
		Minecraft mc = Minecraft.getMinecraft();
		ResourcePackRepository repo = mc.getResourcePackRepository();
		String packName = packFolder.getName();

		repo.updateRepositoryEntriesAll();

		ResourcePackRepository.Entry ourEntry = null;
		for (ResourcePackRepository.Entry entry : repo.getRepositoryEntriesAll()) {
			if (packName.equals(entry.getResourcePackName())) {
				ourEntry = entry;
				break;
			}
		}
		if (ourEntry == null) {
			ModLogger.get().warn("Pack folder {} present on disk but no repository Entry found (listing returned {} entries)",
					packName, repo.getRepositoryEntriesAll().size());
			return false;
		}

		List<ResourcePackRepository.Entry> selected = new ArrayList<>(repo.getRepositoryEntries());
		boolean wasSelected = false;
		for (ResourcePackRepository.Entry existing : selected) {
			if (packName.equals(existing.getResourcePackName())) {
				wasSelected = true;
				break;
			}
		}

		if (wasSelected && selected.get(0).getResourcePackName().equals(packName) && selected.contains(ourEntry)) {
			return false;
		}

		selected.removeIf(e -> packName.equals(e.getResourcePackName()));
		selected.add(0, ourEntry);
		repo.setRepositories(selected);

		GameSettings settings = mc.gameSettings;
		settings.resourcePacks.clear();
		for (ResourcePackRepository.Entry entry : selected) {
			settings.resourcePacks.add(entry.getResourcePackName());
		}
		settings.saveOptions();
		return !wasSelected;
	}
}
