package com.blakebr0.cucumber.crafting.ingredient;

import net.minecraft.world.item.crafting.Ingredient;

/** Stand-in for a counted ingredient of Cucumber. */
public record SizedIngredient(Ingredient ingredient, int count) {
}
