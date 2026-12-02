package com.songoda.ultimatestacker.fixture;

public final class UnwiredFixture {

    private UnwiredFixture() {
    }

    /**
     * Runs the real constructor without starting the VInject container. Isolated tests
     * supply their own dependencies and control when lifecycle methods run.
     *
     * @param type the fixture type with a public no-argument constructor
     * @param <T> the fixture type
     * @return the constructed fixture
     */
    public static <T> T createUnwiredFixture(Class<T> type) {
        try {
            return type.getConstructor().newInstance();
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("Could not construct test fixture " + type.getName(), exception);
        }
    }
}
