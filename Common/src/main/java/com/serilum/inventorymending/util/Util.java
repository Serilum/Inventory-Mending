package com.serilum.inventorymending.util;

import com.natamus.collective.functions.ConfigFunctions;
import com.serilum.inventorymending.config.ConfigHandler;
import net.minecraft.core.Holder;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;

import java.util.ArrayList;
import java.util.List;

public class Util {
	public static boolean isDamagedMendingItem(ItemStack itemStack) {
		if (!itemStack.isDamaged()) {
			return false;
		}

		ItemEnchantments itemEnchantments = itemStack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
		for (Holder<Enchantment> enchantment : itemEnchantments.keySet()) {
			if (enchantment.value().effects().has(EnchantmentEffectComponents.REPAIR_WITH_XP)) {
				return true;
			}
		}

		return false;
	}

	public static List<ItemStack> getDamagedMendingItems(List<ItemStack> itemStacks) {
		List<ItemStack> mendingItems = new ArrayList<>();

		for (ItemStack itemStack : itemStacks) {
			if (isDamagedMendingItem(itemStack)) {
				mendingItems.add(itemStack);
			}
		}

		return mendingItems;
	}

	public static List<ItemStack> getEquippedItems(Player player) {
		List<ItemStack> equippedItems = new ArrayList<>();

		for (EquipmentSlot equipmentSlot : EquipmentSlot.values()) {
			equippedItems.add(player.getItemBySlot(equipmentSlot));
		}

		return equippedItems;
	}

	public static List<ItemStack> getSearchedInventoryItems(Player player) {
		List<ItemStack> inventoryItems = new ArrayList<>();

		Inventory playerInventory = player.getInventory();
		for (int i = 0; i < Inventory.INVENTORY_SIZE; i++) {
			if (ConfigHandler.mendToolbarOnly && i >= Inventory.getSelectionSize()) {
				break;
			}

			inventoryItems.add(playerInventory.getItem(i));
		}

		return inventoryItems;
	}

	public static List<ItemStack> getToolbarItems(Player player) {
		List<ItemStack> toolbarItems = new ArrayList<>();
		ItemStack heldItem = player.getMainHandItem();

		Inventory playerInventory = player.getInventory();
		for (int i = 0; i < Inventory.getSelectionSize(); i++) {
			ItemStack toolbarItem = playerInventory.getItem(i);
			if (toolbarItem != heldItem) {
				toolbarItems.add(toolbarItem);
			}
		}

		return toolbarItems;
	}

	public static List<ItemStack> getRestOfInventoryItems(Player player) {
		List<ItemStack> inventoryItems = new ArrayList<>();
		if (ConfigHandler.mendToolbarOnly) {
			return inventoryItems;
		}

		Inventory playerInventory = player.getInventory();
		for (int i = Inventory.getSelectionSize(); i < Inventory.INVENTORY_SIZE; i++) {
			inventoryItems.add(playerInventory.getItem(i));
		}

		return inventoryItems;
	}

	public static boolean isShulkerBox(ItemStack itemStack) {
		return Block.byItem(itemStack.getItem()) instanceof ShulkerBoxBlock;
	}

	public static NonNullList<ItemStack> getShulkerBoxContents(ItemStack shulkerBox) {
		NonNullList<ItemStack> contents = NonNullList.withSize(ShulkerBoxBlockEntity.CONTAINER_SIZE, ItemStack.EMPTY);
		shulkerBox.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(contents);
		return contents;
	}

	public static List<ItemStack> getShulkerBoxesWithDamagedMendingItems(Player player) {
		List<ItemStack> shulkerBoxes = new ArrayList<>();

		for (ItemStack inventoryItem : getSearchedInventoryItems(player)) {
			if (isShulkerBox(inventoryItem) && !getDamagedMendingItems(getShulkerBoxContents(inventoryItem)).isEmpty()) {
				shulkerBoxes.add(inventoryItem);
			}
		}

		return shulkerBoxes;
	}

	public static List<ItemStack> getDamagedMendingShulkerBoxItems(Player player) {
		List<ItemStack> mendingItems = new ArrayList<>();

		for (ItemStack shulkerBox : getShulkerBoxesWithDamagedMendingItems(player)) {
			mendingItems.addAll(getDamagedMendingItems(getShulkerBoxContents(shulkerBox)));
		}

		return mendingItems;
	}

	public static List<ItemStack> getDamagedMendingItemsInGroup(Player player, String group) {
		switch (group) {
			case "equipped" -> {
				return getDamagedMendingItems(getEquippedItems(player));
			}
			case "toolbar" -> {
				return getDamagedMendingItems(getToolbarItems(player));
			}
			case "inventory" -> {
				return getDamagedMendingItems(getRestOfInventoryItems(player));
			}
			case "shulker_boxes" -> {
				return getDamagedMendingShulkerBoxItems(player);
			}
			default -> {
				return new ArrayList<>();
			}
		}
	}

	public static boolean isGroupEnabled(String group) {
		return ConfigFunctions.getEnabledOrderKeys(ConfigHandler.mendingPriorityOrder).contains(group);
	}

	public static String getGroupToMend(Player player) {
		for (String group : ConfigFunctions.getEnabledOrderKeys(ConfigHandler.mendingPriorityOrder)) {
			if (!getDamagedMendingItemsInGroup(player, group).isEmpty()) {
				return group;
			}
		}

		return null;
	}

	public static int repairRandomItemInGroup(ServerPlayer serverPlayer, String group, int experience) {
		if (group.equals("shulker_boxes")) {
			return repairRandomShulkerBoxItem(serverPlayer, experience);
		}

		List<ItemStack> mendingItems = getDamagedMendingItemsInGroup(serverPlayer, group);

		ItemStack mendingItem = mendingItems.get(serverPlayer.getRandom().nextInt(mendingItems.size()));
		return repairWithExperience(serverPlayer.serverLevel(), mendingItem, experience);
	}

	public static int repairRandomShulkerBoxItem(ServerPlayer serverPlayer, int experience) {
		List<ItemStack> shulkerBoxes = getShulkerBoxesWithDamagedMendingItems(serverPlayer);
		ItemStack shulkerBox = shulkerBoxes.get(serverPlayer.getRandom().nextInt(shulkerBoxes.size()));

		NonNullList<ItemStack> contents = getShulkerBoxContents(shulkerBox);
		List<ItemStack> mendingItems = getDamagedMendingItems(contents);

		ItemStack mendingItem = mendingItems.get(serverPlayer.getRandom().nextInt(mendingItems.size()));
		int remainingExperience = repairWithExperience(serverPlayer.serverLevel(), mendingItem, experience);

		shulkerBox.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(contents));
		return remainingExperience;
	}

	public static int repairWithExperience(ServerLevel serverLevel, ItemStack itemStack, int experience) {
		int durabilityFromExperience = EnchantmentHelper.modifyDurabilityToRepairFromXp(serverLevel, itemStack, experience);
		int repair = Math.min(durabilityFromExperience, itemStack.getDamageValue());
		itemStack.setDamageValue(itemStack.getDamageValue() - repair);

		if (repair <= 0) {
			return 0;
		}

		return experience - repair * experience / durabilityFromExperience;
	}
}
