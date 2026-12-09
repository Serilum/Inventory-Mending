package com.serilum.inventorymending.mixin;

import com.serilum.inventorymending.util.Util;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ExperienceOrb;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ExperienceOrb.class, priority = 999)
public abstract class ExperienceOrbMixin {
	@Shadow protected abstract int repairPlayerItems(ServerPlayer serverPlayer, int amount);

	@Inject(method = "repairPlayerItems(Lnet/minecraft/server/level/ServerPlayer;I)I", at = @At(value = "HEAD"), cancellable = true)
	public void repairPlayerItems_priorityOrder(ServerPlayer serverPlayer, int amount, CallbackInfoReturnable<Integer> cir) {
		String groupToMend = Util.getGroupToMend(serverPlayer);
		if (groupToMend == null) {
			if (!Util.isGroupEnabled("equipped")) {
				cir.setReturnValue(amount);
			}
			return;
		}

		if (groupToMend.equals("equipped")) {
			return;
		}

		int remainingAmount = Util.repairRandomItemInGroup(serverPlayer, groupToMend, amount);
		if (remainingAmount > 0) {
			remainingAmount = this.repairPlayerItems(serverPlayer, remainingAmount);
		}

		cir.setReturnValue(remainingAmount);
	}
}
