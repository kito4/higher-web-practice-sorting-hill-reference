package ru.yandex.practicum.sorting.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * формируемый поезд: локомотив и последовательность вагонов.
 * номер поезда — 4 цифры по порядку с начала смены плюс буква типа
 * после того как в состав попал первый вагон, задающий тип ("0104О").
 * пока тип не определён, номер состоит из одних цифр ("0104")
 */
public class Train {

    private final String baseNumber;
    private final List<Wagon> wagons = new ArrayList<>();
    private Locomotive locomotive;
    private Integer path;

    public Train(String baseNumber) {
        this.baseNumber = Objects.requireNonNull(baseNumber, "номер поезда");
    }

    /**
     * @return текущий номер поезда: с буквой типа, если состав уже
     * определяет тип, иначе только цифровой номер
     */
    public String getNumber() {
        WagonType type = resolveType();
        return type == null ? baseNumber : baseNumber + type.getSymbol();
    }

    public String getBaseNumber() {
        return baseNumber;
    }

    /**
     * @return тип поезда по первому вагону, задающему тип;
     * порожние вагоны тип поезда не задают. null, если тип не определён
     */
    public WagonType resolveType() {
        for (Wagon wagon : wagons) {
            if (wagon.getType().isTrainType()) {
                return wagon.getType();
            }
        }
        return null;
    }

    public Locomotive getLocomotive() {
        return locomotive;
    }

    public void setLocomotive(Locomotive locomotive) {
        this.locomotive = locomotive;
    }

    public boolean hasLocomotive() {
        return locomotive != null;
    }

    public List<Wagon> getWagons() {
        return Collections.unmodifiableList(wagons);
    }

    /**
     * добавляет вагон в хвост состава
     * @return true, если вагон добавлен, false, если состав полон
     */
    public boolean addWagon(Wagon wagon) {
        if (wagon == null || isFull()) {
            return false;
        }
        wagons.add(wagon);
        return true;
    }

    /**
     * @return номер главного пути, на котором стоит состав
     */
    public Integer getPath() {
        return path;
    }

    public void setPath(Integer path) {
        this.path = path;
    }

    /**
     * @return вместимость локомотива или null, если локомотива нет
     */
    public Integer getCapacity() {
        return locomotive == null ? null : locomotive.getMaxWagons();
    }

    /**
     * @return true, если в составе уже наибольшее число вагонов для локомотива
     */
    public boolean isFull() {
        return locomotive != null && wagons.size() >= locomotive.getMaxWagons();
    }

    /**
     * @return true, если в составе нет ни локомотива, ни вагонов
     */
    public boolean isEmpty() {
        return locomotive == null && wagons.isEmpty();
    }

    @Override
    public String toString() {
        return "поезд " + getNumber()
                + (locomotive == null ? " без локомотива" : " (" + locomotive + ")")
                + ", вагонов: " + wagons.size()
                + (path == null ? "" : ", путь " + path);
    }
}
