package ru.yandex.practicum;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

/**
 * доступ к горке из тестов: конструктор, внутренние коллекции и обработка
 * событий горки закрыты, поэтому вызываются через отражение.
 * если устройство горки изменится, зависящие от неё тесты пропускаются
 */
final class SortingHillAccess {

    private static final String WATCHER_CLASS = "ru.yandex.practicum.SortingHill$HiddenWatchImpl";
    private static final String WATCHER_EXCEPTION = "HiddenException";

    private SortingHillAccess() {
    }

    static boolean isAvailable() {
        try {
            installWatcher(newHill(2));
            return method("handleEvent") != null && method("checkEvent") != null
                    && SortingHill.class.getDeclaredMethod("isSortingStuck", int.class) != null;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }

    static SortingHill newHill(int numberOfPaths) throws ReflectiveOperationException {
        Constructor<SortingHill> constructor = SortingHill.class.getDeclaredConstructor(int.class);
        constructor.setAccessible(true);
        return constructor.newInstance(numberOfPaths);
    }

    /**
     * ставит на горку её собственного наблюдателя, как это делает main
     */
    static void installWatcher(SortingHill hill) throws ReflectiveOperationException {
        Constructor<?> constructor = Class.forName(WATCHER_CLASS).getDeclaredConstructor(SortingHill.class);
        constructor.setAccessible(true);
        field("hiddenWatchHandler").set(hill, constructor.newInstance(hill));
    }

    @SuppressWarnings("unchecked")
    static <T> T read(SortingHill hill, String fieldName) throws ReflectiveOperationException {
        return (T) field(fieldName).get(hill);
    }

    private static Field field(String name) throws NoSuchFieldException {
        Field field = SortingHill.class.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private static Method method(String name) throws NoSuchMethodException {
        Method method = SortingHill.class.getDeclaredMethod(name, String.class);
        method.setAccessible(true);
        return method;
    }

    /**
     * @return команда, которую горка готова выполнить прямо сейчас,
     * или null, если команду нужно пропустить
     */
    static String checkedEvent(SortingHill hill, String candidate) throws Exception {
        return (String) method("checkEvent").invoke(hill, candidate);
    }

    /**
     * @return true, если сортировка застряла: вагоны отклоняются по кругу,
     * а изменить расстановку составов уже нечем
     */
    static boolean isSortingStuck(SortingHill hill, int rejectedInRow) throws Exception {
        Method method = SortingHill.class.getDeclaredMethod("isSortingStuck", int.class);
        method.setAccessible(true);
        return (boolean) method.invoke(hill, rejectedInRow);
    }

    /**
     * выполняет событие так же, как главный цикл горки: сначала наблюдатель
     * горки, затем зарегистрированные обработчики
     * @return true, если горка отклонила команду
     */
    static boolean dispatch(SortingHill hill, String event) throws Exception {
        try {
            method("handleEvent").invoke(hill, event);
            return false;
        } catch (InvocationTargetException e) {
            if (e.getCause() != null && WATCHER_EXCEPTION.equals(e.getCause().getClass().getSimpleName())) {
                return true;
            }
            throw e;
        }
    }
}
