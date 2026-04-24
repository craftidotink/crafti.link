package fr.gatien.crafti.ink.feature.itemshare;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.zip.GZIPOutputStream;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

public final class ItemNbtEncoder {

	private ItemNbtEncoder() {}

	public static String encode(ItemStack stack) throws IOException {
		NBTTagCompound nbt = new NBTTagCompound();
		stack.writeToNBT(nbt);
		String nbtString = nbt.toString();

		ByteArrayOutputStream baos = new ByteArrayOutputStream();
		try (GZIPOutputStream gzip = new GZIPOutputStream(baos)) {
			gzip.write(nbtString.getBytes(StandardCharsets.UTF_8));
		}
		return Base64.getEncoder().encodeToString(baos.toByteArray());
	}
}
