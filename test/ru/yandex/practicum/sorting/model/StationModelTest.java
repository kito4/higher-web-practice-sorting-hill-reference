package ru.yandex.practicum.sorting.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static ru.yandex.practicum.sorting.model.WagonType.CARGO;
import static ru.yandex.practicum.sorting.model.WagonType.DANGEROUS;
import static ru.yandex.practicum.sorting.model.WagonType.EMPTY;
import static ru.yandex.practicum.sorting.model.WagonType.PASSENGER;

class StationModelTest {

    private StationModel station;

    @BeforeEach
    void setUp() {
        station = new StationModel(3);
        station.startShift();
    }

    @Test
    void pathIsPreparedOnLowestFreeNumber() {
        assertEquals(Integer.valueOf(1), station.preparePath());
        assertEquals(Integer.valueOf(2), station.preparePath());
        assertEquals(Integer.valueOf(3), station.preparePath());
        assertNull(station.preparePath()); //все пути заняты
        assertEquals(Set.of(1, 2, 3), station.getPathAssignments().keySet());
        assertEquals(0, station.getTrainCount()); //подготовленный путь — это ещё не поезд
    }

    @Test
    void trainGetsNextNumberOfShiftAndLastPreparedPath() {
        station.preparePath();
        station.preparePath();
        assertEquals(Map.of(2, "0001"), asMap(station.allocatePathForTrain()));
        assertEquals(Map.of(1, "0002"), asMap(station.allocatePathForTrain()));
        assertNull(station.allocatePathForTrain()); //подготовленных путей больше нет
        assertEquals(2, station.getTrainCount());
    }

    @Test
    void freedPathIsPreparedAgainAndNumbersContinue() {
        trainWithLocomotive("ТЭ-2");
        station.placeWagon(wagon(1, CARGO));
        station.placeWagon(wagon(2, CARGO));
        assertEquals("0001Г", station.sendReadyTrain());
        assertEquals(Integer.valueOf(1), station.preparePath());
        assertEquals(Map.of(1, "0002"), asMap(station.allocatePathForTrain()));
    }

    @Test
    void wagonGoesToRingPathWhenNoTrainCanTakeIt() {
        StationModel.WagonPlacement placement = station.placeWagon(wagon(1, CARGO));
        assertNull(placement.trainNumber());
        assertFalse(placement.isSorted());
        assertFalse(placement.repeated());
        assertEquals(List.of(wagon(1, CARGO)), station.getRingPath());
        assertEquals(1, station.getRingPathSize());
        assertEquals(1, station.getMaxRingPathFill());
    }

    @Test
    void wagonIsAddedToTrainWithLocomotiveAndSetsItsType() {
        trainWithLocomotive("ЭВЛ-16");
        StationModel.WagonPlacement placement = station.placeWagon(wagon(1, CARGO));
        assertEquals("0001Г", placement.trainNumber());
        assertTrue(placement.isSorted());
        assertEquals(0, station.getRingPathSize());
        Train train = station.getTrainOnPath(1);
        assertEquals("0001Г", train.getNumber());
        assertEquals(List.of(wagon(1, CARGO)), train.getWagons());
    }

    @Test
    void wagonWaitsOnRingPathUntilItsTrainGetsLocomotive() {
        station.preparePath();
        station.allocatePathForTrain(); //поезд 0001 без локомотива
        assertNull(station.placeWagon(wagon(1, CARGO)).trainNumber());
        assertEquals(1, station.getRingPathSize());
        station.attachLocomotive(Locomotive.parse("ЭВЛ-16"));
        StationModel.WagonPlacement placement = station.placeWagon(wagon(1, CARGO)); //вагон повторно прибыл на сортировку
        assertTrue(placement.repeated());
        assertEquals("0001Г", placement.trainNumber());
        assertEquals(0, station.getRingPathSize());
    }

    @Test
    void wagonIsTakenByFirstSuitableTrainByPathOrder() {
        trainWithLocomotive("ЭВЛ-16"); //путь 1
        assertEquals("0001Г", station.placeWagon(wagon(1, CARGO)).trainNumber());
        trainWithLocomotive("ЭВЛ-16"); //путь 2
        assertEquals("0002О", station.placeWagon(wagon(2, DANGEROUS)).trainNumber()); //грузовой опасный не принимает
        assertNull(station.placeWagon(wagon(3, PASSENGER)).trainNumber()); //пассажирскому вагону состава нет
        trainWithLocomotive("ЭВЛ-16"); //путь 3
        assertEquals("0003Л", station.placeWagon(wagon(3, PASSENGER)).trainNumber());
        assertEquals("0001Г", station.placeWagon(wagon(4, EMPTY)).trainNumber()); //порожний — в первый подходящий
        assertEquals("0001Г", station.placeWagon(wagon(5, CARGO)).trainNumber());
        assertEquals(0, station.getRingPathSize());
    }

    @Test
    void passengerWagonsGoOnlyToPassengerTrains() {
        trainWithLocomotive("ЭВЛ-16"); //путь 1
        assertEquals("0001Г", station.placeWagon(wagon(1, CARGO)).trainNumber()); //тип поезда — грузовой
        assertNull(station.placeWagon(wagon(2, PASSENGER)).trainNumber());
        trainWithLocomotive("ЭВЛ-16"); //путь 2
        assertEquals("0002Л", station.placeWagon(wagon(2, PASSENGER)).trainNumber()); //вернулся с кольцевого пути
        assertEquals("0002Л", station.placeWagon(wagon(3, PASSENGER)).trainNumber());
        assertEquals("0001Г", station.placeWagon(wagon(4, EMPTY)).trainNumber());
        assertEquals(0, station.getRingPathSize());
    }

    @Test
    void dangerousWagonsDoNotMixWithCargo() {
        trainWithLocomotive("ЭВЛ-16"); //путь 1
        assertEquals("0001Г", station.placeWagon(wagon(1, CARGO)).trainNumber());
        assertNull(station.placeWagon(wagon(2, DANGEROUS)).trainNumber());
        trainWithLocomotive("ЭВЛ-16"); //путь 2
        assertEquals("0002О", station.placeWagon(wagon(2, DANGEROUS)).trainNumber());
        assertEquals("0001Г", station.placeWagon(wagon(3, CARGO)).trainNumber());
        assertEquals("0001Г", station.placeWagon(wagon(4, EMPTY)).trainNumber());
        assertEquals("0001Г", station.placeWagon(wagon(5, EMPTY)).trainNumber()); //порожние — в первый подходящий
        assertEquals(0, station.getRingPathSize());
    }

    @Test
    void untypedTrainTakesAnyWagonButPassengerOnlyFirst() {
        trainWithLocomotive("ЭВЛ-16");
        assertEquals("0001", station.placeWagon(wagon(1, EMPTY)).trainNumber()); //порожний не задаёт тип
        assertEquals("0001", station.placeWagon(wagon(2, EMPTY)).trainNumber());
        assertNull(station.placeWagon(wagon(3, PASSENGER)).trainNumber()); //пассажирский — только в пустой поезд
        assertEquals("0001Г", station.placeWagon(wagon(4, CARGO)).trainNumber()); //тип задаёт грузовой вагон
        assertEquals("0001Г", station.placeWagon(wagon(5, EMPTY)).trainNumber());
        assertEquals(List.of(wagon(3, PASSENGER)), station.getRingPath());
    }

    @Test
    void passengerWagonCanBeFirstWagonOfUntypedTrain() {
        trainWithLocomotive("ЭВЛ-16");
        assertEquals("0001Л", station.placeWagon(wagon(1, PASSENGER)).trainNumber());
        assertEquals("0001Л", station.placeWagon(wagon(2, PASSENGER)).trainNumber());
        assertNull(station.placeWagon(wagon(3, CARGO)).trainNumber()); //пассажирский состав других не принимает
        assertNull(station.placeWagon(wagon(4, EMPTY)).trainNumber());
    }

    @Test
    void ringPathKeepsWagonsInArrivalOrderAndTracksMaxFill() {
        station.placeWagon(wagon(1, CARGO));
        station.placeWagon(wagon(2, PASSENGER));
        station.placeWagon(wagon(3, DANGEROUS));
        assertEquals(List.of(wagon(1, CARGO), wagon(2, PASSENGER), wagon(3, DANGEROUS)), station.getRingPath());
        assertEquals(3, station.getMaxRingPathFill());
        trainWithLocomotive("ЭВЛ-16");
        assertEquals("0001Г", station.placeWagon(wagon(1, CARGO)).trainNumber()); //первый в очереди вернулся на сортировку
        assertEquals(List.of(wagon(2, PASSENGER), wagon(3, DANGEROUS)), station.getRingPath());
        assertEquals(2, station.getRingPathSize());
        assertEquals(3, station.getMaxRingPathFill()); //наибольшее заполнение за смену сохраняется
    }

    @Test
    void fullTrainDoesNotTakeWagons() {
        trainWithLocomotive("ТЭ-2");
        assertEquals("0001Г", station.placeWagon(wagon(1, CARGO)).trainNumber());
        assertEquals("0001Г", station.placeWagon(wagon(2, CARGO)).trainNumber());
        assertNull(station.placeWagon(wagon(3, CARGO)).trainNumber()); //мест нет — на кольцевой путь
        assertEquals(List.of(wagon(3, CARGO)), station.getRingPath());
    }

    @Test
    void locomotiveIsAttachedToEveryTrainWaitingForIt() {
        station.preparePath();
        station.preparePath();
        station.allocatePathForTrain(); //0001 — путь 2
        station.allocatePathForTrain(); //0002 — путь 1
        assertEquals("0001", station.attachLocomotive(Locomotive.parse("ЭВЛ-16")));
        assertEquals("ЭВЛ-16", station.getTrainOnPath(1).getLocomotive().toString());
        assertEquals("ЭВЛ-16", station.getTrainOnPath(2).getLocomotive().toString());
        assertNull(station.attachLocomotive(Locomotive.parse("ЭВЛ-16"))); //пустых составов нет
        assertNull(station.attachLocomotive(null));
    }

    @Test
    void fullTrainIsSentBeforeNotFilledOnes() {
        trainWithLocomotive("ЭВЛ-16"); //путь 1 — останется неполным
        station.placeWagon(wagon(1, CARGO));
        trainWithLocomotive("ТЭ-2"); //путь 2 — будет заполнен
        station.placeWagon(wagon(2, DANGEROUS));
        station.placeWagon(wagon(3, DANGEROUS));
        assertTrue(station.hasReadyTrain());
        assertEquals("0002О", station.sendReadyTrain()); //уходит заполненный, хотя его путь больше
        assertEquals("0001Г", station.sendReadyTrain()); //заполненных не осталось — уходит неполный
        assertNull(station.getTrainOnPath(1)); //пути освобождены
        assertNull(station.getTrainOnPath(2));
        assertNull(station.sendReadyTrain());
    }

    @Test
    void nothingIsSentWithoutWagons() {
        trainWithLocomotive("ЭВЛ-16"); //состав с одним локомотивом
        station.preparePath();
        station.allocatePathForTrain(); //состав без локомотива
        assertFalse(station.hasReadyTrain());
        assertNull(station.sendReadyTrain());
    }

    @Test
    void readyTrainsAreSentByPathOrder() {
        trainWithLocomotive("ТЭ-2"); //путь 1
        station.placeWagon(wagon(1, CARGO));
        station.placeWagon(wagon(2, CARGO));
        trainWithLocomotive("ТЭ-2"); //путь 2
        station.placeWagon(wagon(3, DANGEROUS));
        station.placeWagon(wagon(4, DANGEROUS));
        assertEquals("0001Г", station.sendReadyTrain());
        assertEquals("0002О", station.sendReadyTrain());
        assertNull(station.sendReadyTrain());
    }

    @Test
    void notFilledTrainsAreSentByPathOrderWhenNoMoreWagonsArrive() {
        trainWithLocomotive("ТЭ-2"); //путь 1
        station.placeWagon(wagon(1, CARGO));
        station.placeWagon(wagon(2, CARGO)); //состав 0001Г заполнен
        trainWithLocomotive("ЭВЛ-16"); //путь 2
        station.placeWagon(wagon(3, DANGEROUS)); //состав 0002О останется неполным
        assertEquals("0001Г", station.sendReadyTrain()); //вагоны ещё идут — уходит только заполненный
        assertNull(station.placeWagon(wagon(4, PASSENGER)).trainNumber()); //пассажирскому вагону состава нет
        assertFalse(station.isWagonFlowOver());
        trainWithLocomotive("ЭВЛ-16"); //путь 1 — освобождён после отправки
        assertEquals("0003Л", station.placeWagon(wagon(4, PASSENGER)).trainNumber()); //очередь пошла по второму кругу
        assertTrue(station.isWagonFlowOver()); //новых вагонов больше нет
        assertEquals("0003Л", station.sendReadyTrain()); //уходят и неполные составы, по порядку путей
        assertEquals("0002О", station.sendReadyTrain());
        assertNull(station.sendReadyTrain());
    }

    @Test
    void shiftEndSendsTrainsWithWagonsAndDropsEmptyOnes() {
        trainWithLocomotive("ЭВЛ-16"); //путь 1
        station.placeWagon(wagon(1, CARGO));
        station.preparePath();
        station.allocatePathForTrain(); //путь 2 — пустой состав
        station.preparePath(); //путь 3 — без поезда
        assertEquals(List.of("0001Г"), station.endShift());
        assertTrue(station.getPathAssignments().isEmpty());
        assertEquals(0, station.getTrainCount());
    }

    @Test
    void newShiftStartsFromCleanStation() {
        trainWithLocomotive("ЭВЛ-16");
        station.placeWagon(wagon(1, CARGO));
        assertNull(station.placeWagon(wagon(2, PASSENGER)).trainNumber());
        station.startShift();
        assertTrue(station.getPathAssignments().isEmpty());
        assertEquals(0, station.getRingPathSize());
        assertEquals(0, station.getMaxRingPathFill());
        assertFalse(station.isWagonFlowOver());
        station.preparePath();
        assertEquals(Map.of(1, "0001"), asMap(station.allocatePathForTrain())); //номера начинаются заново
    }

    @Test
    void stationWithoutPathsKeepsEverythingOnRingPath() {
        StationModel empty = new StationModel(0);
        empty.startShift();
        assertNull(empty.preparePath());
        assertNull(empty.allocatePathForTrain());
        assertNull(empty.attachLocomotive(Locomotive.parse("ЭВЛ-16")));
        assertNull(empty.placeWagon(wagon(1, CARGO)).trainNumber());
        assertEquals(1, empty.getRingPathSize());
    }

    @Test
    void emptyDescriptionsAreIgnored() {
        assertNull(station.placeWagon(null));
        assertNull(station.attachLocomotive(null));
        assertFalse(station.hasReadyTrain());
        assertNull(station.sendReadyTrain());
        assertEquals(0, station.getRingPathSize());
    }

    @Test
    void numberOfPathsIsConfigurable() {
        assertEquals(3, station.getNumberOfPaths());
        assertEquals(15, new StationModel(15).getNumberOfPaths());
        assertEquals(StationModel.DEFAULT_NUMBER_OF_PATHS, new StationModel().getNumberOfPaths());
        assertEquals(0, new StationModel(-5).getNumberOfPaths());
    }

    private static Wagon wagon(int number, WagonType type) {
        return new Wagon(String.format("%08d", number), type);
    }

    /**
     * готовит путь, назначает на него поезд и подаёт к нему локомотив
     */
    private void trainWithLocomotive(String loco) {
        station.preparePath();
        station.allocatePathForTrain();
        station.attachLocomotive(Locomotive.parse(loco));
    }

    private static Map<Integer, String> asMap(Map.Entry<Integer, String> entry) {
        return entry == null ? null : Map.of(entry.getKey(), entry.getValue());
    }
}
