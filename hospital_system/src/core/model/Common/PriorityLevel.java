package model.Common;

public enum PriorityLevel {

    NORMAL(1),
    HIGH(2),
    URGENT(3);

    private final int value;

    PriorityLevel(int value) {
        this.value = value;
    }

    public int getValue() {
        return value;
    }
}
