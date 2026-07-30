package com.ucucraft.utils.modules;

import com.ucucraft.utils.UcucraftUtils;
import com.ucucraft.utils.core.AbstractModule;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;

public final class EasyGappleModule extends AbstractModule {

    private NamespacedKey recipeKey;

    public EasyGappleModule(UcucraftUtils plugin) {
        super(plugin);
    }

    @Override
    public String id() {
        return "easy-gapples";
    }

    @Override
    public void onEnable() {
        int ingots = Math.max(1, Math.min(8, config().getInt("ingots", 4)));
        recipeKey = new NamespacedKey(plugin, "easy_golden_apple");

        Bukkit.removeRecipe(NamespacedKey.minecraft("golden_apple"));
        Bukkit.removeRecipe(recipeKey);

        ShapedRecipe recipe = new ShapedRecipe(recipeKey, new ItemStack(Material.GOLDEN_APPLE));
        recipe.shape(layout(ingots));
        recipe.setIngredient('G', Material.GOLD_INGOT);
        recipe.setIngredient('A', Material.APPLE);
        Bukkit.addRecipe(recipe);
    }

    private String[] layout(int ingots) {
        char[] grid = new char[9];
        for (int i = 0; i < 9; i++) grid[i] = ' ';
        grid[4] = 'A';
        int placed = 0;
        int[] order = {1, 3, 5, 7, 0, 2, 6, 8};
        for (int slot : order) {
            if (placed >= ingots) break;
            grid[slot] = 'G';
            placed++;
        }
        return new String[]{
                "" + grid[0] + grid[1] + grid[2],
                "" + grid[3] + grid[4] + grid[5],
                "" + grid[6] + grid[7] + grid[8]
        };
    }

    @Override
    public void onDisable() {
        super.onDisable();
        if (recipeKey != null) Bukkit.removeRecipe(recipeKey);
    }
}
