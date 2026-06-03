package net.yiran.dismoduleenchantment;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraftforge.common.ToolAction;
import net.minecraftforge.registries.ForgeRegistries;
import se.mickelus.tetra.aspect.TetraEnchantmentHelper;
import se.mickelus.tetra.gui.GuiTextures;
import se.mickelus.tetra.items.modular.IModularItem;
import se.mickelus.tetra.module.data.GlyphData;
import se.mickelus.tetra.module.schematic.OutcomePreview;
import se.mickelus.tetra.module.schematic.SchematicType;
import se.mickelus.tetra.module.schematic.UpgradeSchematic;

import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

public class DisBlockEnchantSchematic implements UpgradeSchematic {
    public static String localizationPrefix = "tetra/schematic/";
    public static String key = "dis_book_enchant";
    public static String nameSuffix = ".name";
    public static String descriptionSuffix = ".description";
    public static String slotSuffix = ".slot1";
    public static Item UseItem;
    public GlyphData glyph;
    public static Cache<String, String> enchantmentCache = CacheBuilder.newBuilder().maximumSize(1000L).expireAfterWrite(5L, TimeUnit.MINUTES).build();

    public DisBlockEnchantSchematic() {
        this.glyph = new GlyphData(GuiTextures.glyphs, 96, 224);
        UseItem = Items.BOOK;
    }


    @Override
    public String getKey() {
        return key;
    }

    @Override
    public String getName() {
        return I18n.get(localizationPrefix + key + nameSuffix);
    }

    @Override
    public String[] getSources() {
        return new String[]{DisModuleEnchantment.MODID};
    }

    @Override
    public String getDescription(ItemStack itemStack) {
        return I18n.get(localizationPrefix + key + descriptionSuffix);
    }

    @Override
    public int getNumMaterialSlots() {
        return 1;
    }

    @Override
    public String getSlotName(final ItemStack itemStack, final int index) {
        return I18n.get(localizationPrefix + key + slotSuffix);
    }

    @Override
    public ItemStack[] getSlotPlaceholders(ItemStack itemStack, int index) {
        return new ItemStack[]{UseItem.getDefaultInstance()};
    }

    @Override
    public int getRequiredQuantity(ItemStack itemStack, int i, ItemStack itemStack1) {
        return 1;
    }

    @Override
    public boolean acceptsMaterial(ItemStack itemStack, String itemSlot, int index, ItemStack materialStack) {
        if (materialStack.isEmpty()) {
            return false;
        }
        return materialStack.getItem() == UseItem;
    }

    @Override
    public boolean isMaterialsValid(ItemStack itemStack, String itemSlot, ItemStack[] materials) {
        return acceptsMaterial(itemStack, itemSlot, 0, materials[0]);
    }

    @Override
    public boolean isRelevant(ItemStack itemStack) {
        return itemStack.getItem() instanceof IModularItem;
    }

    @Override
    public boolean isApplicableForSlot(String s, ItemStack itemStack) {
        return getTargetEnchantment(itemStack, s) != null;
    }

    @Override
    public boolean canApplyUpgrade(Player player, ItemStack itemStack, ItemStack[] materials, String slot, Map<ToolAction, Integer> availableTools) {
        return isMaterialsValid(itemStack, slot, materials)
                && (player.isCreative() || player.experienceLevel >= getExperienceCost(itemStack, materials, slot));
    }

    @Override
    public boolean isIntegrityViolation(Player player, ItemStack itemStack, ItemStack[] itemStacks, String s) {
        return false;
    }

    @Override
    public ItemStack applyUpgrade(ItemStack itemStack, ItemStack[] materials, boolean consumeMaterials, String slot, Player player) {
        ItemStack upgradedStack = itemStack.copy();

        Enchantment enchantment = getTargetEnchantment(itemStack, slot);
        if (consumeMaterials) {
            ItemStack droppedStack = EnchantedBookItem.createForEnchantment(new EnchantmentInstance(enchantment, EnchantmentHelper.getTagEnchantmentLevel(enchantment, itemStack)));

            if (!player.getInventory().add(droppedStack)) {
                player.drop(droppedStack, false);
            }

            materials[0].shrink(1);
        }
        TetraEnchantmentHelper.removeEnchantment(upgradedStack, enchantment);

        return upgradedStack;
    }

    @Override
    public boolean checkTools(ItemStack itemStack, ItemStack[] itemStacks, Map<ToolAction, Integer> map) {
        return true;
    }

    @Override
    public Map<ToolAction, Integer> getRequiredToolLevels(ItemStack itemStack, ItemStack[] itemStacks) {
        return Map.of();
    }

    @Override
    public SchematicType getType() {
        return SchematicType.improvement;
    }

    @Override
    public GlyphData getGlyph() {
        return glyph;
    }

    @Override
    public OutcomePreview[] getPreviews(ItemStack itemStack, String s) {
        return new OutcomePreview[0];
    }

    @Override
    public int getExperienceCost(ItemStack targetStack, ItemStack[] materials, String slot) {
        Enchantment enchantment = getTargetEnchantment(targetStack, slot);
        if (enchantment != null) {
            int multiplier = 1;
            if (enchantment.isTreasureOnly()) {
                multiplier *= 3;
            }
            return EnchantmentHelper.getTagEnchantmentLevel(enchantment, targetStack) * multiplier;
        }
        return 0;
    }

    public static Enchantment getTargetEnchantment(ItemStack itemStack, String slot) {
        String enchant = getTargetEnchantmentString(itemStack, slot);
        if (enchant.isEmpty()) return null;
        return ForgeRegistries.ENCHANTMENTS.getValue(new ResourceLocation(enchant));
    }

    public static String getTargetEnchantmentString(ItemStack itemStack, String slot) {
        CompoundTag mappings = itemStack.getTagElement("EnchantmentMapping");
        try {
            String cacheKey = itemStack.getOrCreateTag().getString("id");
            if (slot != null) {
                cacheKey = cacheKey + "-" + slot;
            }

            return enchantmentCache.get(
                    cacheKey,
                    () -> {
                        if (mappings == null) return "";
                        return mappings.getAllKeys()
                                .stream()
                                .filter(key -> mappings.getString(key).equals(slot))
                                .findFirst()
                                .orElse("");
                    }
            );
        } catch (ExecutionException e) {
            return "";
        }
    }
}
