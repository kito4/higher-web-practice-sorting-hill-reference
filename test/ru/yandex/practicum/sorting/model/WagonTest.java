package ru.yandex.practicum.sorting.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class WagonTest {

    @Test
    void parsesInternalFormatWithSlash() {
        Wagon wagon = Wagon.parse("42314281/Г");
        assertNotNull(wagon);
        assertEquals("42314281", wagon.getNumber());
        assertEquals(WagonType.CARGO, wagon.getType());
    }

    @Test
    void parsesHumanFormatWithLetterRightAfterNumber() {
        Wagon wagon = Wagon.parse("42314281Г");
        assertNotNull(wagon);
        assertEquals("42314281", wagon.getNumber());
        assertEquals(WagonType.CARGO, wagon.getType());
    }

    @Test
    void bothFormatsGiveTheSameWagon() {
        assertEquals(Wagon.parse("42314281Г"), Wagon.parse("42314281/Г"));
    }

    @Test
    void everyTypeIsParsed() {
        assertEquals(WagonType.PASSENGER, Wagon.parse("00000001/Л").getType());
        assertEquals(WagonType.CARGO, Wagon.parse("00000002/Г").getType());
        assertEquals(WagonType.DANGEROUS, Wagon.parse("00000003/О").getType());
        assertEquals(WagonType.EMPTY, Wagon.parse("00000004/П").getType());
    }

    @Test
    void surroundingSpacesAreIgnored() {
        Wagon wagon = Wagon.parse("  42314281/О \n");
        assertNotNull(wagon);
        assertEquals("42314281", wagon.getNumber());
        assertEquals(WagonType.DANGEROUS, wagon.getType());
    }

    @Test
    void wrongDescriptionIsRejected() {
        assertAll(
                () -> assertNull(Wagon.parse(null)),
                () -> assertNull(Wagon.parse("")),
                () -> assertNull(Wagon.parse("   ")),
                () -> assertNull(Wagon.parse("42314281")), //нет типа
                () -> assertNull(Wagon.parse("2341428/Г")), //в номере 7 цифр
                () -> assertNull(Wagon.parse("423142811/Г")), //в номере 9 цифр
                () -> assertNull(Wagon.parse("4231428a/Г")), //в номере буква
                () -> assertNull(Wagon.parse("42314281/Я")), //неизвестный тип
                () -> assertNull(Wagon.parse("42314281//Г")),
                () -> assertNull(Wagon.parse("42314281-Г")),
                () -> assertNull(Wagon.parse("вагон"))
        );
    }

    @Test
    void descriptionGivesInternalFormat() {
        assertEquals("00000001/Л", new Wagon("00000001", WagonType.PASSENGER).toString());
    }

    @Test
    void wagonsAreEqualWhenNumberAndTypeMatch() {
        Wagon cargo = new Wagon("00000001", WagonType.CARGO);
        assertEquals(cargo, new Wagon("00000001", WagonType.CARGO));
        assertEquals(cargo.hashCode(), new Wagon("00000001", WagonType.CARGO).hashCode());
        assertNotEquals(cargo, new Wagon("00000001", WagonType.EMPTY)); //тот же номер, другой тип
        assertNotEquals(cargo, new Wagon("00000002", WagonType.CARGO));
        assertNotEquals(cargo, null);
    }

    @Test
    void wagonCannotBeCreatedWithoutNumberOrType() {
        assertThrows(NullPointerException.class, () -> new Wagon(null, WagonType.CARGO));
        assertThrows(NullPointerException.class, () -> new Wagon("00000001", null));
    }
}
