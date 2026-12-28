package io.github.wkeremtech.hagglebook;

import com.google.gson.reflect.TypeToken;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.trading.MerchantOffer;
import org.lwjgl.glfw.GLFW;

public final class HaggleBook implements ClientModInitializer {
    public static final String ID = "haggle-book";
    private static final Type TYPE = new TypeToken<Map<String, List<Trader>>>() { }.getType();

    public static KeyMapping open;
    private static Map<String, List<Trader>> all = new HashMap<>();
    private static AbstractVillager clicked;
    private static Trader reading;
    private static Trader target;
    private static String targetLabel = "";
    private static int ticks;

    @Override
    public void onInitializeClient() {
        all = Store.load(Places.config("trades.json"), TYPE, HashMap::new);
        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(ID, "main"));
        open = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.haggle-book.open", GLFW.GLFW_KEY_U, category));
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level.isClientSide()) clicked = entity instanceof AbstractVillager villager ? villager : null;
            return InteractionResult.PASS;
        });
        ClientTickEvents.END_CLIENT_TICK.register(HaggleBook::tick);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> {
            save();
            clicked = null;
            reading = null;
            target = null;
        }));
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> save());
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(ID, "arrow"), HaggleBook::draw);
    }

    public static List<Trader> here() {
        return all.computeIfAbsent(Places.world(), k -> new ArrayList<>());
    }

    public static void save() {
        all.values().removeIf(List::isEmpty);
        Store.save(Places.config("trades.json"), all);
    }

    public static void follow(Trader trader, String label) {
        target = trader;
        targetLabel = label;
    }

    public static Trader target() {
        return target;
    }

    public static void forget(Trader trader) {
        here().remove(trader);
        if (target == trader) target = null;
        save();
    }

    private static void tick(Minecraft mc) {
        if (mc.player == null || mc.level == null) return;
        while (open.consumeClick()) mc.setScreen(new BookScreen(mc.screen));
        ticks++;
        if (mc.screen instanceof MerchantScreen screen) {
            if (clicked != null && !screen.getMenu().getOffers().isEmpty()) read(clicked, screen.getMenu());
        } else if (reading != null) {
            reading = null;
            clicked = null;
            save();
        }
        if (ticks % 100 == 0) updatePositions(mc);
        if (ticks % 8 == 0) sparkle(mc);
    }

    private static void read(AbstractVillager villager, MerchantMenu menu) {
        String uuid = villager.getUUID().toString();
        if (reading == null) {
            for (Trader old : here()) if (old.uuid.equals(uuid)) reading = old;
            if (reading == null) {
                reading = new Trader();
                reading.uuid = uuid;
                here().add(reading);
            }
            if (reading == target) target = null;
        }
        reading.name = villager.getName().getString();
        reading.level = menu.showProgressBar() ? menu.getTraderLevel() : 0;
        reading.seen = System.currentTimeMillis();
        place(reading, villager);
        reading.offers.clear();
        for (MerchantOffer offer : menu.getOffers()) reading.offers.add(note(offer));
    }

    private static Trader.Offer note(MerchantOffer offer) {
        Trader.Offer out = new Trader.Offer();
        ItemStack result = offer.getResult();
        out.id = BuiltInRegistries.ITEM.getKey(result.getItem()).toString();
        out.name = result.getHoverName().getString();
        out.extra = enchantments(result);
        out.count = result.getCount();
        out.costId = BuiltInRegistries.ITEM.getKey(offer.getCostA().getItem()).toString();
        out.cost = offer.getCostA().getHoverName().getString();
        out.costCount = offer.getCostA().getCount();
        if (!offer.getCostB().isEmpty()) {
            out.cost2 = offer.getCostB().getHoverName().getString();
            out.cost2Count = offer.getCostB().getCount();
        }
        out.soldOut = offer.isOutOfStock();
        return out;
    }

    private static String enchantments(ItemStack stack) {
        StringBuilder out = new StringBuilder();
        for (var type : List.of(DataComponents.ENCHANTMENTS, DataComponents.STORED_ENCHANTMENTS)) {
            ItemEnchantments list = stack.get(type);
            if (list == null) continue;
            for (var entry : list.entrySet()) {
                if (!out.isEmpty()) out.append(", ");
                out.append(Enchantment.getFullname(entry.getKey(), entry.getIntValue()).getString());
            }
        }
        return out.toString();
    }

    private static void place(Trader trader, Entity entity) {
        trader.dimension = Places.dimension();
        trader.x = entity.getBlockX();
        trader.y = entity.getBlockY();
        trader.z = entity.getBlockZ();
    }

    /** Known traders that the client can see anyway keep an up to date position. */
    private static void updatePositions(Minecraft mc) {
        if (here().isEmpty()) return;
        Map<String, Trader> known = new HashMap<>();
        for (Trader trader : here()) known.put(trader.uuid, trader);
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof AbstractVillager)) continue;
            Trader trader = known.get(entity.getUUID().toString());
            if (trader != null) place(trader, entity);
        }
    }

    private static void sparkle(Minecraft mc) {
        if (target == null || mc.isPaused() || !target.dimension.equals(Places.dimension())) return;
        if (target.distance(mc.player.getX(), mc.player.getY(), mc.player.getZ()) > 32) return;
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!entity.getUUID().toString().equals(target.uuid)) continue;
            place(target, entity);
            var random = mc.level.getRandom();
            mc.level.addParticle(ParticleTypes.HAPPY_VILLAGER, entity.getX() + random.nextDouble() - 0.5,
                    entity.getY() + entity.getBbHeight() + 0.3, entity.getZ() + random.nextDouble() - 0.5, 0, 0, 0);
            return;
        }
    }

    static String dimensionName(String id) {
        StringBuilder out = new StringBuilder();
        for (String word : id.substring(id.indexOf(':') + 1).split("[_/]")) {
            if (word.isEmpty()) continue;
            if (!out.isEmpty()) out.append(' ');
            out.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return out.toString();
    }

    /** "↗ 24 m", or the dimension the trader is in. */
    static Component direction(Trader trader) {
        Minecraft mc = Minecraft.getInstance();
        if (!trader.dimension.equals(Places.dimension())) {
            return Component.translatable("haggle-book.other", dimensionName(trader.dimension));
        }
        double distance = trader.distance(mc.player.getX(), mc.player.getY(), mc.player.getZ());
        return Component.literal(Compass.arrow(trader.x + 0.5 - mc.player.getX(), trader.z + 0.5 - mc.player.getZ(), mc.player.getYRot())
                + " " + Math.round(distance) + " m");
    }

    private static void draw(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (target == null || mc.player == null || mc.options.hideGui) return;
        Component where = Component.empty().append(direction(target)).append("  ·  " + target.name);
        int width = Math.max(mc.font.width(where), mc.font.width(targetLabel)) + 12;
        int x = (g.guiWidth() - width) / 2;
        int y = g.guiHeight() - 84;
        g.fill(x, y, x + width, y + 24, 0x90101418);
        g.drawCenteredString(mc.font, targetLabel, g.guiWidth() / 2, y + 3, 0xFF6BE39A);
        g.drawCenteredString(mc.font, where, g.guiWidth() / 2, y + 13, 0xFFFFFFFF);
    }
}
