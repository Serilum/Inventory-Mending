package com.serilum.inventorymending.mixin;

import com.serilum.inventorymending.util.Util;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ExperienceOrb.class, priority = 999)
public abstract class ExperienceOrbMixin {
	@Shadow protected abstract int repairPlayerItems(Player player, int amount);

	@Inject(method = "repairPlayerItems(Lnet/minecraft/world/entity/player/Player;I)I", at = @At(value = "HEAD"), cancellable = true)
	public void repairPlayerItems_priorityOrder(Player player, int amount, CallbackInfoReturnable<Integer> cir) {
		String groupToMend = Util.getGroupToMend(player);
		if (groupToMend == null) {
			if (!Util.isGroupEnabled("equipped")) {
				cir.setReturnValue(amount);
			}
			return;
		}

		if (groupToMend.equals("equipped")) {
			return;
		}

		int remainingAmount = Util.repairRandomItemInGroup(player, groupToMend, amount);
		if (remainingAmount > 0) {
			remainingAmount = this.repairPlayerItems(player, remainingAmount);
		}

		cir.setReturnValue(remainingAmount);
	}
}
