package ru.yandex.practicum.sorting.model;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/**
 * отчёт о выполненной работе за смену
 * @param wagonsByType пропущено вагонов по типам (каждый вагон считается один раз)
 * @param wagonsTotal пропущено вагонов всего
 * @param sortedWagons вагонов распределено в составы
 * @param leftOnRingPath вагонов осталось на кольцевом пути к концу смены
 * @param locomotives подано локомотивов
 * @param trainsFormed назначено поездов
 * @param trainsSent отправлено поездов
 * @param maxRingPathFill наибольшее заполнение кольцевого (буферного) пути
 */
public record ShiftReport(Map<WagonType, Integer> wagonsByType, int wagonsTotal, int sortedWagons,
                          int leftOnRingPath, int locomotives, int trainsFormed, int trainsSent,
                          int maxRingPathFill) {

    public ShiftReport {
        Map<WagonType, Integer> allTypes = new EnumMap<>(WagonType.class);
        for (WagonType type : WagonType.values()) {
            allTypes.put(type, wagonsByType == null ? 0 : wagonsByType.getOrDefault(type, 0));
        }
        wagonsByType = Collections.unmodifiableMap(allTypes);
    }

    public int getWagons(WagonType type) {
        return wagonsByType.getOrDefault(type, 0);
    }

    /**
     * @return отчёт в виде текста для печати
     */
    public String format() {
        StringBuilder text = new StringBuilder();
        text.append("========== ОТЧЁТ ЗА СМЕНУ ==========\n");
        text.append("Пропущено вагонов: ").append(wagonsTotal).append('\n');
        for (WagonType type : WagonType.values()) {
            text.append(String.format("  %s (%s): %d%n", type, type.getDescription(), getWagons(type)));
        }
        text.append("Распределено по составам: ").append(sortedWagons)
                .append(", осталось на кольцевом пути: ").append(leftOnRingPath).append('\n');
        text.append("Подано локомотивов: ").append(locomotives).append('\n');
        text.append("Назначено поездов: ").append(trainsFormed).append('\n');
        text.append("Отправлено поездов: ").append(trainsSent).append('\n');
        text.append("Максимальное заполнение кольцевого (буферного) пути: ")
                .append(maxRingPathFill).append('\n');
        text.append("====================================");
        return text.toString();
    }

    @Override
    public String toString() {
        return format();
    }
}
