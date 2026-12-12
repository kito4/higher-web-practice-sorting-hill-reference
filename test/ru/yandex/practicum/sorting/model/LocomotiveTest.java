package ru.yandex.practicum.sorting.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LocomotiveTest {

    @Test
    void parsesModelAndCapacityOfStationLocomotives() {
        assertLocomotive("ЭВЛ-16", "ЭВЛ", 16);
        assertLocomotive("ЭВЛС-32", "ЭВЛС", 32);
        assertLocomotive("ДЛ-24", "ДЛ", 24);
        assertLocomotive("ТДЛ-64", "ТДЛ", 64);
    }

    @Test
    void modelMayContainDashes() {
        assertLocomotive("2ТЭ-10-115", "2ТЭ-10", 115);
    }

    @Test
    void surroundingSpacesAreIgnored() {
        assertLocomotive("  ЭВЛ - 16 ", "ЭВЛ", 16);
    }

    @Test
    void wrongModelIsRejected() {
        assertAll(
                () -> assertNull(Locomotive.parse(null)),
                () -> assertNull(Locomotive.parse("")),
                () -> assertNull(Locomotive.parse("ЭВЛ")), //нет числа вагонов
                () -> assertNull(Locomotive.parse("-16")), //нет модели
                () -> assertNull(Locomotive.parse("ЭВЛ-")), //нет числа вагонов
                () -> assertNull(Locomotive.parse("ЭВЛ-x")),
                () -> assertNull(Locomotive.parse("ЭВЛ-99999999999")),
                () -> assertNull(Locomotive.parse("ЭВЛ-0")) //не везёт ни одного вагона
        );
    }

    @Test
    void descriptionRestoresModel() {
        for (String model : new String[]{"ЭВЛ-16", "ЭВЛС-32", "ДЛ-24", "ТДЛ-64"}) {
            assertEquals(model, Locomotive.parse(model).toString());
        }
    }

    @Test
    void locomotivesAreEqualWhenModelAndCapacityMatch() {
        Locomotive light = new Locomotive("ЭВЛ", 16);
        assertEquals(light, new Locomotive("ЭВЛ", 16));
        assertEquals(light.hashCode(), new Locomotive("ЭВЛ", 16).hashCode());
        assertNotEquals(light, new Locomotive("ЭВЛ", 32)); //та же модель, другая вместимость
        assertNotEquals(light, new Locomotive("ТДЛ", 16));
        assertNotEquals(light, null);
    }

    @Test
    void locomotiveCannotBeCreatedWithoutModel() {
        assertThrows(NullPointerException.class, () -> new Locomotive(null, 16));
    }

    private static void assertLocomotive(String description, String model, int maxWagons) {
        Locomotive locomotive = Locomotive.parse(description);
        assertNotNull(locomotive, description);
        assertEquals(model, locomotive.getModel());
        assertEquals(maxWagons, locomotive.getMaxWagons());
    }
}
