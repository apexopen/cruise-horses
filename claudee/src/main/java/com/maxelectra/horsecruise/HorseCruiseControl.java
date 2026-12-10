package com.maxelectra.horsecruise;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.animal.equine.AbstractHorse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HorseCruiseControl implements ModInitializer {
	public static final String MOD_ID = "horsecruisecontrol";

	// This logger is used to write text to the console and the log file.
	// It is considered best practice to use your mod id as the logger's name.
	// That way, it's clear which mod wrote info, warnings, and errors.
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		// Ridden horses take no fall damage, so flying horses can land from space.
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
			if (entity instanceof AbstractHorse horse
					&& horse.isVehicle()
					&& source.is(DamageTypeTags.IS_FALL)) {
				return false;
			}
			return true;
		});

		LOGGER.info("Hello Fabric world! The horses can fly now.");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
