package ru.yandex.practicum.sorting.model;

import java.util.Objects;

/**
 * вагон с номером из 8 цифр и однобуквенным кодом типа
 */
public class Wagon {

    private static final int NUMBER_LENGTH = 8;

    private final String number;
    private final WagonType type;

    public Wagon(String number, WagonType type) {
        this.number = Objects.requireNonNull(number, "номер вагона");
        this.type = Objects.requireNonNull(type, "тип вагона");
    }

    /**
     * разбирает описание вагона в формате "42314281/Г" или "42314281Г"
     * @return вагон или null, если формат не распознан
     */
    public static Wagon parse(String wagonInfo) {
        if (wagonInfo == null) {
            return null;
        }
        String trimmed = wagonInfo.trim();
        if (trimmed.length() != NUMBER_LENGTH + 1 && trimmed.length() != NUMBER_LENGTH + 2) {
            return null;
        }
        String number = trimmed.substring(0, NUMBER_LENGTH);
        String separator = trimmed.substring(NUMBER_LENGTH, trimmed.length() - 1);
        if (!separator.isEmpty() && !separator.equals("/")) {
            return null;
        }
        if (!number.chars().allMatch(Character::isDigit)) {
            return null;
        }
        WagonType type = WagonType.fromSymbol(trimmed.substring(trimmed.length() - 1));
        return type == null ? null : new Wagon(number, type);
    }

    public String getNumber() {
        return number;
    }

    public WagonType getType() {
        return type;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        Wagon wagon = (Wagon) o;
        return number.equals(wagon.number) && type == wagon.type;
    }

    @Override
    public int hashCode() {
        return Objects.hash(number, type);
    }

    @Override
    public String toString() {
        return number + "/" + type;
    }
}
