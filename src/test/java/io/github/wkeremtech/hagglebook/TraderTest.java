package io.github.wkeremtech.hagglebook;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TraderTest {
    private static Trader.Offer book() {
        Trader.Offer offer = new Trader.Offer();
        offer.id = "minecraft:enchanted_book";
        offer.name = "Enchanted Book";
        offer.extra = "Mending";
        offer.count = 1;
        offer.costId = "minecraft:emerald";
        offer.cost = "Emerald";
        offer.costCount = 12;
        offer.cost2 = "Book";
        offer.cost2Count = 1;
        return offer;
    }

    @Test
    void searchesResultAndPrice() {
        assertTrue(book().matches("mending"));
        assertTrue(book().matches("emerald mend"));
        assertFalse(book().matches("silk"));
        assertEquals("12 Emerald + 1 Book", book().price());
    }

    @Test
    void cheaperPerPieceComesFirst() {
        Trader.Offer many = book();
        many.count = 4;
        assertTrue(many.unitPrice() < book().unitPrice());
        Trader.Offer sticks = book();
        sticks.costId = "minecraft:stick";
        sticks.costCount = 1;
        assertTrue(book().unitPrice() < sticks.unitPrice());
    }
}
