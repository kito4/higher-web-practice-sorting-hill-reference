package ru.yandex.practicum.sorting.impl;

import ru.yandex.practicum.SortingHill;
import ru.yandex.practicum.sorting.SortingHandler;
import ru.yandex.practicum.sorting.model.Locomotive;
import ru.yandex.practicum.sorting.model.ShiftReport;
import ru.yandex.practicum.sorting.model.StationModel;
import ru.yandex.practicum.sorting.model.Wagon;
import ru.yandex.practicum.sorting.model.WagonType;

import java.io.PrintStream;
import java.util.EnumMap;
import java.util.Map;

/**
 * отчётный обработчик: наблюдает за командами дежурного через собственную
 * копию модели станции и ведёт статистику смены. по окончании смены
 * печатает отчёт о выполненной работе; текущий отчёт доступен по требованию
 * через {@link #getReport()}
 */
public class SortingReporterImpl implements SortingHandler {

    private final PrintStream out;
    private StationModel station = new StationModel();

    private final Map<WagonType, Integer> wagonsByType = new EnumMap<>(WagonType.class);
    private int wagonsTotal;
    private int sortedWagons;
    private int locomotives;
    private int trainsFormed;
    private int trainsSent;

    public SortingReporterImpl() {
        this(System.out);
    }

    /**
     * @param out поток, в который печатается отчёт за смену
     */
    public SortingReporterImpl(PrintStream out) {
        this.out = out == null ? System.out : out;
    }

    @Override
    public void init(SortingHill sortingHill) {
        if (sortingHill != null) {
            station = new StationModel(sortingHill.getNumberOfPaths());
        }
    }

    @Override
    public String handleWagon(String wagonInfo) {
        Wagon wagon = Wagon.parse(wagonInfo);
        if (wagon == null) {
            return null;
        }
        StationModel.WagonPlacement placement = station.placeWagon(wagon);
        if (!placement.repeated()) {
            //повторный приём вагона с кольцевого пути уже учтён при первом поступлении
            wagonsTotal++;
            wagonsByType.merge(wagon.getType(), 1, Integer::sum);
        }
        if (placement.isSorted()) {
            sortedWagons++;
        }
        return placement.trainNumber();
    }

    @Override
    public String handleLocomotive(String loco) {
        Locomotive locomotive = Locomotive.parse(loco);
        if (locomotive == null) {
            return null;
        }
        String trainNumber = station.attachLocomotive(locomotive);
        if (trainNumber != null) {
            locomotives++;
        }
        return trainNumber;
    }

    @Override
    public Integer preparePath() {
        return station.preparePath();
    }

    @Override
    public Map<Integer, String> allocatePathForTrain() {
        Map.Entry<Integer, String> allocated = station.allocatePathForTrain();
        if (allocated == null) {
            return Map.of();
        }
        trainsFormed++;
        return Map.of(allocated.getKey(), allocated.getValue());
    }

    @Override
    public String sendTrain() {
        String trainNumber = station.sendReadyTrain();
        if (trainNumber != null) {
            trainsSent++;
        }
        return trainNumber;
    }

    @Override
    public void startShift() {
        station.startShift();
        wagonsByType.clear();
        wagonsTotal = 0;
        sortedWagons = 0;
        locomotives = 0;
        trainsFormed = 0;
        trainsSent = 0;
    }

    @Override
    public void endShift() {
        trainsSent += station.endShift().size(); //составы, отправленные при закрытии смены
        out.println(getReport().format());
    }

    /**
     * @return отчёт о работе за смену на текущий момент
     */
    public ShiftReport getReport() {
        return new ShiftReport(wagonsByType, wagonsTotal, sortedWagons, station.getRingPathSize(),
                locomotives, trainsFormed, trainsSent, station.getMaxRingPathFill());
    }

    /**
     * @return копия модели станции, по которой ведётся статистика
     */
    public StationModel getStation() {
        return station;
    }
}
