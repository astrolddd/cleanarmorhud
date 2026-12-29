package com.github.astrolddd.cleanhud.config;

public enum HotbarSplitMode {
	ARMOR_2_AND_2("armor_2_2"),
	ARMOR_LEFT_HANDS_RIGHT("armor_hands");

	private final String id;

	HotbarSplitMode(String id) {
		this.id = id;
	}

	public String getId() {
		return id;
	}

	public static HotbarSplitMode fromId(String id) {
		for (HotbarSplitMode mode : values()) {
			if (mode.id.equals(id)) {
				return mode;
			}
		}
		return ARMOR_2_AND_2;
	}
}
