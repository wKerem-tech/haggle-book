package io.github.wkeremtech.hagglebook.test;

import io.github.wkeremtech.hagglebook.HaggleBook;
import io.github.wkeremtech.hagglebook.Trader;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.core.BlockPos;

public final class PlayTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        // The test machine has no graphics card: draw little until the world is there, or nothing is left to make it.
        context.runOnClient(mc -> {
            mc.options.menuBackgroundBlurriness().set(0);
            mc.options.framerateLimit().set(10);
            mc.options.renderDistance().set(5);
            mc.options.simulationDistance().set(5);
        });
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getClientWorld().waitForChunksRender();
            context.runOnClient(mc -> {
                mc.options.menuBackgroundBlurriness().set(5);
                mc.options.framerateLimit().set(60);
            });
            BlockPos p = context.computeOnClient(mc -> mc.player.blockPosition());
            var server = world.getServer();
            server.runCommand("tp @p " + (p.getX() + 0.5) + " " + p.getY() + " " + (p.getZ() + 0.5) + " 0 10");
            server.runCommand("summon villager " + (p.getX() + 0.5) + " " + p.getY() + " " + (p.getZ() + 2.5)
                    + " {NoAI:1b,Rotation:[180f,0f],VillagerData:{profession:\"minecraft:librarian\",level:3,type:\"minecraft:plains\"},Offers:{Recipes:["
                    + "{buy:{id:\"minecraft:emerald\",count:12},buyB:{id:\"minecraft:book\",count:1},sell:{id:\"minecraft:enchanted_book\",count:1,components:{\"minecraft:stored_enchantments\":{\"minecraft:mending\":1}}},maxUses:12},"
                    + "{buy:{id:\"minecraft:paper\",count:24},sell:{id:\"minecraft:emerald\",count:1},maxUses:16},"
                    + "{buy:{id:\"minecraft:emerald\",count:9},sell:{id:\"minecraft:bookshelf\",count:1},maxUses:12,uses:12}]}}");
            context.waitTicks(20);
            context.getInput().pressKey(options -> options.keyUse);
            context.waitForScreen(MerchantScreen.class);
            context.waitTicks(10);
            context.runOnClient(mc -> mc.player.closeContainer());
            context.waitTicks(5);
            Trader trader = context.computeOnClient(mc -> HaggleBook.here().isEmpty() ? null : HaggleBook.here().getFirst());
            check(trader != null && trader.offers.size() == 3, "all trades are written down");
            check(trader.offers.getFirst().matches("mending"), "the enchantment is known");
            check(trader.offers.getFirst().price().equals("12 Emerald + 1 Book"), "the price is known");
            check(trader.offers.get(2).soldOut, "sold out trades are marked");
            check(trader.level == 3, "the level is known");

            server.runCommand("tp @p " + (p.getX() + 7.5) + " " + p.getY() + " " + (p.getZ() - 4.5) + " 45 5");
            context.waitTicks(20);
            context.getInput().pressKey(HaggleBook.open);
            context.waitTicks(5);
            context.takeScreenshot("book");
            context.getInput().typeChars("mending");
            context.waitTicks(5);
            context.takeScreenshot("search");
            context.getInput().setCursorPos(context.computeOnClient(mc -> mc.getWindow().getScreenWidth() / 2.0), 125);
            context.getInput().pressMouse(0);
            context.waitTicks(40);
            check(context.computeOnClient(mc -> mc.screen == null && HaggleBook.target() == trader), "clicking an offer leads to the villager");
            context.takeScreenshot("arrow");
        }
    }

    private static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError("Failed: " + what);
        System.out.println("PLAYTEST ok: " + what);
    }
}
