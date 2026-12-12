package ru.yandex.practicum.sorting.impl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.yandex.practicum.sorting.model.ShiftReport;
import ru.yandex.practicum.sorting.model.WagonType;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SortingReporterImplTest {

    private final ByteArrayOutputStream output = new ByteArrayOutputStream();
    private SortingReporterImpl reporter;

    @BeforeEach
    void setUp() {
        reporter = new SortingReporterImpl(new PrintStream(output, true, StandardCharsets.UTF_8));
        reporter.startShift();
    }

    @Test
    void wagonsAreCountedByTypeOnceEvenWhenTheyReturnFromRingPath() {
        reporter.preparePath();
        assertEquals(Map.of(1, "0001"), reporter.allocatePathForTrain());
        assertEquals("0001", reporter.handleLocomotive("ЭВЛ-16"));
        assertEquals("0001Г", reporter.handleWagon("00000002/Г")); //тип поезда — грузовой
        assertNull(reporter.handleWagon("00000001/Л")); //пассажирскому вагону состава нет
        assertEquals("0001Г", reporter.handleWagon("00000003/П"));
        assertNull(reporter.handleWagon("00000001/Л")); //вагон вернулся с кольцевого пути, но состава всё ещё нет
        assertEquals("0001Г", reporter.handleWagon("00000004/Г"));
        assertEquals(report(1, 2, 0, 1, 3, 1, 1, 1, 0, 1), reporter.getReport());
    }

    @Test
    void wagonIsCountedOnceButSortedLater() {
        assertNull(reporter.handleWagon("00000001/Л")); //ждёт локомотива на кольцевом пути
        reporter.preparePath();
        reporter.allocatePathForTrain();
        reporter.handleLocomotive("ЭВЛ-16");
        assertEquals("0001Л", reporter.handleWagon("00000001/Л")); //тот же вагон вернулся и попал в состав
        assertEquals(report(1, 0, 0, 0, 1, 0, 1, 1, 0, 1), reporter.getReport());
    }

    @Test
    void wagonsLeftOnRingPathAreNotCountedAsSorted() {
        reporter.handleWagon("00000001/Г");
        reporter.handleWagon("00000002/О");
        assertEquals(report(0, 1, 1, 0, 0, 2, 0, 0, 0, 2), reporter.getReport());
    }

    @Test
    void trainsAndLocomotivesAreCounted() {
        reporter.preparePath();
        reporter.preparePath();
        assertEquals(Map.of(2, "0001"), reporter.allocatePathForTrain());
        assertEquals(Map.of(1, "0002"), reporter.allocatePathForTrain());
        assertEquals(Map.of(), reporter.allocatePathForTrain()); //мест нет — поезд не назначен
        assertEquals("0001", reporter.handleLocomotive("ТДЛ-64"));
        assertNull(reporter.handleLocomotive("ЭВЛ-16")); //пустых составов нет
        assertEquals(report(0, 0, 0, 0, 0, 0, 1, 2, 0, 0), reporter.getReport());
    }

    @Test
    void sentTrainsAreCounted() {
        reporter.preparePath();
        reporter.allocatePathForTrain(); //путь 1 — поезд 0001
        reporter.handleLocomotive("ТЭ-2");
        assertNull(reporter.sendTrain()); //отправлять нечего
        reporter.handleWagon("00000001/Г");
        reporter.handleWagon("00000002/Г");
        assertEquals("0001Г", reporter.sendTrain());
        assertEquals(report(0, 2, 0, 0, 2, 0, 1, 1, 1, 0), reporter.getReport());
    }

    @Test
    void maxRingPathFillStaysInReportAfterRingPathIsEmpty() {
        reporter.handleWagon("00000001/Г");
        reporter.handleWagon("00000002/Г");
        reporter.handleWagon("00000003/Г");
        reporter.preparePath();
        reporter.allocatePathForTrain();
        reporter.handleLocomotive("ЭВЛ-16");
        assertEquals("0001Г", reporter.handleWagon("00000001/Г")); //первый вагон вернулся с кольцевого пути
        assertEquals(report(0, 3, 0, 0, 1, 2, 1, 1, 0, 3), reporter.getReport());
    }

    @Test
    void endShiftPrintsReportAndCountsTrainsSentAtShiftClose() {
        reporter.preparePath();
        reporter.allocatePathForTrain();
        reporter.handleLocomotive("ЭВЛ-16");
        reporter.handleWagon("00000001/Г");
        assertEquals(0, reporter.getReport().trainsSent()); //состав не отправлен
        reporter.endShift();
        assertEquals(report(0, 1, 0, 0, 1, 0, 1, 1, 1, 0), reporter.getReport()); //неполный состав отправлен при закрытии смены
        String printed = output.toString(StandardCharsets.UTF_8);
        assertTrue(printed.contains("========== ОТЧЁТ ЗА СМЕНУ =========="));
        assertTrue(printed.contains("Пропущено вагонов: 1"));
        assertTrue(printed.contains("Г (грузовой): 1"));
        assertTrue(printed.contains("Отправлено поездов: 1"));
        assertTrue(printed.contains("Максимальное заполнение кольцевого (буферного) пути: 0"));
    }

    @Test
    void newShiftResetsStatistics() {
        reporter.handleWagon("00000001/Г");
        reporter.preparePath();
        reporter.allocatePathForTrain();
        reporter.handleLocomotive("ЭВЛ-16");
        assertEquals("0001Г", reporter.handleWagon("00000001/Г"));
        reporter.startShift();
        assertEquals(report(0, 0, 0, 0, 0, 0, 0, 0, 0, 0), reporter.getReport());
        reporter.preparePath();
        assertEquals(Map.of(1, "0001"), reporter.allocatePathForTrain()); //номера начинаются заново
    }

    @Test
    void wrongMessagesDoNotBreakStatistics() {
        assertNull(reporter.handleWagon("мусор"));
        assertNull(reporter.handleWagon(null));
        assertNull(reporter.handleLocomotive("ЭВЛ"));
        assertNull(reporter.handleLocomotive(null));
        assertEquals(report(0, 0, 0, 0, 0, 0, 0, 0, 0, 0), reporter.getReport());
    }

    @Test
    void reportIsPrintedToSystemOutByDefault() {
        PrintStream originalOut = System.out;
        ByteArrayOutputStream systemOut = new ByteArrayOutputStream();
        System.setOut(new PrintStream(systemOut, true, StandardCharsets.UTF_8));
        try {
            new SortingReporterImpl().endShift();
        } finally {
            System.setOut(originalOut);
        }
        assertTrue(systemOut.toString(StandardCharsets.UTF_8).contains("ОТЧЁТ ЗА СМЕНУ"));
    }

    private static ShiftReport report(int passenger, int cargo, int dangerous, int empty, int sorted,
                                      int leftOnRingPath, int locomotives, int trainsFormed, int trainsSent,
                                      int maxRingPathFill) {
        Map<WagonType, Integer> wagonsByType = new EnumMap<>(WagonType.class);
        wagonsByType.put(WagonType.PASSENGER, passenger);
        wagonsByType.put(WagonType.CARGO, cargo);
        wagonsByType.put(WagonType.DANGEROUS, dangerous);
        wagonsByType.put(WagonType.EMPTY, empty);
        return new ShiftReport(wagonsByType, passenger + cargo + dangerous + empty, sorted, leftOnRingPath,
                locomotives, trainsFormed, trainsSent, maxRingPathFill);
    }
}
