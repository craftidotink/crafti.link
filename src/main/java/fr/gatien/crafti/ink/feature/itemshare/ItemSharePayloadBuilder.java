package fr.gatien.crafti.ink.feature.itemshare;

import com.google.gson.JsonObject;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import fr.gatien.crafti.ink.core.ModLogger;

public final class ItemSharePayloadBuilder {

	private ItemSharePayloadBuilder() {}

	public static String build(ItemStack stack, long id) {
		if (stack == null) return null;

		try {
			String nbtData = ItemNbtEncoder.encode(stack);

			JsonObject message = new JsonObject();
			// TODO keep in sync w/ MessageType.ITEM_SHARE if we ever move it there
			message.addProperty("type", "item_share");
			message.addProperty("id", id);

			ResourceLocation itemId = (ResourceLocation) Item.itemRegistry.getNameForObject(stack.getItem());
			message.addProperty("item", itemId.toString().split(":")[1]);
			message.addProperty("data", nbtData);

			String base64Texture = ItemIconEncoder.encode(stack);
			if (base64Texture != null) {
				message.addProperty("texture", base64Texture);
			}

			return message.toString();
		} catch (Exception e) {
			ModLogger.get().error("NBT serialization failed", e);
			return null;
		}
	}
}
