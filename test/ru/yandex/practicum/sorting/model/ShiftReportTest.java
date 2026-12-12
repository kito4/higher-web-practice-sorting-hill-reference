package ru.yandex.practicum.sorting.model;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static ru.yandex.practicum.sorting.model.WagonType.CARGO;
import static ru.yandex.practicum.sorting.model.WagonType.DANGEROUS;
import static ru.yandex.practicum.sorting.model.WagonType.EMPTY;
import static ru.yandex.practicum.sorting.model.WagonType.PASSENGER;

class ShiftReportTest {

    @Test
    void reportShowsEveryWagonType() {
        ShiftReport report = cargoAndPassengerReport();
        assertEquals(2, report.getWagons(PASSENGER));
        assertEquals(5, report.getWagons(CARGO));
        assertEquals(0, report.getWagons(DANGEROUS)); //вагонов этого типа не было
        assertEquals(0, report.getWagons(EMPTY));
        assertEquals(WagonType.values().length, report.wagonsByType().size());
        assertEquals(7, report.wagonsTotal());
        assertEquals(6, report.sortedWagons());
        assertEquals(1, report.leftOnRingPath());
        assertEquals(3, report.locomotives());
        assertEquals(2, report.trainsFormed());
        assertEquals(1, report.trainsSent());
        assertEquals(4, report.maxRingPathFill());
    }

    @Test
    void formatShowsAllFiguresOfTheShift() {
        List<String> lines = List.of(cargoAndPassengerReport().format().split("\n"));
        assertEquals(List.of(
                "========== ОТЧЁТ ЗА СМЕНУ ==========",
                "Пропущено вагонов: 7",
                "  Л (пассажирский): 2",
                "  Г (грузовой): 5",
                "  О (опасные грузы): 0",
                "  П (порожний): 0",
                "Распределено по составам: 6, осталось на кольцевом пути: 1",
                "Подано локомотивов: 3",
                "Назначено поездов: 2",
                "Отправлено поездов: 1",
                "Максимальное заполнение кольцевого (буферного) пути: 4",
                "===================================="), lines);
    }

    @Test
    void reportToStringIsItsText() {
        ShiftReport report = cargoAndPassengerReport();
        assertEquals(report.format(), report.toString());
    }

    @Test
    void reportsWithSameFiguresAreEqual() {
        assertEquals(cargoAndPassengerReport(),
                new ShiftReport(new HashMap<>(Map.of(PASSENGER, 2, CARGO, 5)), 7, 6, 1, 3, 2, 1, 4));
        assertNotEquals(cargoAndPassengerReport(),
                new ShiftReport(Map.of(PASSENGER, 2, CARGO, 5), 7, 6, 1, 3, 2, 1, 5));
    }

    @Test
    void reportDoesNotChangeWhenSourceMapChanges() {
        Map<WagonType, Integer> source = new HashMap<>(Map.of(CARGO, 5));
        ShiftReport report = new ShiftReport(source, 5, 5, 0, 1, 1, 1, 2);
        source.put(CARGO, 100);
        assertEquals(5, report.getWagons(CARGO));
        assertThrows(UnsupportedOperationException.class, () -> report.wagonsByType().put(PASSENGER, 1));
    }

    @Test
    void reportCanBeBuiltWithoutAnyWagons() {
        ShiftReport report = new ShiftReport(null, 0, 0, 0, 0, 0, 0, 0);
        assertEquals(0, report.wagonsTotal());
        assertEquals(0, report.getWagons(CARGO));
    }

    private static ShiftReport cargoAndPassengerReport() {
        return new ShiftReport(Map.of(CARGO, 5, PASSENGER, 2), 7, 6, 1, 3, 2, 1, 4);
    }
}
