package ru.yandex.practicum.sorting.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WagonTypeTest {

    @Test
    void symbolIsRecognisedForEveryType() {
        assertEquals(WagonType.PASSENGER, WagonType.fromSymbol("Л"));
        assertEquals(WagonType.CARGO, WagonType.fromSymbol("Г"));
        assertEquals(WagonType.DANGEROUS, WagonType.fromSymbol("О"));
        assertEquals(WagonType.EMPTY, WagonType.fromSymbol("П"));
    }

    @Test
    void unknownSymbolGivesNull() {
        assertNull(WagonType.fromSymbol("Я"));
        assertNull(WagonType.fromSymbol(""));
        assertNull(WagonType.fromSymbol(null));
        assertNull(WagonType.fromSymbol("ГГ"));
    }

    @Test
    void everyTypeIsDescribedByItsOwnSymbol() {
        for (WagonType type : WagonType.values()) {
            assertEquals(type, WagonType.fromSymbol(type.getSymbol()));
            assertEquals(type.getSymbol(), type.toString());
            assertFalse(type.getDescription().isEmpty());
        }
    }

    @Test
    void passengerTrainAcceptsOnlyPassengerWagons() {
        assertTrue(WagonType.PASSENGER.accepts(WagonType.PASSENGER));
        assertFalse(WagonType.PASSENGER.accepts(WagonType.CARGO));
        assertFalse(WagonType.PASSENGER.accepts(WagonType.DANGEROUS));
        assertFalse(WagonType.PASSENGER.accepts(WagonType.EMPTY));
    }

    @Test
    void cargoTrainAcceptsCargoAndEmptyWagonsOnly() {
        assertTrue(WagonType.CARGO.accepts(WagonType.CARGO));
        assertTrue(WagonType.CARGO.accepts(WagonType.EMPTY));
        assertFalse(WagonType.CARGO.accepts(WagonType.DANGEROUS));
        assertFalse(WagonType.CARGO.accepts(WagonType.PASSENGER));
    }

    @Test
    void dangerousGoodsTrainAcceptsDangerousAndEmptyWagonsOnly() {
        assertTrue(WagonType.DANGEROUS.accepts(WagonType.DANGEROUS));
        assertTrue(WagonType.DANGEROUS.accepts(WagonType.EMPTY));
        assertFalse(WagonType.DANGEROUS.accepts(WagonType.CARGO));
        assertFalse(WagonType.DANGEROUS.accepts(WagonType.PASSENGER));
    }

    @Test
    void emptyWagonIsNotATrainType() {
        assertFalse(WagonType.EMPTY.isTrainType());
        for (WagonType type : WagonType.values()) {
            assertEquals(type != WagonType.EMPTY, type.isTrainType());
            assertFalse(WagonType.EMPTY.accepts(type)); //порожний поезд не бывает
        }
    }
}
