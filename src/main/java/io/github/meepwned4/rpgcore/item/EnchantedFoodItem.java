package io.github.meepwned4.rpgcore.item;

import io.github.meepwned4.rpgcore.core.Cooking;
import io.github.meepwned4.rpgcore.core.EnchantedCuisine;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

/** Native nourishment/remainders are handled by Item; infusion is delivered exactly on a completed use.
 * Keeping effects out of the FOOD component's supplier-backed effect list keeps equal-grade meals stackable.
 * The authoritative recipe identity and batch quality are saved in the ordinary cooking metadata. */
public final class EnchantedFoodItem extends Item {
    private final Cooking.Recipe recipe;
    public EnchantedFoodItem(Properties properties,Cooking.Recipe recipe){
        super(properties);
        if(!recipe.enchanted()||!recipe.edible())throw new IllegalArgumentException("Expected an enchanted meal");
        this.recipe=recipe;
    }
    @Override public UseAnim getUseAnimation(ItemStack stack){return recipe.bottle()?UseAnim.DRINK:super.getUseAnimation(stack);}
    @Override public ItemStack finishUsingItem(ItemStack stack,Level level,LivingEntity consumer){
        // Capture before native consumption mutates or replaces the stack with a returned container.
        boolean edible=!stack.isEmpty()&&stack.is(this)&&stack.get(DataComponents.FOOD)!=null;
        int before=stack.getCount();
        var effects=edible?CookingItems.enchantments(stack):List.<EnchantedCuisine.Effect>of();
        ItemStack remainder=super.finishUsingItem(stack,level,consumer);
        if(!level.isClientSide&&edible&&(stack.getCount()<before||!remainder.is(this)
                ||consumer instanceof Player player&&player.getAbilities().instabuild))
            CuisineEffects.apply(consumer,effects);
        return remainder;
    }
}
