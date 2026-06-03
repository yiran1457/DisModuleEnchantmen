package net.yiran.dismoduleenchantment;

import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import se.mickelus.tetra.module.SchematicRegistry;

@SuppressWarnings("removal")
@Mod(DisModuleEnchantment.MODID)
public class DisModuleEnchantment {
    public static final String MODID = "dis_module_enchantment";

    public DisModuleEnchantment() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        modEventBus.addListener(this::commonSetup);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(()->{
            SchematicRegistry.instance.registerSchematic(new DisBlockEnchantSchematic());
        });
    }
}
