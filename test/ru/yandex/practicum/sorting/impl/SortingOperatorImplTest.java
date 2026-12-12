package ru.yandex.practicum.sorting.impl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.yandex.practicum.sorting.SortingHandler;
import ru.yandex.practicum.sorting.model.StationModel;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SortingOperatorImplTest {

    private SortingOperatorImpl operator;

    @BeforeEach
    void setUp() {
        operator = new SortingOperatorImpl(2);
        operator.startShift();
    }

    @Test
    void trainIsFormedAndSentByCommandCycle() {
        assertEquals(Integer.valueOf(1), operator.preparePath());
        assertEquals(Map.of(1, "0001"), operator.allocatePathForTrain());
        assertEquals("0001", operator.handleLocomotive("ЭВЛ-16"));
        assertEquals("0001Г", operator.handleWagon("42314281/Г"));
        for (int number = 2; number <= 16; number++) {
            assertEquals("0001Г", operator.handleWagon(String.format("%08d/Г", number)));
        }
        assertEquals("0001Г", operator.sendTrain());
        assertEquals(Integer.valueOf(1), operator.preparePath()); //путь освободился
    }

    @Test
    void humanMessageFormatsAreAccepted() {
        operator.preparePath();
        operator.allocatePathForTrain();
        assertEquals("0001", operator.handleLocomotive(" ЭВЛ-16 "));
        assertEquals("0001О", operator.handleWagon("42314281О"));
    }

    @Test
    void wagonsWithoutTrainWaitOnRingPath() {
        assertNull(operator.handleWagon("42314281Г"));
        assertNull(operator.handleWagon("42314282Л"));
        assertEquals(2, operator.getStation().getRingPathSize());
    }

    @Test
    void impossibleOperationsGiveEmptyResult() {
        assertEquals(Integer.valueOf(1), operator.preparePath());
        assertEquals(Integer.valueOf(2), operator.preparePath());
        assertNull(operator.preparePath()); //свободных путей нет
        assertEquals(Map.of(2, "0001"), operator.allocatePathForTrain());
        assertEquals(Map.of(1, "0002"), operator.allocatePathForTrain());
        assertEquals(Map.of(), operator.allocatePathForTrain()); //подготовленных путей нет
        assertEquals("0001", operator.handleLocomotive("ЭВЛ-16")); //встал во главу обоих пустых составов
        assertNull(operator.handleLocomotive("ЭВЛ-16")); //пустых составов нет
        assertNull(operator.sendTrain()); //готовых составов нет
    }

    @Test
    void wrongMessagesDoNotBreakTheService() {
        assertAll(
                () -> assertNull(operator.handleWagon(null)),
                () -> assertNull(operator.handleWagon("")),
                () -> assertNull(operator.handleWagon("не вагон")),
                () -> assertNull(operator.handleWagon("42314281")),
                () -> assertNull(operator.handleWagon("42314281/Я")),
                () -> assertNull(operator.handleLocomotive(null)),
                () -> assertNull(operator.handleLocomotive("")),
                () -> assertNull(operator.handleLocomotive("локомотив")),
                () -> assertNull(operator.handleLocomotive("ЭВЛ")),
                () -> assertNull(operator.handleLocomotive("ЭВЛ-ноль"))
        );
        assertEquals(0, operator.getStation().getRingPathSize()); //мусор не попадает на кольцевой путь
        assertTrue(operator.getStation().getPathAssignments().isEmpty());
    }

    @Test
    void callsInAnyOrderDoNotBreakTheService() {
        SortingHandler fresh = new SortingOperatorImpl();
        assertDoesNotThrow(() -> {
            fresh.endShift();
            fresh.sendTrain();
            fresh.handleWagon("42314281Г");
            fresh.handleLocomotive("ЭВЛ-16");
            fresh.allocatePathForTrain();
            fresh.preparePath();
            fresh.startShift();
            fresh.startShift();
            fresh.endShift();
            fresh.endShift();
            fresh.init(null);
        });
    }

    @Test
    void numberOfPathsIsConfigurable() {
        SortingHandler small = new SortingOperatorImpl(3);
        int preparedForSmall = countPreparedPaths(small);
        assertEquals(3, preparedForSmall);
        assertEquals(StationModel.DEFAULT_NUMBER_OF_PATHS, countPreparedPaths(new SortingOperatorImpl()));
    }

    private static int countPreparedPaths(SortingHandler handler) {
        int prepared = 0;
        while (handler.preparePath() != null) {
            assertTrue(++prepared <= StationModel.DEFAULT_NUMBER_OF_PATHS, "пути не заканчиваются");
        }
        return prepared;
    }
}
