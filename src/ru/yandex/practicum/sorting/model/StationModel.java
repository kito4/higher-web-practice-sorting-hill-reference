package ru.yandex.practicum.sorting.model;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * модель сортировочной станции: главные пути с формируемыми составами
 * и кольцевой путь, на котором ждут своей очереди вагоны, не нашедшие
 * готового состава (вместимость кольцевого пути не ограничена).
 * <p>
 * модель воспроизводит правила распределения, по которым работает горка,
 * поэтому ответы сервиса совпадают с фактическими решениями станции
 */
public class StationModel {

    public static final int DEFAULT_NUMBER_OF_PATHS = 8;

    /**
     * результат приёма вагона
     * @param wagon вагон
     * @param trainNumber номер поезда, в который попал вагон,
     *                    или null, если вагон отправлен на кольцевой путь
     * @param repeated вагон уже ожидал на кольцевом пути и поступил повторно
     */
    public record WagonPlacement(Wagon wagon, String trainNumber, boolean repeated) {

        public boolean isSorted() {
            return trainNumber != null;
        }
    }

    private final int numberOfPaths;
    //номер главного пути -> состав; null — путь подготовлен, поезд ещё не назначен
    private final TreeMap<Integer, Train> paths = new TreeMap<>();
    //кольцевой путь: вагоны в порядке поступления на него
    private final Deque<Wagon> ringPath = new ArrayDeque<>();

    private long trainCounter = 0;
    private int maxRingPathFill = 0;
    //вагоны возвращаются с кольцевого пути на сортировку только после того,
    //как пройдут все впервые поступающие вагоны: повторный приём вагона означает,
    //что новых вагонов больше не будет
    private boolean newWagonsExhausted = false;

    public StationModel() {
        this(DEFAULT_NUMBER_OF_PATHS);
    }

    public StationModel(int numberOfPaths) {
        this.numberOfPaths = Math.max(0, numberOfPaths);
    }

    public int getNumberOfPaths() {
        return numberOfPaths;
    }

    /**
     * начало смены: станция чистая, номера поездов начинаются с 0001
     */
    public void startShift() {
        paths.clear();
        ringPath.clear();
        trainCounter = 0;
        maxRingPathFill = 0;
        newWagonsExhausted = false;
    }

    /**
     * окончание смены: составы с вагонами отправляются, пути освобождаются
     * @return номера поездов, отправленных при закрытии смены
     */
    public List<String> endShift() {
        List<String> sentTrains = new ArrayList<>();
        Iterator<Train> iterator = paths.values().iterator();
        while (iterator.hasNext()) {
            Train train = iterator.next();
            if (train != null && !train.getWagons().isEmpty()) {
                sentTrains.add(train.getNumber());
            }
            iterator.remove();
        }
        return sentTrains;
    }

    //---------- пути ----------

    /**
     * подготовка пути для поезда: занимается свободный путь с наименьшим номером
     * @return номер подготовленного пути или null, если свободных путей нет
     */
    public Integer preparePath() {
        for (int path = 1; path <= numberOfPaths; path++) {
            if (!paths.containsKey(path)) {
                paths.put(path, null);
                return path;
            }
        }
        return null;
    }

    /**
     * назначение главного пути для очередного поезда с присвоением номера:
     * берётся подготовленный путь без поезда, номер идёт по порядку смены
     * @return пара номер пути -> номер поезда или null, если подготовленных путей нет
     */
    public Map.Entry<Integer, String> allocatePathForTrain() {
        Integer preparedPath = null;
        for (Map.Entry<Integer, Train> entry : paths.entrySet()) {
            if (entry.getValue() == null) {
                preparedPath = entry.getKey();
            }
        }
        if (preparedPath == null) {
            return null;
        }
        String trainNumber = String.format("%04d", ++trainCounter);
        Train train = new Train(trainNumber);
        train.setPath(preparedPath);
        paths.put(preparedPath, train);
        return Map.entry(preparedPath, trainNumber);
    }

    /**
     * @return снимок путей: номер пути -> номер поезда (null — путь подготовлен без поезда)
     */
    public Map<Integer, String> getPathAssignments() {
        Map<Integer, String> assignments = new TreeMap<>();
        for (Map.Entry<Integer, Train> entry : paths.entrySet()) {
            Train train = entry.getValue();
            assignments.put(entry.getKey(), train == null ? null : train.getNumber());
        }
        return assignments;
    }

    /**
     * @return состав на главном пути или null, если путь не занят поездом
     */
    public Train getTrainOnPath(Integer path) {
        return paths.get(path);
    }

    public int getTrainCount() {
        int count = 0;
        for (Train train : paths.values()) {
            if (train != null) {
                count++;
            }
        }
        return count;
    }

    //---------- распределитель ----------

    /**
     * приём локомотива в распределитель: по правилам горки локомотив ставится
     * в голову каждому пустому составу, ожидающему тягу, в ответе — номер
     * последнего из них
     * @return номер поезда, к которому прицеплен локомотив, или null, если пустых составов нет
     */
    public String attachLocomotive(Locomotive locomotive) {
        if (locomotive == null) {
            return null;
        }
        String attachedTo = null;
        for (Train train : paths.values()) {
            if (train != null && train.isEmpty()) {
                train.setLocomotive(locomotive);
                attachedTo = train.getNumber();
            }
        }
        return attachedTo;
    }

    /**
     * приём вагона в распределитель и его распределение: вагон направляется
     * в первый по порядку путей совместимый по типу состав с локомотивом
     * и свободным местом либо, если такого нет, на кольцевой путь
     * @return результат приёма или null, если описание вагона пустое
     */
    public WagonPlacement placeWagon(Wagon wagon) {
        if (wagon == null) {
            return null;
        }
        boolean repeated = wagon.equals(ringPath.peekFirst());
        if (repeated) {
            ringPath.pollFirst();
            newWagonsExhausted = true;
        }
        Train train = findTrainFor(wagon);
        if (train == null || !train.addWagon(wagon)) {
            train = null;
            ringPath.addLast(wagon);
            maxRingPathFill = Math.max(maxRingPathFill, ringPath.size());
        }
        return new WagonPlacement(wagon, train == null ? null : train.getNumber(), repeated);
    }

    /**
     * ищет состав, способный принять вагон: на главном пути, с локомотивом,
     * со свободным местом и совместимый по типу
     */
    private Train findTrainFor(Wagon wagon) {
        for (Train train : paths.values()) {
            if (train == null || !train.hasLocomotive() || train.isFull()) {
                continue;
            }
            WagonType trainType = train.resolveType();
            boolean accepted;
            if (trainType == null) {
                //тип поезда ещё не определён: примет любой вагон,
                //а пассажирский — только первым, пока в составе нет вагонов
                accepted = wagon.getType() != WagonType.PASSENGER || train.getWagons().isEmpty();
            } else {
                accepted = trainType.accepts(wagon.getType());
            }
            if (accepted) {
                return train;
            }
        }
        return null;
    }

    /**
     * @return вагоны кольцевого пути в порядке поступления
     */
    public List<Wagon> getRingPath() {
        return Collections.unmodifiableList(new ArrayList<>(ringPath));
    }

    public int getRingPathSize() {
        return ringPath.size();
    }

    /**
     * @return наибольшее число вагонов, одновременно находившихся на кольцевом пути за смену
     */
    public int getMaxRingPathFill() {
        return maxRingPathFill;
    }

    /**
     * @return true, если поступление новых вагонов закончилось и кольцевой путь пуст
     */
    public boolean isWagonFlowOver() {
        return newWagonsExhausted && ringPath.isEmpty();
    }

    //---------- отправка ----------

    /**
     * отправка готового поезда с освобождением пути. пока вагоны поступают,
     * готов только заполненный до вместимости локомотива состав, первый
     * по порядку путей; когда поступление вагонов закончилось, к отправке
     * готов и неполный состав с вагонами. если заполненных составов нет,
     * уходит первый состав с локомотивом и вагонами — так со станции
     * уходят неполные составы в конце смены
     * @return номер отправленного поезда или null, если отправлять нечего
     */
    public String sendReadyTrain() {
        Train ready = findReadyTrain();
        if (ready == null) {
            return null;
        }
        String trainNumber = ready.getNumber();
        paths.remove(ready.getPath());
        return trainNumber;
    }

    /**
     * @return true, если на путях есть состав, который может быть отправлен
     */
    public boolean hasReadyTrain() {
        return findReadyTrain() != null;
    }

    private Train findReadyTrain() {
        Train notFilled = null;
        for (Train train : paths.values()) {
            if (train == null || !train.hasLocomotive() || train.getWagons().isEmpty()) {
                continue;
            }
            if (train.isFull() || isWagonFlowOver()) {
                return train;
            }
            if (notFilled == null) {
                notFilled = train;
            }
        }
        return notFilled;
    }

    @Override
    public String toString() {
        return "пути: " + paths + ", кольцевой путь: " + ringPath.size() + " ваг.";
    }
}
