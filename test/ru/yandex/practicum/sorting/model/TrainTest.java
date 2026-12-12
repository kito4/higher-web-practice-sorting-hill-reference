package ru.yandex.practicum.sorting.model;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrainTest {

    private static final Locomotive LOCO_FOR_TWO_WAGONS = new Locomotive("ТЭ", 2);

    @Test
    void trainWithoutWagonsHasPlainNumber() {
        Train train = new Train("0104");
        assertEquals("0104", train.getNumber());
        assertEquals("0104", train.getBaseNumber());
        assertTrue(train.isEmpty());
        assertFalse(train.hasLocomotive());
        assertFalse(train.isFull());
        assertNull(train.resolveType());
        assertNull(train.getCapacity());
        assertEquals(0, train.getWagons().size());
    }

    @Test
    void typeLetterAppearsAfterFirstWagonThatDefinesType() {
        Train train = new Train("0104");
        train.addWagon(new Wagon("00000001", WagonType.DANGEROUS));
        assertEquals("0104О", train.getNumber());
        assertEquals(WagonType.DANGEROUS, train.resolveType());
        train.addWagon(new Wagon("00000002", WagonType.EMPTY));
        assertEquals("0104О", train.getNumber()); //тип уже определён и не меняется
    }

    @Test
    void emptyWagonsDoNotDefineType() {
        Train train = new Train("0104");
        train.addWagon(new Wagon("00000001", WagonType.EMPTY));
        assertEquals("0104", train.getNumber());
        assertNull(train.resolveType());
        assertFalse(train.isEmpty());
    }

    @Test
    void capacityIsLimitedByLocomotive() {
        Train train = new Train("0001");
        assertNull(train.getCapacity());
        train.setLocomotive(LOCO_FOR_TWO_WAGONS);
        assertEquals(2, train.getCapacity().intValue());
        assertTrue(train.addWagon(wagon(1)));
        assertFalse(train.isFull());
        assertTrue(train.addWagon(wagon(2)));
        assertTrue(train.isFull());
        assertFalse(train.addWagon(wagon(3))); //полный состав вагон не принимает
        assertEquals(2, train.getWagons().size());
        assertFalse(train.addWagon(null));
    }

    @Test
    void wagonsAreKeptInArrivalOrder() {
        Train train = new Train("0001");
        train.setLocomotive(new Locomotive("ЭВЛ", 16));
        Wagon first = wagon(1);
        Wagon second = wagon(2);
        train.addWagon(first);
        train.addWagon(second);
        assertEquals(List.of(first, second), train.getWagons());
        assertEquals("ЭВЛ-16", train.getLocomotive().toString());
    }

    @Test
    void trainCannotBeCreatedWithoutNumber() {
        assertThrows(NullPointerException.class, () -> new Train(null));
    }

    @Test
    void pathIsKeptAndShownInDescription() {
        Train train = new Train("0001");
        train.setPath(3);
        assertEquals(Integer.valueOf(3), train.getPath());
        assertTrue(train.toString().contains("поезд 0001"));
        assertTrue(train.toString().contains("путь 3"));
    }

    private static Wagon wagon(int number) {
        return new Wagon(String.format("%08d", number), WagonType.CARGO);
    }
}
