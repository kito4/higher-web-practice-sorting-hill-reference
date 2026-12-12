package ru.yandex.practicum.sorting.model;

import java.util.Objects;

/**
 * локомотив, модель которого кодирует наибольшее число вагонов в составе,
 * например "ЭВЛ-16" — электровоз лёгкий на 16 вагонов
 */
public class Locomotive {

    private final String model;
    private final int maxWagons;

    public Locomotive(String model, int maxWagons) {
        this.model = Objects.requireNonNull(model, "модель локомотива");
        this.maxWagons = maxWagons;
    }

    /**
     * разбирает модель локомотива формата "МОДЕЛЬ-ЧислоВагоновМакс"
     * @return локомотив или null, если формат не распознан
     */
    public static Locomotive parse(String locoInfo) {
        if (locoInfo == null) {
            return null;
        }
        String trimmed = locoInfo.trim();
        int dash = trimmed.lastIndexOf('-');
        if (dash <= 0 || dash == trimmed.length() - 1) {
            return null;
        }
        int maxWagons;
        try {
            maxWagons = Integer.parseInt(trimmed.substring(dash + 1).trim());
        } catch (NumberFormatException e) {
            return null;
        }
        if (maxWagons <= 0) {
            return null;
        }
        return new Locomotive(trimmed.substring(0, dash).trim(), maxWagons);
    }

    public String getModel() {
        return model;
    }

    /**
     * @return наибольшее число вагонов, которое локомотив может везти
     */
    public int getMaxWagons() {
        return maxWagons;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        Locomotive that = (Locomotive) o;
        return maxWagons == that.maxWagons && model.equals(that.model);
    }

    @Override
    public int hashCode() {
        return Objects.hash(model, maxWagons);
    }

    @Override
    public String toString() {
        return model + "-" + maxWagons;
    }
}
