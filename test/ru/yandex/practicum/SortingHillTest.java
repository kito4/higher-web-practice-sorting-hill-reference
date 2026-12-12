package ru.yandex.practicum;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import ru.yandex.practicum.sorting.SortingHandler;
import ru.yandex.practicum.sorting.impl.SortingOperatorImpl;
import ru.yandex.practicum.sorting.impl.SortingReporterImpl;
import ru.yandex.practicum.sorting.model.ShiftReport;
import ru.yandex.practicum.sorting.model.StationModel;
import ru.yandex.practicum.sorting.model.Train;
import ru.yandex.practicum.sorting.model.Wagon;

import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * прогон рабочих смен на настоящей горке (без пауз главного цикла): после
 * каждого события модель оператора и копия модели репортёра должны совпадать
 * с фактическим состоянием станции, ответы оператора — с решениями горки,
 * а отчёт — с тем, что произошло за смену. никакая команда не должна
 * приводить к ошибке, смена — обязательно заканчиваться
 */
class SortingHillTest {

    private static final String SHIFT_STARTED_EVENT = "начало работ";
    private static final String SHIFT_ENDED_EVENT = "окончание работ";
    private static final String WAGON_ARRIVED_EVENT = "вагон на сортировку";
    private static final String LOCO_ARRIVED_EVENT = "подача локомотива";
    private static final String TRAIN_PLANNED_EVENT = "формируйте состав";
    private static final String TRAIN_READY_EVENT = "отправляйте поезд";
    private static final String PREPARE_PATH_EVENT = "готовьте путь";
    //те же команды и та же частота, что и в главном цикле горки
    private static final String[] BALANCED_EVENTS = {
            WAGON_ARRIVED_EVENT, WAGON_ARRIVED_EVENT, WAGON_ARRIVED_EVENT, WAGON_ARRIVED_EVENT,
            WAGON_ARRIVED_EVENT, WAGON_ARRIVED_EVENT, WAGON_ARRIVED_EVENT, WAGON_ARRIVED_EVENT,
            WAGON_ARRIVED_EVENT, LOCO_ARRIVED_EVENT, LOCO_ARRIVED_EVENT, LOCO_ARRIVED_EVENT,
            LOCO_ARRIVED_EVENT, PREPARE_PATH_EVENT, PREPARE_PATH_EVENT, TRAIN_PLANNED_EVENT,
            TRAIN_READY_EVENT};
    private static final String[] WAGON_TYPES = {"Г", "Л", "О", "П"};
    private static final long STEP_LIMIT = 1_000_000;

    @Test
    void serviceFollowsTheStationOnAHillWithManyPaths() throws Exception {
        for (long seed : new long[]{1, 4, 7, 10}) {
            runShift(15, 250, seed);
        }
    }

    @Test
    void serviceFollowsTheStationOnAHillWithTwoPaths() throws Exception {
        for (long seed : new long[]{2, 5, 8, 11}) {
            runShift(2, 250, seed);
        }
    }

    @Test
    void serviceFollowsTheStationOnLongShiftWithHeavyRingPath() throws Exception {
        runShift(3, 900, 13);
    }

    @Test
    void serviceFollowsTheStationOnShortShifts() throws Exception {
        for (long seed : new long[]{3, 6, 9, 12}) {
            runShift(5, 60, seed);
        }
    }

    @Test
    void shiftEndsWithoutErrorsWhenSomeTrainsStayIncomplete() throws Exception {
        Assumptions.assumeTrue(SortingHillAccess.isAvailable(), "внутреннее устройство горки изменилось");
        quietly(() -> {
            SortingHill hill = SortingHillAccess.newHill(4);
            SortingHillAccess.installWatcher(hill);
            SortingOperatorImpl operator = new SortingOperatorImpl();
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            SortingReporterImpl reporter = new SortingReporterImpl(new PrintStream(output, true, StandardCharsets.UTF_8));
            hill.registerHandler(operator);
            hill.registerHandler(reporter);
            List<String> wagonBuffer = SortingHillAccess.read(hill, "wagonBuffer");

            assertFalse(SortingHillAccess.dispatch(hill, SHIFT_STARTED_EVENT));
            assertFalse(SortingHillAccess.dispatch(hill, PREPARE_PATH_EVENT)); //путь 1
            assertFalse(SortingHillAccess.dispatch(hill, TRAIN_PLANNED_EVENT)); //поезд 0001
            assertFalse(SortingHillAccess.dispatch(hill, LOCO_ARRIVED_EVENT));
            wagonBuffer.add("00000001/Г");
            assertFalse(SortingHillAccess.dispatch(hill, WAGON_ARRIVED_EVENT)); //вагон в поезде 0001, очередь пуста
            assertFalse(SortingHillAccess.dispatch(hill, PREPARE_PATH_EVENT)); //путь 2
            assertFalse(SortingHillAccess.dispatch(hill, TRAIN_PLANNED_EVENT)); //поезд 0002 без локомотива
            assertFalse(SortingHillAccess.dispatch(hill, PREPARE_PATH_EVENT)); //путь 3 без поезда
            assertTrue(wagonBuffer.isEmpty());

            //остались неполный состав, пустой поезд и подготовленный путь без поезда
            assertFalse(SortingHillAccess.dispatch(hill, SHIFT_ENDED_EVENT));

            Map<Integer, String> assignedPaths = SortingHillAccess.read(hill, "assignedPaths");
            Map<String, List<String>> trainsFormed = SortingHillAccess.read(hill, "trainsFormed");
            assertTrue(assignedPaths.isEmpty());
            assertTrue(trainsFormed.isEmpty());
            assertTrue(operator.getStation().getPathAssignments().isEmpty());
            ShiftReport report = reporter.getReport();
            assertEquals(1, report.sortedWagons());
            assertEquals(2, report.trainsFormed());
            assertEquals(1, report.trainsSent()); //неполный состав 0001Г отправлен при окончании смены
            assertTrue(output.toString(StandardCharsets.UTF_8).contains("Отправлено поездов: 1"));
        });
    }

    @Test
    void sortingIsStuckOnlyWhenNothingCanChangeTheTrains() throws Exception {
        Assumptions.assumeTrue(SortingHillAccess.isAvailable(), "внутреннее устройство горки изменилось");
        quietly(() -> {
            SortingHill hill = stationWithUnacceptableWagons(2);
            assertTrue(SortingHillAccess.dispatch(hill, WAGON_ARRIVED_EVENT));
            assertFalse(SortingHillAccess.isSortingStuck(hill, 1)); //по кругу прошёл только один вагон из двух
            assertTrue(SortingHillAccess.dispatch(hill, WAGON_ARRIVED_EVENT));
            assertTrue(SortingHillAccess.isSortingStuck(hill, 2)); //все вагоны отклонены, пути заняты, готовых нет
            assertFalse(SortingHillAccess.isSortingStuck(hill, 0)); //после выполненной команды счёт начинается заново

            SortingHill hillWithFreePath = stationWithUnacceptableWagons(3);
            assertTrue(SortingHillAccess.dispatch(hillWithFreePath, WAGON_ARRIVED_EVENT));
            assertTrue(SortingHillAccess.dispatch(hillWithFreePath, WAGON_ARRIVED_EVENT));
            assertFalse(SortingHillAccess.isSortingStuck(hillWithFreePath, 2)); //есть свободный путь под новый поезд
        });
    }

    @Test
    void shiftEndsWithoutHangingWhenLeftoverWagonsFitNoTrain() throws Exception {
        Assumptions.assumeTrue(SortingHillAccess.isAvailable(), "внутреннее устройство горки изменилось");
        quietly(() -> {
            SortingOperatorImpl operator = new SortingOperatorImpl();
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            SortingReporterImpl reporter = new SortingReporterImpl(new PrintStream(output, true, StandardCharsets.UTF_8));
            SortingHill hill = stationWithUnacceptableWagons(2, operator, reporter);
            assertTrue(SortingHillAccess.dispatch(hill, WAGON_ARRIVED_EVENT));
            assertTrue(SortingHillAccess.dispatch(hill, WAGON_ARRIVED_EVENT));
            assertTrue(SortingHillAccess.isSortingStuck(hill, 2)); //главный цикл на этом заканчивает смену

            assertFalse(SortingHillAccess.dispatch(hill, SHIFT_ENDED_EVENT)); //смена завершается, а не зависает

            Map<Integer, String> assignedPaths = SortingHillAccess.read(hill, "assignedPaths");
            Map<String, List<String>> trainsFormed = SortingHillAccess.read(hill, "trainsFormed");
            assertTrue(assignedPaths.isEmpty());
            assertTrue(trainsFormed.isEmpty());
            assertTrue(operator.getStation().getPathAssignments().isEmpty());
            assertEquals(2, operator.getStation().getRingPathSize()); //два вагона с опасным грузом остались на кольцевом пути
            ShiftReport report = reporter.getReport();
            assertEquals(2, report.sortedWagons());
            assertEquals(2, report.leftOnRingPath());
            assertEquals(2, report.trainsSent()); //уехали оба неполных состава
            String printed = output.toString(StandardCharsets.UTF_8);
            assertTrue(printed.contains("осталось на кольцевом пути: 2"));
            assertTrue(printed.contains("Отправлено поездов: 2"));
        });
    }

    /**
     * горка с поездами 0001Л и 0002Г и двумя вагонами с опасным грузом в очереди
     */
    private SortingHill stationWithUnacceptableWagons(int numberOfPaths, SortingHandler... handlers) throws Exception {
        SortingHill hill = SortingHillAccess.newHill(numberOfPaths);
        SortingHillAccess.installWatcher(hill);
        for (SortingHandler handler : handlers) {
            hill.registerHandler(handler);
        }
        List<String> wagonBuffer = SortingHillAccess.read(hill, "wagonBuffer");
        assertFalse(SortingHillAccess.dispatch(hill, SHIFT_STARTED_EVENT));
        for (String wagon : new String[]{"00000001/Л", "00000002/Г"}) {
            assertFalse(SortingHillAccess.dispatch(hill, PREPARE_PATH_EVENT));
            assertFalse(SortingHillAccess.dispatch(hill, TRAIN_PLANNED_EVENT));
            assertFalse(SortingHillAccess.dispatch(hill, LOCO_ARRIVED_EVENT));
            wagonBuffer.add(wagon);
            assertFalse(SortingHillAccess.dispatch(hill, WAGON_ARRIVED_EVENT));
        }
        wagonBuffer.add("00000003/О");
        wagonBuffer.add("00000004/О");
        return hill;
    }

    private void runShift(int numberOfPaths, int wagonCount, long seed) throws Exception {
        Assumptions.assumeTrue(SortingHillAccess.isAvailable(), "внутреннее устройство горки изменилось");
        quietly(() -> playShift(numberOfPaths, wagonCount, seed));
    }

    private void playShift(int numberOfPaths, int wagonCount, long seed) throws Exception {
        Random random = new Random(seed);
        SortingHill hill = SortingHillAccess.newHill(numberOfPaths);
        SortingHillAccess.installWatcher(hill);

        SortingOperatorImpl operator = new SortingOperatorImpl();
        OperatorSpy operatorSpy = new OperatorSpy(operator);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        SortingReporterImpl reporter = new SortingReporterImpl(new PrintStream(output, true, StandardCharsets.UTF_8));
        hill.registerHandler(operatorSpy);
        hill.registerHandler(reporter);
        assertEquals(numberOfPaths, operator.getStation().getNumberOfPaths()); //настройка взята у горки
        assertEquals(numberOfPaths, reporter.getStation().getNumberOfPaths());

        List<String> wagonBuffer = SortingHillAccess.read(hill, "wagonBuffer");
        Map<Integer, String> assignedPaths = SortingHillAccess.read(hill, "assignedPaths");
        Map<String, List<String>> trainsFormed = SortingHillAccess.read(hill, "trainsFormed");
        for (int i = 0; i < wagonCount; i++) {
            wagonBuffer.add(String.format("%08d/%s", i + 1, WAGON_TYPES[random.nextInt(WAGON_TYPES.length)]));
        }

        Deque<String> ring = new ArrayDeque<>(); //кольцевой путь по решениям горки
        ShiftCounters counters = new ShiftCounters();
        int rejectedInRow = 0;
        boolean stuck = false;

        assertFalse(SortingHillAccess.dispatch(hill, SHIFT_STARTED_EVENT));
        long steps = 0;
        while (!wagonBuffer.isEmpty()) {
            assertTrue(++steps < STEP_LIMIT, "смена не заканчивается");
            String candidate = BALANCED_EVENTS[random.nextInt(BALANCED_EVENTS.length)];
            String event = SortingHillAccess.checkedEvent(hill, candidate);
            if (event == null) {
                continue; //горка не пропустила команду
            }
            String offeredWagon = wagonBuffer.getFirst();
            int wagonsBefore = wagonBuffer.size();
            boolean rejected = SortingHillAccess.dispatch(hill, event);
            rejectedInRow = rejected ? rejectedInRow + 1 : 0;
            if (rejected && SortingHillAccess.isSortingStuck(hill, rejectedInRow)) {
                stuck = true; //как и главный цикл горки — заканчиваем смену
                checkWagon(offeredWagon, false, true, operatorSpy, trainsFormed, ring, counters);
                break;
            }
            switch (event) {
                case WAGON_ARRIVED_EVENT -> checkWagon(offeredWagon, wagonBuffer.size() < wagonsBefore, rejected,
                        operatorSpy, trainsFormed, ring, counters);
                case LOCO_ARRIVED_EVENT -> {
                    assertEquals(!rejected, operatorSpy.locoTrain != null, "ответ оператора о локомотиве");
                    if (!rejected) {
                        counters.locomotives++;
                    }
                }
                case PREPARE_PATH_EVENT -> {
                    assertEquals(!rejected, operatorSpy.preparedPath != null, "ответ оператора о подготовке пути");
                    if (!rejected) {
                        assertTrue(assignedPaths.containsKey(operatorSpy.preparedPath));
                        assertNull(assignedPaths.get(operatorSpy.preparedPath));
                    }
                }
                case TRAIN_PLANNED_EVENT -> checkTrainPlanned(operatorSpy, rejected, assignedPaths, counters);
                case TRAIN_READY_EVENT -> {
                    assertEquals(!rejected, operatorSpy.sentTrain != null, "ответ оператора об отправке");
                    if (!rejected) {
                        counters.trainsSent++;
                        assertFalse(trainsFormed.containsKey(operatorSpy.sentTrain));
                    }
                }
                default -> throw new AssertionError("неожиданная команда: " + event);
            }
            assertMirrorsStation(assignedPaths, trainsFormed, ring, operator.getStation(), reporter.getStation());
        }

        if (stuck) {
            assertLeftWagonsFitNoTrain(hill, wagonBuffer, operator, reporter, assignedPaths, trainsFormed, ring);
        }
        int wagonsLeft = wagonBuffer.size(); //вагоны, оставшиеся на кольцевом пути
        int trainsLeft = 0;
        for (List<String> trainContent : trainsFormed.values()) {
            if (trainContent.size() > 1) {
                trainsLeft++; //неполные составы уходят при окончании смены
            }
        }
        assertFalse(SortingHillAccess.dispatch(hill, SHIFT_ENDED_EVENT)); //окончание смены не должно обрываться ошибкой
        assertTrue(assignedPaths.isEmpty());
        assertTrue(trainsFormed.isEmpty());
        assertTrue(operator.getStation().getPathAssignments().isEmpty());

        ShiftReport report = reporter.getReport();
        int trainsSent = counters.trainsSent + trainsLeft;
        assertEquals(wagonCount, report.wagonsTotal());
        assertEquals(wagonCount - wagonsLeft, report.sortedWagons());
        assertEquals(wagonsLeft, report.leftOnRingPath());
        assertEquals(wagonsLeft, operator.getStation().getRingPathSize());
        assertEquals(counters.locomotives, report.locomotives());
        assertEquals(counters.trainsFormed, report.trainsFormed());
        assertEquals(trainsSent, report.trainsSent());
        assertEquals(counters.maxRing, report.maxRingPathFill());
        assertEquals(wagonCount, report.wagonsByType().values().stream().mapToInt(Integer::intValue).sum());
        String printed = output.toString(StandardCharsets.UTF_8);
        assertTrue(printed.contains("========== ОТЧЁТ ЗА СМЕНУ =========="));
        assertTrue(printed.contains("Пропущено вагонов: " + wagonCount));
        assertTrue(printed.contains("осталось на кольцевом пути: " + wagonsLeft));
        assertTrue(printed.contains("Отправлено поездов: " + trainsSent));
    }

    /**
     * вагон, который горка приняла, покидает очередь; отклонённый возвращается
     * в её конец, то есть уезжает на кольцевой путь. в начало очереди он
     * вернётся только после всех впервые поступающих вагонов
     */
    private void checkWagon(String wagon, boolean sorted, boolean rejected, OperatorSpy operatorSpy,
                            Map<String, List<String>> trainsFormed, Deque<String> ring, ShiftCounters counters) {
        assertEquals(sorted, operatorSpy.wagonTrain != null, "ответ оператора о вагоне " + wagon);
        if (wagon.equals(ring.peekFirst())) {
            ring.pollFirst(); //вагон вернулся с кольцевого пути
        }
        if (sorted) {
            List<String> trainContent = trainsFormed.get(operatorSpy.wagonTrain);
            assertNotNull(trainContent, "поезда " + operatorSpy.wagonTrain + " нет на станции");
            assertEquals(wagon, trainContent.get(trainContent.size() - 1)); //вагон в хвосте названного поезда
        } else {
            assertTrue(rejected);
            ring.addLast(wagon); //снова не нашёл состава — ещё один круг
            counters.maxRing = Math.max(counters.maxRing, ring.size());
        }
    }

    /**
     * смена остановлена как тупиковая: каждый вагон очереди должен действительно отклоняться
     */
    private void assertLeftWagonsFitNoTrain(SortingHill hill, List<String> wagonBuffer, SortingOperatorImpl operator,
                                            SortingReporterImpl reporter, Map<Integer, String> assignedPaths,
                                            Map<String, List<String>> trainsFormed, Deque<String> ring) throws Exception {
        List<String> leftWagons = new ArrayList<>(wagonBuffer);
        for (String leftWagon : leftWagons) {
            assertEquals(leftWagon, wagonBuffer.getFirst());
            assertTrue(SortingHillAccess.dispatch(hill, WAGON_ARRIVED_EVENT),
                    "вагон " + leftWagon + " ещё можно было распределить");
            ring.addLast(ring.removeFirst()); //очередь провернулась
            assertMirrorsStation(assignedPaths, trainsFormed, ring, operator.getStation(), reporter.getStation());
        }
        assertEquals(leftWagons, new ArrayList<>(wagonBuffer)); //полный круг без единого принятого вагона
    }

    private void checkTrainPlanned(OperatorSpy operatorSpy, boolean rejected,
                                   Map<Integer, String> assignedPaths, ShiftCounters counters) {
        assertEquals(!rejected, !operatorSpy.allocated.isEmpty(), "ответ оператора о назначении поезда");
        if (rejected) {
            return;
        }
        counters.trainsFormed++;
        assertEquals(1, operatorSpy.allocated.size());
        Map.Entry<Integer, String> allocated = operatorSpy.allocated.entrySet().iterator().next();
        assertEquals(allocated.getValue(), assignedPaths.get(allocated.getKey()));
    }

    private void assertMirrorsStation(Map<Integer, String> assignedPaths, Map<String, List<String>> trainsFormed,
                                      Deque<String> ring, StationModel... models) {
        List<String> ringWagons = new ArrayList<>(ring);
        for (StationModel model : models) {
            assertEquals(assignedPaths, model.getPathAssignments(), "пути станции: " + model);
            for (Map.Entry<Integer, String> assignedPath : assignedPaths.entrySet()) {
                if (assignedPath.getValue() != null) {
                    assertEquals(trainsFormed.get(assignedPath.getValue()),
                            trainContent(model.getTrainOnPath(assignedPath.getKey())));
                }
            }
            assertEquals(ringWagons, wagonNumbers(model.getRingPath()), "кольцевой путь: " + model);
        }
    }

    /**
     * выполняет действия с горкой, не печатая в консоль её собственные решения
     */
    private static void quietly(HillAction action) throws Exception {
        PrintStream originalOut = System.out;
        System.setOut(new PrintStream(OutputStream.nullOutputStream()));
        try {
            action.run();
        } finally {
            System.setOut(originalOut);
        }
    }

    private static List<String> trainContent(Train train) {
        List<String> content = new ArrayList<>();
        if (train.hasLocomotive()) {
            content.add(train.getLocomotive().toString());
        }
        content.addAll(wagonNumbers(train.getWagons()));
        return content;
    }

    private static List<String> wagonNumbers(List<Wagon> wagons) {
        List<String> numbers = new ArrayList<>();
        for (Wagon wagon : wagons) {
            numbers.add(wagon.toString());
        }
        return numbers;
    }

    private interface HillAction {
        void run() throws Exception;
    }

    private static class ShiftCounters {
        private int locomotives;
        private int trainsFormed;
        private int trainsSent;
        private int maxRing;
    }

    /**
     * оператор, который помнит свои ответы на последнюю команду
     */
    private static class OperatorSpy implements SortingHandler {
        private final SortingHandler operator;
        private Integer preparedPath;
        private Map<Integer, String> allocated;
        private String wagonTrain;
        private String locoTrain;
        private String sentTrain;

        OperatorSpy(SortingHandler operator) {
            this.operator = operator;
        }

        @Override
        public void init(SortingHill sortingHill) {
            operator.init(sortingHill);
        }

        @Override
        public String handleWagon(String wagonInfo) {
            wagonTrain = operator.handleWagon(wagonInfo);
            return wagonTrain;
        }

        @Override
        public String handleLocomotive(String loco) {
            locoTrain = operator.handleLocomotive(loco);
            return locoTrain;
        }

        @Override
        public Integer preparePath() {
            preparedPath = operator.preparePath();
            return preparedPath;
        }

        @Override
        public Map<Integer, String> allocatePathForTrain() {
            allocated = operator.allocatePathForTrain();
            return allocated;
        }

        @Override
        public String sendTrain() {
            sentTrain = operator.sendTrain();
            return sentTrain;
        }

        @Override
        public void startShift() {
            operator.startShift();
        }

        @Override
        public void endShift() {
            operator.endShift();
        }
    }
}
