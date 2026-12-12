package ru.yandex.practicum.sorting.impl;

import ru.yandex.practicum.SortingHill;
import ru.yandex.practicum.sorting.SortingHandler;
import ru.yandex.practicum.sorting.model.Locomotive;
import ru.yandex.practicum.sorting.model.StationModel;
import ru.yandex.practicum.sorting.model.Wagon;

import java.util.Map;

/**
 * оператор сортировочной станции: обрабатывает команды дежурного, ведёт
 * модель станции и возвращает результаты операций. невозможная операция
 * не прерывает работу станции — метод возвращает пустой результат
 */
public class SortingOperatorImpl implements SortingHandler {

    private StationModel station;

    public SortingOperatorImpl() {
        this(StationModel.DEFAULT_NUMBER_OF_PATHS);
    }

    /**
     * @param numberOfPaths число главных путей на станции
     */
    public SortingOperatorImpl(int numberOfPaths) {
        this.station = new StationModel(numberOfPaths);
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
        return placement.trainNumber();
    }

    @Override
    public String handleLocomotive(String loco) {
        Locomotive locomotive = Locomotive.parse(loco);
        return locomotive == null ? null : station.attachLocomotive(locomotive);
    }

    @Override
    public Integer preparePath() {
        return station.preparePath();
    }

    @Override
    public Map<Integer, String> allocatePathForTrain() {
        Map.Entry<Integer, String> allocated = station.allocatePathForTrain();
        return allocated == null ? Map.of() : Map.of(allocated.getKey(), allocated.getValue());
    }

    @Override
    public String sendTrain() {
        return station.sendReadyTrain();
    }

    @Override
    public void startShift() {
        station.startShift();
    }

    @Override
    public void endShift() {
        station.endShift();
    }

    /**
     * @return модель станции со всеми составами и кольцевым путём
     */
    public StationModel getStation() {
        return station;
    }
}
