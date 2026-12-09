package com.serilum.inventorymending.config;

import com.natamus.collective.config.DuskConfig;
import com.serilum.inventorymending.util.Reference;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;

public class ConfigHandler extends DuskConfig {
	public static HashMap<String, List<String>> configMetaData = new HashMap<String, List<String>>();

	@Entry(order = {"equipped", "toolbar", "inventory", "shulker_boxes"}) public static String mendingPriorityOrder = "equipped,toolbar,inventory,shulker_boxes";
	@Entry public static boolean mendToolbarOnly = false;

	public static void initConfig() {
		configMetaData.put("mendingPriorityOrder", Arrays.asList(
			"Which mending items are repaired first, and which are repaired at all: worn and held items, the toolbar, the rest of the inventory and items inside shulker boxes."
		));
		configMetaData.put("mendToolbarOnly", Arrays.asList(
			"Whether only the toolbar is searched for mending items and shulker boxes."
		));

		DuskConfig.init(Reference.NAME, Reference.MOD_ID, ConfigHandler.class);
	}
}
