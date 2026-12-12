package ru.yandex.practicum.sorting.model;

/**
 * тип вагона, он же тип поезда. кодируется одной буквой в конце номера
 * вагона или номера поезда: Л — пассажирский, Г — грузовой,
 * О — опасные грузы, П — порожний (пустой).
 * новые типы добавляются сюда, правила приёма вагонов описаны в {@link #accepts(WagonType)}
 */
public enum WagonType {
    PASSENGER("Л", "пассажирский", true),
    CARGO("Г", "грузовой", true),
    DANGEROUS("О", "опасные грузы", true),
    EMPTY("П", "порожний", false);

    private final String symbol;
    private final String description;
    //задаёт ли вагон этого типа тип поезда
    private final boolean trainType;

    WagonType(String symbol, String description, boolean trainType) {
        this.symbol = symbol;
        this.description = description;
        this.trainType = trainType;
    }

    public String getSymbol() {
        return symbol;
    }

    public String getDescription() {
        return description;
    }

    /**
     * @return true, если вагон этого типа задаёт тип поезда
     */
    public boolean isTrainType() {
        return trainType;
    }

    /**
     * распознаёт тип по односимвольному коду
     * @return тип или null, если код неизвестен
     */
    public static WagonType fromSymbol(String symbol) {
        for (WagonType type : values()) {
            if (type.symbol.equals(symbol)) {
                return type;
            }
        }
        return null;
    }

    /**
     * определяет, принимает ли поезд данного типа вагон указанного типа:
     * пассажирский состав — только пассажирские вагоны, грузовой состав
     * и состав с опасными грузами — свои вагоны и порожние
     */
    public boolean accepts(WagonType wagonType) {
        return switch (this) {
            case PASSENGER -> wagonType == PASSENGER;
            case CARGO, DANGEROUS -> wagonType == this || !wagonType.isTrainType();
            case EMPTY -> false; //порожний вагон типом поезда не бывает
        };
    }

    @Override
    public String toString() {
        return symbol;
    }
}
