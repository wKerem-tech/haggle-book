package io.github.wkeremtech.hagglebook;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

public final class BookScreen extends ListScreen {
    private record Found(Trader trader, Trader.Offer offer) {
    }

    public BookScreen(Screen parent) {
        super(Component.translatable("haggle-book.title"), parent, true);
    }

    @Override
    protected Component emptyText() {
        return Component.translatable("haggle-book.empty");
    }

    @Override
    protected List<Row> rows(String query) {
        List<Found> found = new ArrayList<>();
        for (Trader trader : HaggleBook.here()) {
            for (Trader.Offer offer : trader.offers) {
                if (query.isEmpty() || offer.matches(query)) found.add(new Found(trader, offer));
            }
        }
        found.sort(Comparator.comparing((Found f) -> f.offer.soldOut).thenComparingDouble(f -> f.offer.unitPrice()));
        List<Row> rows = new ArrayList<>();
        for (Found f : found) rows.add(row(f.trader, f.offer));
        return rows;
    }

    private Row row(Trader trader, Trader.Offer offer) {
        ItemStack icon = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(offer.id)), Math.max(1, offer.count));
        String what = offer.extra.isEmpty() ? offer.name : offer.name + " (" + offer.extra + ")";
        MutableComponent title = Component.literal(what + "  ").append(Component.literal(offer.price()).withColor(0x6BE39A));
        MutableComponent detail = Component.empty();
        if (offer.soldOut) detail.append(Component.translatable("haggle-book.sold").withColor(0xFF7A6B)).append("  ·  ");
        detail.append(trader.level > 0 ? Component.translatable("haggle-book.level", trader.name, trader.level) : Component.literal(trader.name));
        detail.append("  ·  ").append(HaggleBook.direction(trader)).append("  ·  " + trader.x + " " + trader.y + " " + trader.z);
        return new Row(icon, title, detail, () -> {
            HaggleBook.follow(trader, what);
            minecraft.setScreen(null);
        }, () -> HaggleBook.forget(trader));
    }

    @Override
    protected List<Button> footer() {
        Button clear = Button.builder(Component.translatable("haggle-book.stop"), b -> {
            HaggleBook.follow(null, "");
            b.active = false;
        }).build();
        clear.active = HaggleBook.target() != null;
        return List.of(clear);
    }
}
